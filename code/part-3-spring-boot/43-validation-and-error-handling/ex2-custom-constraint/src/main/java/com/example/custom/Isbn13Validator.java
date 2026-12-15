package com.example.custom;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// 13 digits whose check digit is right: something @Pattern alone can't express.
// Weights alternate 1, 3, 1, 3, ...; the weighted sum of all 13 digits must end in 0.
public class Isbn13Validator implements ConstraintValidator<Isbn13, String> {

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true; // the convention: null is @NotNull's business, not ours
		}
		if (!value.matches("\\d{13}")) {
			return false;
		}
		int sum = 0;
		for (int i = 0; i < 13; i++) {
			int digit = value.charAt(i) - '0';
			sum += (i % 2 == 0) ? digit : digit * 3;
		}
		return sum % 10 == 0;
	}

}
