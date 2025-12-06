package edu.prac.configbinder.core;

import edu.prac.configbinder.annotations.ConfigKey;
import edu.prac.configbinder.annotations.DefaultValue;
import edu.prac.configbinder.annotations.Prefix;
import edu.prac.configbinder.annotations.Required;
import edu.prac.configbinder.exceptions.ConfigBinderException;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class ConfigBinderTest {

    @Test
    void bindsSampleConfigFromProperties() {
        Properties props = new Properties();
        props.setProperty("app.name", "demo-app");
        props.setProperty("app.port", "8081");
        // timeout is not defined - take val from @DefaultValue

        ConfigBinder binder = new ConfigBinder(props);
        SampleAppConfig cfg = binder.bind(SampleAppConfig.class);

        assertEquals("demo-app", cfg.getName());
        assertEquals(8081, cfg.getPort());
        assertEquals(5000, cfg.getTimeoutMillis()); // default val
    }

    @Test
    void whenNoRequiredKey_throwCustomException() {
        Properties props = new Properties();
        props.setProperty("app.name", "demo-app");
        props.setProperty("app.timeoutMillis", "100");

        ConfigBinder binder = new ConfigBinder(props);
        ConfigBinderException e = assertThrows(ConfigBinderException.class,
                () -> binder.bind(SampleAppConfig.class));

        assertTrue(e.getMessages()
                           .stream()
                           .anyMatch(msg -> msg.contains("required key 'app.port' is missing")
        ));
    }

    @Test
    void whenBothRequiredAndDefaultValueOnField_throwCustomException() {
        Properties props = new Properties();
        ConfigBinder binder = new ConfigBinder(props);

        ConfigBinderException e = assertThrows(ConfigBinderException.class,
                () -> binder.bind(ConflictingRequiredAndDefaultConfig.class));

        assertTrue(
                e.getMessages().stream()
                        .anyMatch(msg -> msg.contains("field 'value' cannot have both @Required and @DefaultValue annotations"))
        );
    }

    @Test
    void whenIntConversationFails_errorMessageContainsKeyAndType() {
        Properties props = new Properties();
        props.setProperty("app.name", "def name");
        props.setProperty("app.port", "not-an-int");

        ConfigBinder binder = new ConfigBinder(props);

        ConfigBinderException e = assertThrows(
                ConfigBinderException.class,
                () -> binder.bind(SampleAppConfig.class)
        );

        assertTrue(
                e.getMessages().stream()
                        .anyMatch(msg -> msg.contains("key 'app.port': can't convert value 'not-an-int' to int"))
        );
    }

    @Test
    void systemPropertyOverridesValueFromProperties() {
        Properties props = new Properties();
        props.setProperty("app.name", "demo-app");
        props.setProperty("app.port", "8081");

        System.setProperty("app.port", "9090");
        try {
            ConfigBinder binder = new ConfigBinder(props);
            SampleAppConfig cfg = binder.bind(SampleAppConfig.class);

            assertEquals(9090, cfg.getPort());
        } finally {
            System.clearProperty("app.port");
        }
    }

    @Test
    void whenBuilderMethodMissing_errorIsReported() {
        Properties props = new Properties();
        props.setProperty("brokenbuilder.value", "xxx");

        ConfigBinder binder = new ConfigBinder(props);

        ConfigBinderException e = assertThrows(
                ConfigBinderException.class,
                () -> binder.bind(ConfigWithMissingBuilderMethod.class)
        );

        assertTrue(
                e.getMessages().stream()
                        .anyMatch(msg -> msg.contains("builder method 'withValue(String)' not found for key 'brokenbuilder.value'")),
                "error messages should mention missing builder method"
        );
    }

    @Test
    void parsesBooleanAndEnumValues() {
        // case 1: enabled = true, mode = LOCAL (lowercase)
        Properties props1 = new Properties();
        props1.setProperty("feature.enabled", "yes");
        props1.setProperty("feature.mode", "local");

        ConfigBinder binder1 = new ConfigBinder(props1);
        BooleanAndEnumConfig cfg1 = binder1.bind(BooleanAndEnumConfig.class);

        assertTrue(cfg1.isEnabled());
        assertEquals(Mode.LOCAL, cfg1.getMode());

        // case 2: enabled = false, mode = REMOTE (uppercase)
        Properties props2 = new Properties();
        props2.setProperty("feature.enabled", "0");
        props2.setProperty("feature.mode", "REMOTE");

        ConfigBinder binder2 = new ConfigBinder(props2);
        BooleanAndEnumConfig cfg2 = binder2.bind(BooleanAndEnumConfig.class);

        assertFalse(cfg2.isEnabled());
        assertEquals(Mode.REMOTE, cfg2.getMode());
    }


    // -------- nested configs for tests --------

    @Prefix("app")
    static final class SampleAppConfig {
        @ConfigKey("name") @Required
        private final String name;

        @ConfigKey("port") @Required
        private final int port;

        @ConfigKey("timeoutMillis") @DefaultValue("5000")
        private final int timeoutMillis;

        private SampleAppConfig(Builder b) {
            this.name = b.name;
            this.port = b.port;
            this.timeoutMillis = b.timeoutMillis;
        }

        String getName() {
            return name;
        }

        int getPort() {
            return port;
        }

        int getTimeoutMillis() {
            return timeoutMillis;
        }

        public static Builder builder() {
            return new Builder();
        }

        static final class Builder {
            private String name;
            private int port;
            private int timeoutMillis;

            public Builder withName(String name) {
                this.name = name;
                return this;
            }

            public Builder withPort(int port) {
                this.port = port;
                return this;
            }

            public Builder withTimeoutMillis(int timeoutMillis) {
                this.timeoutMillis = timeoutMillis;
                return this;
            }

            public SampleAppConfig build() {
                return new SampleAppConfig(this);
            }
        }
    }

    @Prefix("conflict")
    static final class ConflictingRequiredAndDefaultConfig {
        @Required
        @DefaultValue("x")
        private final String value;

        private ConflictingRequiredAndDefaultConfig(Builder b) {
            this.value = b.value;
        }

        String getValue() {
            return value;
        }

        public static Builder builder() {
            return new Builder();
        }

        static final class Builder {
            private String value;

            public Builder withValue(String value) {
                this.value = value;
                return this;
            }

            public ConflictingRequiredAndDefaultConfig build() {
                return new ConflictingRequiredAndDefaultConfig(this);
            }
        }
    }

    @Prefix("brokenbuilder")
    static final class ConfigWithMissingBuilderMethod {
        @ConfigKey("value") @Required
        private final String value;

        private ConfigWithMissingBuilderMethod(Builder b) {
            this.value = b.value;
        }

        String getValue() {
            return value;
        }

        public static Builder builder() {
            return new Builder();
        }

        static final class Builder {
            private String value;

            // no withValue(String) method here

            public ConfigWithMissingBuilderMethod build() {
                return new ConfigWithMissingBuilderMethod(this);
            }
        }
    }

    enum Mode {
        LOCAL,
        REMOTE
    }

    @Prefix("feature")
    static final class BooleanAndEnumConfig {
        @ConfigKey("enabled") @Required
        private final boolean enabled;

        @ConfigKey("mode") @Required
        private final Mode mode;

        private BooleanAndEnumConfig(Builder b) {
            this.enabled = b.enabled;
            this.mode = b.mode;
        }

        boolean isEnabled() {
            return enabled;
        }

        Mode getMode() {
            return mode;
        }

        public static Builder builder() {
            return new Builder();
        }

        static final class Builder {
            private boolean enabled;
            private Mode mode;

            public Builder withEnabled(boolean enabled) {
                this.enabled = enabled;
                return this;
            }

            public Builder withMode(Mode mode) {
                this.mode = mode;
                return this;
            }

            public BooleanAndEnumConfig build() {
                return new BooleanAndEnumConfig(this);
            }
        }
    }
}
