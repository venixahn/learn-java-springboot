package com.example.di;

import java.util.List;

/** Tightly coupled: it picks and builds its own collaborators with new. */
public class BookService {

    private final InMemoryBookRepository repository = new InMemoryBookRepository();
    private final EmailNotifier notifier = new EmailNotifier();

    public List<Book> listBooks() {
        return repository.findAll();
    }

    public Book addBook(String title, String author, int year) {
        Book saved = repository.save(new Book(null, title, author, year));
        notifier.send("added #" + saved.id() + " " + saved.title());
        return saved;
    }
}
