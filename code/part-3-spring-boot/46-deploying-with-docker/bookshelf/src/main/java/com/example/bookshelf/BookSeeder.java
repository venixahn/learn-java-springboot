package com.example.bookshelf;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.example.bookshelf.domain.Book;
import com.example.bookshelf.repository.BookRepository;

// Puts the three sample books in the repository at startup (if bookshelf.seed-data is true
// and the repository is empty).
// It talks to the BookRepository interface, so it works with any implementation.
// @Order(1): runs before StartupReport (@Order(2)).
@Component
@Order(1)
public class BookSeeder implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(BookSeeder.class);

	private final BookRepository repository;
	private final BookshelfProperties properties;

	public BookSeeder(BookRepository repository, BookshelfProperties properties) {
		this.repository = repository;
		this.properties = properties;
	}

	@Override
	public void run(String... args) {
		if (!properties.seedData()) {
			log.info("bookshelf.seed-data=false, starting empty");
			return;
		}
		// Lesson 46: with a real database the books survive a restart; seed only an empty shelf.
		if (repository.count() > 0) {
			log.info("{} books already on the shelf, not seeding", repository.count());
			return;
		}
		repository.save(new Book(null, "Effective Java", "Joshua Bloch", 2018));
		repository.save(new Book(null, "Clean Code", "Robert C. Martin", 2008));
		repository.save(new Book(null, "Head First Design Patterns", "Eric Freeman", 2004));
		log.info("seeded {} books", repository.count());
	}

}
