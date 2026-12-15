package com.example.bookshelf.web;

import java.util.Map;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.example.bookshelf.service.BookNotFoundException;

// One place that turns exceptions into HTTP error responses, for every controller.
// @RestControllerAdvice: its @ExceptionHandler methods apply to all controllers, and what
// they return is written as the response body (like a @RestController's return value).
// Extending ResponseEntityExceptionHandler adds handlers for Spring MVC's own exceptions
// (bad JSON, wrong type, missing parameter, unknown path, ...), which all answer with a
// ProblemDetail: the RFC 9457 "application/problem+json" format.
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	// Our own exception -> 404. The message is safe to show: we wrote it.
	@ExceptionHandler(BookNotFoundException.class)
	public ProblemDetail bookNotFound(BookNotFoundException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("Book not found");
		return problem;
	}

	// @Valid failed. The inherited handler already builds a 400 problem; we add an
	// "errors" property with one message per invalid field, so the client knows what to fix.
	@Override
	protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errors = new TreeMap<>();
		ex.getBindingResult().getFieldErrors().forEach(error -> errors.merge(
				error.getField(), error.getDefaultMessage(), (first, second) -> first + "; " + second));
		ProblemDetail problem = ex.getBody();
		problem.setProperty("errors", errors);
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	// Anything else is a bug or an outage. Log everything for us, tell the client nothing
	// internal: exception messages can contain SQL, file paths, host names or secrets.
	@ExceptionHandler(Exception.class)
	public ProblemDetail unexpected(Exception ex) {
		log.error("unexpected error", ex);
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"Something went wrong on our side.");
	}

}
