package com.example.bookshelf.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import com.example.bookshelf.domain.Book;

// A JPA slice: entities, Spring Data repositories, Hibernate and an in-memory database,
// nothing else (no controllers, no services, no CommandLineRunners, so no seed data).
// Every test runs in a transaction that is rolled back at the end.
@DataJpaTest
class BookRepositoryTest {

	@Autowired
	BookRepository repository;

	@Autowired
	TestEntityManager entityManager; // to set up rows without going through the repository

	@BeforeEach
	void insertBooks() {
		entityManager.persist(new Book(null, "Effective Java", "Joshua Bloch", 2018));
		entityManager.persist(new Book(null, "Java Puzzlers", "Joshua Bloch", 2005));
		entityManager.persist(new Book(null, "Clean Code", "Robert C. Martin", 2008));
		entityManager.persist(new Book(null, "Clean Architecture", "Robert C. Martin", 2017));
		entityManager.flush(); // send the INSERTs now
	}

	@Test
	void derivedQueryFindsByAuthorIgnoringCase() {
		assertThat(repository.findByAuthorContainingIgnoreCaseOrderById("BLOCH"))
				.extracting(Book::title)
				.containsExactly("Effective Java", "Java Puzzlers");
	}

	@Test
	void queryMethodSearchesTitlesSortedByTitle() {
		assertThat(repository.searchByTitle("clean"))
				.extracting(Book::title)
				.containsExactly("Clean Architecture", "Clean Code");
	}

	@Test
	void eachTestStartsFromTheSameRows() {
		assertThat(repository.count()).isEqualTo(4);
	}

}
