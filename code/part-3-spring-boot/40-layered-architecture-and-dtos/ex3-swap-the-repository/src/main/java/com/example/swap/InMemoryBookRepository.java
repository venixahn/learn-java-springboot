package com.example.swap;

import java.util.ArrayList;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

// Active unless the "jdbc" profile is on.
@Repository
@Profile("!jdbc")
public class InMemoryBookRepository implements BookRepository {

	private final List<Book> books = new ArrayList<>();

	@Override
	public List<Book> findAll() {
		return List.copyOf(books);
	}

	@Override
	public Book save(Book book) {
		Book stored = new Book((long) books.size() + 1, book.title(), book.author(), book.year());
		books.add(stored);
		return stored;
	}

}
