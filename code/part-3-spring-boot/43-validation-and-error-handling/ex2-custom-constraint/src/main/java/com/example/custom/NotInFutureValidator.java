package com.example.custom;

import java.time.Clock;
import java.time.Year;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// In a Spring application, constraint validators are created by Spring,
// so they can ask for beans in their constructor, here the Clock.
public class NotInFutureValidator implements ConstraintValidator<NotInFuture, Integer> {

	private final Clock clock;

	public NotInFutureValidator(Clock clock) {
		this.clock = clock;
	}

	@Override
	public boolean isValid(Integer year, ConstraintValidatorContext context) {
		return year == null || year <= Year.now(clock).getValue();
	}

}
