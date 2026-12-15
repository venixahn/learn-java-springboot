package com.example.bookshelf.repository;

import java.util.List;
import java.util.Optional;

import com.example.bookshelf.domain.Book;

// The repository layer's contract: store and find books, nothing else.
// The service depends on this interface, never on a concrete class, so the storage
// can be swapped (lesson 42 replaces InMemoryBookRepository with Spring Data JPA).
// The method names and shapes follow Spring Data's conventions on purpose.
public interface BookRepository {

	List<Book> findAll();

	Optional<Book> findById(Long id);

	List<Book> findByAuthorContainingIgnoreCase(String author);

	// Saves a new book (id == null: assigns the next id) or replaces an existing one.
	Book save(Book book);

	boolean existsById(Long id);

	void deleteById(Long id);

	long count();

}
