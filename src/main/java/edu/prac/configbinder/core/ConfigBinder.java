package edu.prac.configbinder.core;

import edu.prac.configbinder.exceptions.ConfigBinderException;
import edu.prac.configbinder.annotations.ConfigKey;
import edu.prac.configbinder.annotations.DefaultValue;
import edu.prac.configbinder.annotations.Prefix;
import edu.prac.configbinder.annotations.Required;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;

/**
 * binds configuration values to config classes using annotations.
 * <p>
 * values are resolved from system properties, environment variables
 * and provided {@link Properties}, in that order.
 */
public final class ConfigBinder {
    private static final Logger log = LoggerFactory.getLogger(ConfigBinder.class);
    private final Properties props;

    /**
     * creates new config binder backed by the given properties.
     * <p>
     * system properties and environment variables can later override these values.
     *
     * @param props base properties source, may be {@code null}
     */
    public ConfigBinder(Properties props) {
        this.props = (props != null) ? props : new Properties();
    }

    /**
     * creates config instance and fills it from configuration sources.
     * <p>
     * expects a public static {@code builder()} method on the config class and
     * corresponding {@code withXxx(...)} methods on the builder for each field.
     *
     * @param configClass config class to bind
     * @param <T>         config type
     * @return built config instance
     * @throws ConfigBinderException if required values are missing or conversion fails
     * @throws RuntimeException      if reflection fails or target builder throws checked exception
     */
    public <T> T bind(Class<T> configClass) {
        try {
            log.info("starting to bind configuration for class: {}", configClass.getName());

            // read optional prefix from class-level annotation
            String classPrefix = Optional.ofNullable(configClass.getAnnotation(Prefix.class))
                                         .map(Prefix::value)
                                         .orElse("");

            // expect public static builder() method on the config class
            Method builderFactory = configClass.getMethod("builder");
            Object builder = builderFactory.invoke(null);
            Class<?> builderClass = builder.getClass();

            // collect all validation errors and throw them together at the end
            ConfigBinderException errors = new ConfigBinderException();

            for (Field f : configClass.getDeclaredFields()) {
                // skip static or synthetic fields
                if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) continue;

                // resolve effective key for this field
                String key = resolveKey(classPrefix, f);
                String defaultValue = Optional.ofNullable(f.getAnnotation(DefaultValue.class))
                                              .map(DefaultValue::value)
                                              .orElse(null);

                boolean required = (f.getAnnotation(Required.class) != null);

                log.debug("field '{}' has required annotation: {}, default value: {}",
                        f.getName(), required, defaultValue);

                // if field has @Required it must not have @DefaultValue
                if (required && defaultValue != null) {
                    log.error("field '{}' cannot have both @Required and @DefaultValue annotations", f.getName());
                    errors.add("field '" + f.getName() + "' cannot have both @Required and @DefaultValue annotations");
                    continue;
                }

                // resolve value in order: system properties -> env -> props -> default
                String raw = resolveStringValue(key, defaultValue);

                if (required && (raw == null || raw.isBlank())) {
                    log.error("required key '{}' is missing in configuration", key);
                    errors.add("required key '" + key + "' is missing");
                    continue;
                }

                // if the value is missing and not required, skip this field and let builder defaults apply
                if (raw == null || raw.isBlank()) continue;

                // convert string value to target type
                Object converted = convert(key, raw.trim(), f.getType(), errors);

                // if conversion failed, error is already recorded
                if (converted != null) {
                    String withName = "with" + upperFirst(f.getName());
                    try {
                        Method with = builderClass.getMethod(withName, f.getType());
                        with.invoke(builder, converted);
                        log.debug("set value for field '{}' using builder method '{}'", f.getName(), withName);
                    } catch (NoSuchMethodException e) {
                        log.error("builder method '{}' not found for key '{}'", withName, key);
                        errors.add("builder method '" + withName + "(" + f.getType().getSimpleName() +
                                           ")' not found for key '" + key + "'");
                    }
                }
            }

            if (errors.hasErrors()) throw errors;

            // finalize config instance via builder.build()
            Method build = builderClass.getMethod("build");
            Object instance = build.invoke(builder);

            log.info("configuration binding completed successfully for class: {}", configClass.getName());
            return configClass.cast(instance);
        } catch (ConfigBinderException e) {
            log.error("configuration binding failed: {}", e.getMessage());
            throw e;
        } catch (InvocationTargetException ite) {
            // unwrap the original exception thrown by the target method
            Throwable cause = ite.getCause();
            if (cause instanceof RuntimeException re) throw re;
            log.error("invocation target exception: {}", cause.getMessage());
            throw new RuntimeException(cause);
        } catch (Exception e) {
            // other reflection problems: missing methods, illegal access, etc.
            log.error("unexpected error during configuration binding: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    // resolve key for a field, applying class-level prefix if present
    private String resolveKey(String classPrefix, Field f) {
        String base = Optional.ofNullable(f.getAnnotation(ConfigKey.class))
                              .map(ConfigKey::value)
                              .orElse(fieldNameToDotCase(f.getName()));
        return (classPrefix == null || classPrefix.isBlank()) ? base : (classPrefix + "." + base);
    }

    // resolve value in order: system properties -> env -> props -> default
    private String resolveStringValue(String key, String def) {
        String v = System.getProperty(key);
        if (v != null && !v.isBlank()) return v;

        String envKey = key.replace('.', '_').toUpperCase(Locale.ROOT);
        v = System.getenv(envKey);
        if (v != null && !v.isBlank()) return v;

        v = props.getProperty(key);
        if (v != null && !v.isBlank()) return v;

        return (def != null && !def.isBlank()) ? def : null;
    }

    // convert string value to target type
    private Object convert(String key, String raw, Class<?> target, ConfigBinderException errors) {
        try {
            if (target == String.class) return raw;
            if (target == int.class || target == Integer.class) return Integer.parseInt(raw);
            if (target == long.class || target == Long.class) return Long.parseLong(raw);
            if (target == boolean.class || target == Boolean.class) return parseBool(raw);
            if (target == double.class || target == Double.class) return Double.parseDouble(raw);
            if (target.isEnum()) return parseEnum(raw, target);

            errors.add("unsupported target type for key '" + key + "': " + target.getName());
            return null;
        } catch (Exception ex) {
            errors.add("key '" + key + "': can't convert value '" + raw + "' to " + target.getSimpleName());
            return null;
        }
    }

    // parse common boolean representations (true/false, 1/0, yes/no...)
    private static Boolean parseBool(String raw) {
        String s = raw.trim().toLowerCase();
        return switch (s) {
            case "true", "1", "yes", "y", "on" -> true;
            case "false", "0", "no", "n", "off" -> false;
            default -> Boolean.parseBoolean(s);
        };
    }

    // parse enum value ignoring case
    private static Object parseEnum(String raw, Class<?> enumType) {
        @SuppressWarnings("unchecked")
        Class<? extends Enum> et = (Class<? extends Enum>) enumType;
        for (Object c : et.getEnumConstants()) {
            if (((Enum<?>) c).name().equalsIgnoreCase(raw)) return c;
        }
        return Enum.valueOf(et, raw);
    }

    // capitalize first letter (for builder method names)
    private static String upperFirst(String name) {
        return name.isEmpty()
                       ? name
                       : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    // convert camelCase to dot.case, e.g. "maxSize" -> "max.size"
    private static String fieldNameToDotCase(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isUpperCase(c)) {
                out.append('.').append(Character.toLowerCase(c));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
