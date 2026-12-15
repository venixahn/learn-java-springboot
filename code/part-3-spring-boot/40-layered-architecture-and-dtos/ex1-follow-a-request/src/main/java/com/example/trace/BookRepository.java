package com.example.trace;

import java.util.Optional;

public interface BookRepository {

	Optional<Book> findById(Long id);

	Book save(Book book);

}
