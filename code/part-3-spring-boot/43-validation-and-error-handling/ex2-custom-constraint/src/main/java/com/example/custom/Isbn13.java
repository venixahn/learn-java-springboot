package com.example.custom;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

// A constraint annotation (lesson 19's annotations, with three required members).
// @Constraint names the class that does the checking.
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Isbn13Validator.class)
public @interface Isbn13 {

	String message() default "is not a valid ISBN-13";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}
