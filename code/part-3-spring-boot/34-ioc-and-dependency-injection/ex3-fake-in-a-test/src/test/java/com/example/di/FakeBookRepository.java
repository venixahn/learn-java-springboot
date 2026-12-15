package com.example.di;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A fake: a real, working BookRepository, but tiny and starting empty. Lives only in src/test. */
class FakeBookRepository implements BookRepository {

    private final Map<Long, Book> books = new LinkedHashMap<>();

    @Override
    public List<Book> findAll() {
        return new ArrayList<>(books.values());
    }

    @Override
    public Optional<Book> findById(long id) {
        return Optional.ofNullable(books.get(id));
    }

    @Override
    public Book save(Book book) {
        Book stored = new Book(books.size() + 1L, book.title(), book.author(), book.year());
        books.put(stored.id(), stored);
        return stored;
    }
}
