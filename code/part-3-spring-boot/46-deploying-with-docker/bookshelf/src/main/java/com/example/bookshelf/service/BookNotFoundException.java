package com.example.bookshelf.service;

// Lesson 43: the service says "there is no such book" with an exception instead of an
// empty Optional or false. It is unchecked (a RuntimeException), so the methods in
// between don't have to declare it, and it knows nothing about HTTP: turning it into
// a 404 is the web layer's job (ApiExceptionHandler).
public class BookNotFoundException extends RuntimeException {

	private final long id;

	public BookNotFoundException(long id) {
		super("no book with id " + id);
		this.id = id;
	}

	public long id() {
		return id;
	}

}
