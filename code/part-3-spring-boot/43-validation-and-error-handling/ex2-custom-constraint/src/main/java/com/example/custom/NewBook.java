package com.example.custom;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Custom constraints are used like the built-in ones.
// Messages can use the annotation's attributes ({min}, {max}) and the checked value (${validatedValue}).
public record NewBook(
		@NotBlank @Size(min = 2, max = 40, message = "must have {min} to {max} characters, '${validatedValue}' has not") String title,
		@Isbn13 String isbn,
		@NotInFuture int year) {
}
