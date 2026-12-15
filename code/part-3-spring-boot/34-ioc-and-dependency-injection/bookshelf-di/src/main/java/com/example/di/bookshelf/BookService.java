package com.example.di.bookshelf;

import com.example.di.container.Component;

import java.util.List;
import java.util.Optional;

@Component
public class BookService {

    private final BookRepository repository;
    private final Notifier notifier;

    // Everything BookService needs arrives through its constructor.
    // It never calls new on a repository or a notifier.
    public BookService(BookRepository repository, Notifier notifier) {
        this.repository = repository;
        this.notifier = notifier;
    }

    public List<Book> listBooks() {
        return repository.findAll();
    }

    public Optional<Book> findBook(long id) {
        return repository.findById(id);
    }

    public Book addBook(String title, String author, int year) {
        Book saved = repository.save(new Book(null, title, author, year));
        notifier.send("added #" + saved.id() + " " + saved.title());
        return saved;
    }
}
