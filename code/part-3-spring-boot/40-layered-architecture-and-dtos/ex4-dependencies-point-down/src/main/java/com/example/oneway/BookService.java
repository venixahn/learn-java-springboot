package com.example.oneway;

import java.util.List;

import org.springframework.stereotype.Service;

// The rule (normalize the title) lives here and is applied BEFORE calling down.
@Service
public class BookService {

	private final BookRepository repository;

	public BookService(BookRepository repository) {
		this.repository = repository;
	}

	public String normalize(String title) {
		return title.strip().replaceAll("\\s+", " ");
	}

	public void add(String title) {
		repository.save(normalize(title));
	}

	public List<String> list() {
		return repository.findAll();
	}

}
