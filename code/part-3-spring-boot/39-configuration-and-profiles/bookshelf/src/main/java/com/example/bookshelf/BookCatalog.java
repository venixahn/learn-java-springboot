package com.example.bookshelf;

import java.time.Clock;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// The in-memory catalog: one shared instance (singleton) for the whole application.
// Lesson 39: whether it starts with the three sample books is a setting (bookshelf.seed-data).
@Service
public class BookCatalog {

	private static final Logger log = LoggerFactory.getLogger(BookCatalog.class);

	// Tomcat serves requests on many threads (lesson 33), so the map must be thread-safe.
	private final Map<Long, Book> books = new ConcurrentHashMap<>();
	private final AtomicLong nextId = new AtomicLong(1);

	private final Notifier notifier;
	private final Clock clock;
	private final BookshelfProperties properties;

	// Constructor injection: Spring passes the @Primary Notifier, the Clock from AppConfig
	// and the bound bookshelf.* settings.
	public BookCatalog(Notifier notifier, Clock clock, BookshelfProperties properties) {
		this.notifier = notifier;
		this.clock = clock;
		this.properties = properties;
		log.info("1. constructor: notifier={}, clock={}", notifier.getClass().getSimpleName(), clock.getZone());
	}

	// Runs once, after the constructor, when all dependencies are in place.
	@PostConstruct
	void seed() {
		if (!properties.seedData()) {
			log.info("2. @PostConstruct: bookshelf.seed-data=false, starting empty");
			return;
		}
		add("Effective Java", "Joshua Bloch", 2018);
		add("Clean Code", "Robert C. Martin", 2008);
		add("Head First Design Patterns", "Eric Freeman", 2004);
		log.info("2. @PostConstruct: seeded {} books at {} UTC", books.size(),
				LocalTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
	}

	// Runs once, when the application context closes.
	@PreDestroy
	void close() {
		log.info("@PreDestroy: closing the catalog with {} books", books.size());
	}

	public List<Book> findAll() {
		List<Book> all = new ArrayList<>(books.values());
		all.sort((a, b) -> Long.compare(a.id(), b.id()));
		return all;
	}

	public Optional<Book> findById(long id) {
		return Optional.ofNullable(books.get(id));
	}

	public Book add(String title, String author, int year) {
		Book book = new Book(nextId.getAndIncrement(), title, author, year);
		books.put(book.id(), book);
		log.debug("stored {}", book);
		notifier.send("added #" + book.id() + " " + book.title());
		return book;
	}

	public List<Book> findByAuthor(String author) {
		String wanted = author.toLowerCase();
		return findAll().stream()
				.filter(book -> book.author().toLowerCase().contains(wanted))
				.toList();
	}

	// Replaces the book with this id; empty if there is no such book.
	public Optional<Book> update(long id, String title, String author, int year) {
		Book updated = new Book(id, title, author, year);
		if (books.replace(id, updated) == null) {
			return Optional.empty();
		}
		notifier.send("updated #" + id + " " + title);
		return Optional.of(updated);
	}

	// Returns true if a book was removed.
	public boolean delete(long id) {
		Book removed = books.remove(id);
		if (removed == null) {
			return false;
		}
		notifier.send("removed #" + id + " " + removed.title());
		return true;
	}

	public int count() {
		return books.size();
	}

}
