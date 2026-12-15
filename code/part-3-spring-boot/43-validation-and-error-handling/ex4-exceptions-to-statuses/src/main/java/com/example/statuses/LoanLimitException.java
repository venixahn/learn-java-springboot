package com.example.statuses;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

// Way 3: the exception carries its own ProblemDetail (ErrorResponseException).
public class LoanLimitException extends ErrorResponseException {

	public LoanLimitException(int limit) {
		super(HttpStatus.UNPROCESSABLE_CONTENT, problem(limit), null);
	}

	private static ProblemDetail problem(int limit) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT,
				"a member may borrow at most " + limit + " books");
		problem.setType(URI.create("https://example.com/problems/loan-limit"));
		problem.setTitle("Loan limit reached");
		problem.setProperty("limit", limit);
		return problem;
	}

}
