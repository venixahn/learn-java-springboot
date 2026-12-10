package com.example.testing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Shelf {

    private final List<Book> books = new ArrayList<>();

    public void add(Book book) {
        if (book.year() > 2026) {
            throw new IllegalArgumentException("year in the future: " + book.year());
        }
        books.add(book);
    }

    /** Titles by one author, oldest first. */
    public List<String> titlesBy(String author) {
        return books.stream()
                .filter(b -> b.author().equals(author))
                .sorted(Comparator.comparingInt(Book::year))
                .map(Book::title)
                .toList();
    }
}
