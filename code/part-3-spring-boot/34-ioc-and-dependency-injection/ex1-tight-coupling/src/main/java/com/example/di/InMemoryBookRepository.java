package com.example.di;

import java.util.ArrayList;
import java.util.List;

public class InMemoryBookRepository {

    private final List<Book> books = new ArrayList<>();

    public InMemoryBookRepository() {
        System.out.println("  (new InMemoryBookRepository created)");
        save(new Book(null, "Effective Java", "Joshua Bloch", 2018));
        save(new Book(null, "Clean Code", "Robert C. Martin", 2008));
        save(new Book(null, "Head First Design Patterns", "Eric Freeman", 2004));
    }

    public List<Book> findAll() {
        return List.copyOf(books);
    }

    public Book save(Book book) {
        Book stored = new Book((long) books.size() + 1, book.title(), book.author(), book.year());
        books.add(stored);
        return stored;
    }
}
