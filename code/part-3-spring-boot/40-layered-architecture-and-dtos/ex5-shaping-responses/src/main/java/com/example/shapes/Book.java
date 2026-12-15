package com.example.shapes;

// The domain object after a refactoring: author used to be a String,
// now it is an Author record with two parts.
public record Book(Long id, String title, Author author, int year) {
}
