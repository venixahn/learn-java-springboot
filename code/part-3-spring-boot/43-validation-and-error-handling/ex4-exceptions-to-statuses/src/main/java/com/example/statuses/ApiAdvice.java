package com.example.statuses;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Applies to every controller. It does NOT extend ResponseEntityExceptionHandler.
@RestControllerAdvice
public class ApiAdvice {

	@ExceptionHandler(BookNotFoundException.class)
	public ProblemDetail notFound(BookNotFoundException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("Book not found");
		return problem;
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ProblemDetail badArgument(IllegalArgumentException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "advice: " + ex.getMessage());
	}

}
