package com.example.mvc.model;

/**
 * One book on the shelf. Part of the model: plain data, no idea about HTTP, JSON or HTML.
 * (In lesson 33, Book had a toJson() method; that job has moved to the view.)
 */
public record Book(long id, String title, String author, int year) {
}
