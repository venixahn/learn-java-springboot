package com.example.bookshelf.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.bookshelf.BookshelfProperties;
import com.example.bookshelf.domain.Book;
import com.example.bookshelf.repository.BookRepository;

// The service layer: the application's rules, with no HTTP and no storage details.
// Lesson 42: the repository is now Spring Data JPA, and the methods that change data
// run in a transaction (@Transactional): all of their SQL is committed together, or rolled back.
// Lesson 43: find, update and delete throw BookNotFoundException for an unknown id.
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

	// Lesson 43: returns the book or throws; no Optional for the caller to unpack.
	public Book find(long id) {
		return repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
	}

	// Rule: a new book always gets its id from the database.
	@Transactional
	public Book add(String title, String author, int year) {
		Book saved = repository.save(new Book(null, title, author, year));
		notifier.send("added #" + saved.id() + " " + saved.title());
		return saved;
	}

	// Loads the book (or throws) and changes it. There is no save() call: inside a transaction
	// the loaded Book is "managed", and Hibernate writes its changes with an UPDATE at commit.
	@Transactional
	public Book update(long id, String title, String author, int year) {
		Book book = find(id);
		book.change(title, author, year);
		notifier.send("updated #" + id + " " + title);
		return book;
	}

	@Transactional
	public void delete(long id) {
		Book book = find(id);
		repository.delete(book);
		notifier.send("removed #" + id + " " + book.title());
	}

	public long count() {
		return repository.count();
	}

}
