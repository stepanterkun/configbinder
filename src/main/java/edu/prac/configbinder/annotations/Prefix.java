package edu.prac.configbinder.annotations;

import java.lang.annotation.*;

/**
 * defines a common prefix for configuration keys.
 * typically used on config classes so all their keys start with the same prefix.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.FIELD})
public @interface Prefix {
  String value();
}
