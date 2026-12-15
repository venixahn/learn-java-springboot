package com.example.jdbc;

/** One row of the book table, as a Java object. id is null until the database assigns one. */
public record Book(Long id, String title, String author, int year) {

    public Book withId(long newId) {
        return new Book(newId, title, author, year);
    }
}
