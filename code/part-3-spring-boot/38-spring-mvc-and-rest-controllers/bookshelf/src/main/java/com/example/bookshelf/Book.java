package com.example.bookshelf;

// The domain object. A plain record: not a bean, the catalog creates and stores Book values.
public record Book(Long id, String title, String author, int year) {
}
