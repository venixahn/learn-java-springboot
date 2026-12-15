package com.example.bookshelf.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// What a client may send for POST and PUT /books: no id, because the server assigns it.
// Lesson 43: the rules for valid input live on the DTO, as Bean Validation annotations.
// They are only checked where a parameter is marked @Valid (see BookController).
// year is an Integer, not an int: an int can't be "missing" (Jackson rejects a null int, or would make it 0).
public record BookRequest(
		@NotBlank @Size(max = 200) String title,
		@NotBlank @Size(max = 100) String author,
		@NotNull @Min(1450) @Max(2100) Integer year) {
}
