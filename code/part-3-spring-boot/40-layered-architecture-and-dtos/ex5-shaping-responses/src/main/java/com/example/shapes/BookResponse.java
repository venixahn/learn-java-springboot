package com.example.shapes;

// The detail shape of the API. Clients were promised "author": "First Last" as one string,
// so the mapping rebuilds that string from the new Author record.
public record BookResponse(Long id, String title, String author, int year) {

	public static BookResponse from(Book book) {
		Author a = book.author();
		return new BookResponse(book.id(), book.title(), a.firstName() + " " + a.lastName(), book.year());
	}

}
