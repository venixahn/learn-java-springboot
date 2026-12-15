package com.example.constraints;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

// The same value checked by the three "not missing" constraints for strings.
public record Blanks(@NotNull String notNull, @NotEmpty String notEmpty, @NotBlank String notBlank) {

	static Blanks allSetTo(String value) {
		return new Blanks(value, value, value);
	}

}
