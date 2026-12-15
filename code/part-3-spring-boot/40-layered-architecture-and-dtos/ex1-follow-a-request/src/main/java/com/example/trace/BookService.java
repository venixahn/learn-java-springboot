package com.example.trace;

import java.time.Year;
import java.util.Optional;

import org.springframework.stereotype.Service;

// Service layer: knows the RULES. It sees Book objects only: no JSON, no HTTP, no map.
@Service
public class BookService {

	private final BookRepository repository;

	public BookService(BookRepository repository) {
		this.repository = repository;
	}

	public Optional<Book> find(long id) {
		System.out.println("   service.find(" + id + ")");
		return repository.findById(id);
	}

	// Rule: a book from the future is rejected.
	public Book add(String title, int year) {
		System.out.println("   service.add(\"" + title + "\", " + year + ")");
		if (year > Year.now().getValue()) {
			throw new IllegalArgumentException("year " + year + " is in the future");
		}
		return repository.save(new Book(null, title, year));
	}

	// Rule: how old a book is, used by the web layer for its response.
	public int ageInYears(Book book) {
		return Year.now().getValue() - book.year();
	}

}
