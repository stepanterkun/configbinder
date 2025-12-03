package edu.prac.configbinder.annotations;

import java.lang.annotation.*;

/**
 * marks a field with an explicit configuration key.
 * if this annotation is missing, field name is converted to dot.case.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ConfigKey {
  String value();
}
