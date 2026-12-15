package com.example.bookshelf.domain;

// The domain object: what the application is about. Every layer may use it.
// It is not the JSON format of the API (that is BookResponse in the web package),
// so it can change without changing what clients see.
// id is null for a book that has not been saved yet; the repository assigns it.
public record Book(Long id, String title, String author, int year) {
}
