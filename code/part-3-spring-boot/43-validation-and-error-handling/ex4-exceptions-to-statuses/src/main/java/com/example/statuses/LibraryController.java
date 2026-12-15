package com.example.statuses;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class LibraryController {

	@GetMapping("/shelf")
	public String shelf() {
		throw new ShelfFullException("A1"); // way 1: @ResponseStatus on the class
	}

	@GetMapping("/vault")
	public String vault() {
		throw new ResponseStatusException(HttpStatus.FORBIDDEN, "members only"); // way 2
	}

	@GetMapping("/loan")
	public String loan() {
		throw new LoanLimitException(5); // way 3: ErrorResponseException
	}

	@GetMapping("/books/7")
	public String book() {
		throw new BookNotFoundException(7); // way 4: @ExceptionHandler in the advice
	}

	@GetMapping("/search")
	public String search() {
		throw new IllegalArgumentException("empty search");
	}

	// A handler inside a controller applies to this controller only,
	// and wins over the advice's handler for the same exception.
	@ExceptionHandler(IllegalArgumentException.class)
	public ProblemDetail localBadArgument(IllegalArgumentException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "controller: " + ex.getMessage());
	}

}
