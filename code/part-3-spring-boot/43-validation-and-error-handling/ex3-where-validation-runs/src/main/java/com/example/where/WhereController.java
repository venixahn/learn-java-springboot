package com.example.where;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

@RestController
public class WhereController {

	private final ShelfService shelves;

	public WhereController(ShelfService shelves) {
		this.shelves = shelves;
	}

	// 1. The record has @NotBlank, but nobody asked for validation: nothing is checked.
	@PostMapping("/without-valid")
	@ResponseStatus(HttpStatus.CREATED)
	public NewBook withoutValid(@RequestBody NewBook book) {
		return book;
	}

	// 2. @Valid: checked before the method runs -> MethodArgumentNotValidException
	@PostMapping("/with-valid")
	@ResponseStatus(HttpStatus.CREATED)
	public NewBook withValid(@Valid @RequestBody NewBook book) {
		return book;
	}

	// 3. Constraints directly on simple parameters: Spring MVC validates them too
	//    (built-in method validation) -> HandlerMethodValidationException
	@GetMapping("/books")
	public List<String> list(@RequestParam @Min(1) @Max(50) int limit) {
		return List.of("limit=" + limit);
	}

	@GetMapping("/books/{id}")
	public String get(@PathVariable @Positive long id) {
		return "book " + id;
	}

	// 4. Validation in the service layer (@Validated) -> ConstraintViolationException
	@GetMapping("/shelves/{code}")
	public String shelf(@PathVariable String code) {
		return shelves.label(code);
	}

}
