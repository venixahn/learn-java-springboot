package com.example.constraints;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// A request with a bit of everything. Only @NotNull/@NotBlank reject null;
// all the other constraints treat null as valid.
public record Edition(
		@NotBlank @Size(min = 2, max = 40) String title,
		@Pattern(regexp = "\\d{13}", message = "must be exactly 13 digits") String isbn,
		@Min(1) @Max(5000) int pages,
		@NotNull @DecimalMin("0.00") @DecimalMax("999.99") BigDecimal price,
		@Past LocalDate publishedOn,
		@Email String contact,
		@Positive Integer printRun,
		// a List of Strings: the constraint inside <...> applies to every element
		@Size(max = 3) List<@NotBlank String> tags,
		// @Valid: also check the constraints inside the nested object
		@Valid @NotNull Publisher publisher) {

	public record Publisher(@NotBlank String name, @Size(min = 2, max = 2) String country) {
	}

}
