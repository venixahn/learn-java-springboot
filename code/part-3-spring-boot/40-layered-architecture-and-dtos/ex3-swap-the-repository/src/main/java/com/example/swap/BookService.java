package com.example.swap;

import java.util.List;

import org.springframework.stereotype.Service;

// Not one line here mentions maps, SQL or H2: the service only knows the interface.
@Service
public class BookService {

	private final BookRepository repository;

	public BookService(BookRepository repository) {
		this.repository = repository;
	}

	public String storage() {
		return repository.getClass().getSimpleName();
	}

	public Book add(String title, String author, int year) {
		return repository.save(new Book(null, title, author, year));
	}

	public List<Book> list() {
		return repository.findAll();
	}

}
