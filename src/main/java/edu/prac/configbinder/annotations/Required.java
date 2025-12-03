package edu.prac.configbinder.annotations;

import java.lang.annotation.*;

/**
 * marks a field as required for configuration binding.
 * binder reports an error if no value is resolved for this field.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Required {}
