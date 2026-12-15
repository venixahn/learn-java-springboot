package com.example.bookshelf.repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import com.example.bookshelf.domain.Book;

// Storage in a map inside the JVM: gone when the program stops.
// @Repository is a @Component for the data-access layer.
@Repository
public class InMemoryBookRepository implements BookRepository {

	private static final Logger log = LoggerFactory.getLogger(InMemoryBookRepository.class);

	// Tomcat serves requests on many threads (lesson 33), so the map must be thread-safe.
	private final Map<Long, Book> books = new ConcurrentHashMap<>();
	private final AtomicLong nextId = new AtomicLong(1);

	@Override
	public List<Book> findAll() {
		return books.values().stream()
				.sorted(Comparator.comparing(Book::id))
				.toList();
	}

	@Override
	public Optional<Book> findById(Long id) {
		return Optional.ofNullable(books.get(id));
	}

	@Override
	public List<Book> findByAuthorContainingIgnoreCase(String author) {
		String wanted = author.toLowerCase();
		return findAll().stream()
				.filter(book -> book.author().toLowerCase().contains(wanted))
				.toList();
	}

	@Override
	public Book save(Book book) {
		Book stored = book.id() == null
				? new Book(nextId.getAndIncrement(), book.title(), book.author(), book.year())
				: book;
		books.put(stored.id(), stored);
		log.debug("stored {}", stored);
		return stored;
	}

	@Override
	public boolean existsById(Long id) {
		return books.containsKey(id);
	}

	@Override
	public void deleteById(Long id) {
		books.remove(id);
	}

	@Override
	public long count() {
		return books.size();
	}

}
