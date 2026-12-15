package com.example.di.bookshelf;

import java.util.List;
import java.util.Optional;

/** Where books are kept. BookService only knows this interface. */
public interface BookRepository {
    List<Book> findAll();
    Optional<Book> findById(long id);
    Book save(Book book);
}
