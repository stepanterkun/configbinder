package edu.prac.configbinder.annotations;

import java.lang.annotation.*;

/**
 * defines a fallback value for a field when no value is found
 * in system properties, environment or provided properties.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface DefaultValue {
  String value();
}
