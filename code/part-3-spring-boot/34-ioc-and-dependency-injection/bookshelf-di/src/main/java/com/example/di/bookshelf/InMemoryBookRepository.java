package com.example.di.bookshelf;

import com.example.di.container.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

@Component
public class InMemoryBookRepository implements BookRepository {

    private final Map<Long, Book> books = new TreeMap<>();   // sorted by id
    private long nextId = 1;

    public InMemoryBookRepository() {
        save(new Book(null, "Effective Java", "Joshua Bloch", 2018));
        save(new Book(null, "Clean Code", "Robert C. Martin", 2008));
        save(new Book(null, "Head First Design Patterns", "Eric Freeman", 2004));
    }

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
        Book stored = new Book(nextId++, book.title(), book.author(), book.year());
        books.put(stored.id(), stored);
        return stored;
    }
}
