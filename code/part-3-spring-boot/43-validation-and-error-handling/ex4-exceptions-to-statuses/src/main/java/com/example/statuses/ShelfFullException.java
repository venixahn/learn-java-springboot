package com.example.statuses;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Way 1: the status is fixed on the exception class.
@ResponseStatus(HttpStatus.CONFLICT)
public class ShelfFullException extends RuntimeException {

	public ShelfFullException(String shelf) {
		super("shelf " + shelf + " is full");
	}

}
