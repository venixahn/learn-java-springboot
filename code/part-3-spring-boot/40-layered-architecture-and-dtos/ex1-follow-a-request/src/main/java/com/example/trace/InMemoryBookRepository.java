package com.example.trace;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

// Repository layer: knows HOW books are stored. Here: a map.
@Repository
public class InMemoryBookRepository implements BookRepository {

	private final Map<Long, Book> books = new ConcurrentHashMap<>(
			Map.of(1L, new Book(1L, "Clean Code", 2008)));
	private final AtomicLong nextId = new AtomicLong(2);

	@Override
	public Optional<Book> findById(Long id) {
		Optional<Book> found = Optional.ofNullable(books.get(id));
		System.out.println("      repository.findById(" + id + ") -> " + found);
		return found;
	}

	@Override
	public Book save(Book book) {
		Book stored = new Book(nextId.getAndIncrement(), book.title(), book.year());
		books.put(stored.id(), stored);
		System.out.println("      repository.save(" + book + ") -> " + stored);
		return stored;
	}

}
