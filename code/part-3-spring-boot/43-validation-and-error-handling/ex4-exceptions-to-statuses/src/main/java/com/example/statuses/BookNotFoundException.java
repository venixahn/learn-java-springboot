package com.example.statuses;

// Way 4: a plain exception; an @ExceptionHandler in an advice decides the response.
public class BookNotFoundException extends RuntimeException {

	public BookNotFoundException(long id) {
		super("no book with id " + id);
	}

}
