package com.example.bookshelf.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.bookshelf.BookshelfProperties;
import com.example.bookshelf.domain.Book;
import com.example.bookshelf.repository.BookRepository;

// The service layer: the application's rules, with no HTTP and no storage details.
// It speaks in domain objects (Book), never in DTOs, and never in ResponseEntity.
@Service
public class BookService {

	private final BookRepository repository;
	private final Notifier notifier;
	private final BookshelfProperties properties;

	// Spring injects the only BookRepository bean (InMemoryBookRepository, for now)
	// and the @Primary Notifier.
	public BookService(BookRepository repository, Notifier notifier, BookshelfProperties properties) {
		this.repository = repository;
		this.notifier = notifier;
		this.properties = properties;
	}

	// Rule: never return more than bookshelf.max-limit books, whatever the caller asks for.
	public List<Book> list(String author, Integer limit) {
		List<Book> books = author == null
				? repository.findAll()
				: repository.findByAuthorContainingIgnoreCase(author);
		int max = properties.maxLimit();
		int size = limit == null ? max : Math.clamp(limit, 0, max);
		return books.stream().limit(size).toList();
	}

	public Optional<Book> find(long id) {
		return repository.findById(id);
	}

	// Rule: a new book always gets its id from the repository.
	public Book add(String title, String author, int year) {
		Book saved = repository.save(new Book(null, title, author, year));
		notifier.send("added #" + saved.id() + " " + saved.title());
		return saved;
	}

	// Replaces the book with this id; empty if there is no such book.
	public Optional<Book> update(long id, String title, String author, int year) {
		if (!repository.existsById(id)) {
			return Optional.empty();
		}
		Book saved = repository.save(new Book(id, title, author, year));
		notifier.send("updated #" + id + " " + title);
		return Optional.of(saved);
	}

	// Returns true if a book was removed.
	public boolean delete(long id) {
		Optional<Book> book = repository.findById(id);
		if (book.isEmpty()) {
			return false;
		}
		repository.deleteById(id);
		notifier.send("removed #" + id + " " + book.get().title());
		return true;
	}

	public long count() {
		return repository.count();
	}

}
