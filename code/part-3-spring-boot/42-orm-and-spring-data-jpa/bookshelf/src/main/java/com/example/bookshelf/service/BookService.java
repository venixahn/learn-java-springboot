package com.example.bookshelf.service;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.bookshelf.BookshelfProperties;
import com.example.bookshelf.domain.Book;
import com.example.bookshelf.repository.BookRepository;

// The service layer: the application's rules, with no HTTP and no storage details.
// Lesson 42: the repository is now Spring Data JPA, and the methods that change data
// run in a transaction (@Transactional): all of their SQL is committed together, or rolled back.
@Service
public class BookService {

	private final BookRepository repository;
	private final Notifier notifier;
	private final BookshelfProperties properties;

	// Spring injects the repository object that Spring Data generated, and the @Primary Notifier.
	public BookService(BookRepository repository, Notifier notifier, BookshelfProperties properties) {
		this.repository = repository;
		this.notifier = notifier;
		this.properties = properties;
	}

	// Rule: never return more than bookshelf.max-limit books, whatever the caller asks for.
	public List<Book> list(String author, Integer limit) {
		List<Book> books = author == null
				? repository.findAll(Sort.by("id"))
				: repository.findByAuthorContainingIgnoreCaseOrderById(author);
		int max = properties.maxLimit();
		int size = limit == null ? max : Math.clamp(limit, 0, max);
		return books.stream().limit(size).toList();
	}

	public List<Book> searchByTitle(String word) {
		return repository.searchByTitle(word);
	}

	public Optional<Book> find(long id) {
		return repository.findById(id);
	}

	// Rule: a new book always gets its id from the database.
	@Transactional
	public Book add(String title, String author, int year) {
		Book saved = repository.save(new Book(null, title, author, year));
		notifier.send("added #" + saved.id() + " " + saved.title());
		return saved;
	}

	// Loads the book and changes it. There is no save() call: inside a transaction the
	// loaded Book is "managed", and Hibernate writes its changes with an UPDATE at commit.
	@Transactional
	public Optional<Book> update(long id, String title, String author, int year) {
		Optional<Book> book = repository.findById(id);
		book.ifPresent(b -> {
			b.change(title, author, year);
			notifier.send("updated #" + id + " " + title);
		});
		return book;
	}

	// Returns true if a book was removed.
	@Transactional
	public boolean delete(long id) {
		Optional<Book> book = repository.findById(id);
		if (book.isEmpty()) {
			return false;
		}
		repository.delete(book.get());
		notifier.send("removed #" + id + " " + book.get().title());
		return true;
	}

	public long count() {
		return repository.count();
	}

}
