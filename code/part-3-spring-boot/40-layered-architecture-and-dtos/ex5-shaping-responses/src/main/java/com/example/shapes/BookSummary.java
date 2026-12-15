package com.example.shapes;

// A smaller shape for lists: just enough to show a line and link to /books/{id}.
public record BookSummary(Long id, String title) {

	public static BookSummary from(Book book) {
		return new BookSummary(book.id(), book.title());
	}

}
