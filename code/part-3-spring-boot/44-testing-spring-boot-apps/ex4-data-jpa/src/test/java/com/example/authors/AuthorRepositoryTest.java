package com.example.authors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.jdbc.Sql;

// @DataJpaTest: each test method runs in its own transaction, rolled back at the end.
// The tests run in @Order so that test 2 can show what test 1 left behind (nothing).
@DataJpaTest(showSql = false)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthorRepositoryTest {

	@Autowired
	AuthorRepository repository;

	@Test
	@Order(1)
	void saveAndFind() {
		Author saved = repository.save(new Author("Joshua Bloch"));
		System.out.println("test 1: saved id " + saved.getId() + ", count " + repository.count());
		assertThat(repository.findByName("Joshua Bloch")).isPresent();
	}

	@Test
	@Order(2)
	void theFirstTestWasRolledBack() {
		System.out.println("test 2: count at start " + repository.count());
		Author saved = repository.save(new Author("Joshua Bloch")); // no clash: the first one is gone
		System.out.println("test 2: saved id " + saved.getId());
		assertThat(repository.count()).isEqualTo(1);
	}

	@Test
	@Order(3)
	void duplicateNameBreaksTheUniqueConstraint() {
		repository.save(new Author("Brian Goetz"));
		assertThatThrownBy(() -> repository.saveAndFlush(new Author("Brian Goetz")))
				.isInstanceOf(DataIntegrityViolationException.class)
				.satisfies(e -> System.out.println("test 3: " + e.getClass().getSimpleName()
						+ ", caused by " + e.getCause().getClass().getName()));
	}

	@Test
	@Order(4)
	@Sql("/three-authors.sql") // runs the script inside this test's transaction
	void rowsFromAnSqlScript() {
		assertThat(repository.findByNameStartingWithOrderByName("B"))
				.extracting(Author::getName)
				.containsExactly("Barbara Liskov", "Brian Goetz");
		System.out.println("test 4: count " + repository.count());
	}

}
