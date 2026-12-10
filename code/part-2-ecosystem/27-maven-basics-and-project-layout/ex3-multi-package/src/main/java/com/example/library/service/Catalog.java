package com.example.library.service;

import com.example.library.model.Book;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Catalog {

    private final List<Book> books = new ArrayList<>();

    public void add(Book book) {
        books.add(book);
    }

    public List<Book> publishedBefore(int year) {
        return books.stream()
                .filter(b -> b.year() < year)
                .sorted(Comparator.comparingInt(Book::year))
                .toList();
    }

    public int size() {
        return books.size();
    }
}
