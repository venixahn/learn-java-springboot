package com.example.custom;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

// A year (int or Integer) that is not after the current year.
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = NotInFutureValidator.class)
public @interface NotInFuture {

	String message() default "must not be after the current year";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}
