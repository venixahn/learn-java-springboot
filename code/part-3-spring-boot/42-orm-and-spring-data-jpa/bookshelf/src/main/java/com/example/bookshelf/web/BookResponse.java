package com.example.bookshelf.web;

import com.example.bookshelf.domain.Book;

// What a client gets back: the JSON shape of the API, chosen field by field.
public record BookResponse(Long id, String title, String author, int year) {

	// Mapping: domain object -> DTO. The only place that knows both shapes.
	public static BookResponse from(Book book) {
		return new BookResponse(book.id(), book.title(), book.author(), book.year());
	}

}
