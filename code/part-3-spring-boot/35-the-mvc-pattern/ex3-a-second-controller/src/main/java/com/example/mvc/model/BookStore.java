package com.example.mvc.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The books, kept in memory. Part of the model: the data and the rules for changing it.
 * Unchanged from lesson 33 except for the package.
 * Requests can run on several threads at once, so every method is synchronized.
 */
public class BookStore {

    private final Map<Long, Book> books = new TreeMap<>();   // sorted by id
    private long nextId = 1;

    public BookStore() {
        add("Effective Java", "Joshua Bloch", 2018);
        add("Clean Code", "Robert C. Martin", 2008);
        add("Head First Design Patterns", "Eric Freeman", 2004);
    }

    public synchronized List<Book> findAll() {
        return new ArrayList<>(books.values());
    }

    public synchronized Optional<Book> findById(long id) {
        return Optional.ofNullable(books.get(id));
    }

    public synchronized Book add(String title, String author, int year) {
        Book book = new Book(nextId++, title, author, year);
        books.put(book.id(), book);
        return book;
    }

    /** Replaces the book with this id; empty if there is none. */
    public synchronized Optional<Book> update(long id, String title, String author, int year) {
        if (!books.containsKey(id)) {
            return Optional.empty();
        }
        Book book = new Book(id, title, author, year);
        books.put(id, book);
        return Optional.of(book);
    }

    /** True if a book was removed. */
    public synchronized boolean delete(long id) {
        return books.remove(id) != null;
    }
}
