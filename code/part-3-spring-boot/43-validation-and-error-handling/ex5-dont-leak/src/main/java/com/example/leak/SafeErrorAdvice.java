package com.example.leak;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Active only with --spring.profiles.active=safe.
// The client gets a generic message plus an error id; the log gets the id, the message
// and the stack trace. Support can find the log entry from the id the user reports.
// (The tempting shortcut, detail = ex.getMessage(), would send the password to the client.)
@RestControllerAdvice
@Profile("safe")
public class SafeErrorAdvice {

	private static final Logger log = LoggerFactory.getLogger(SafeErrorAdvice.class);

	@ExceptionHandler(Exception.class)
	public ProblemDetail unexpected(Exception ex) {
		String errorId = UUID.randomUUID().toString();
		log.error("error id {}", errorId, ex);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"Something went wrong on our side. Please quote error id " + errorId + ".");
		problem.setProperty("errorId", errorId);
		return problem;
	}

}
