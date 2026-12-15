package com.example.bookshelf;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.example.bookshelf.web.BookRequest;
import com.example.bookshelf.web.BookResponse;

// The whole application: every bean, the real H2 database with the seed data, and an
// embedded Tomcat on a random free port. RestTestClient sends real HTTP requests to it.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class BookApiEndToEndTest {

	@LocalServerPort
	int port;

	@Autowired
	RestTestClient client; // already pointed at http://localhost:<port>

	@Test
	void seededBooksAreServed() {
		System.out.println("end-to-end test against port " + port);
		client.get().uri("/books/1")
				.exchange()
				.expectStatus().isOk()
				.expectBody(BookResponse.class)
				.isEqualTo(new BookResponse(1L, "Effective Java", "Joshua Bloch", 2018));
	}

	@Test
	void createReadDelete() {
		BookResponse created = client.post().uri("/books")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new BookRequest("Refactoring", "Martin Fowler", 2018))
				.exchange()
				.expectStatus().isCreated()
				.expectHeader().valueEquals("Location", "/books/4")
				.expectBody(BookResponse.class)
				.returnResult().getResponseBody();
		assertThat(created.title()).isEqualTo("Refactoring");

		client.get().uri("/books/{id}", created.id()).exchange().expectStatus().isOk();
		client.delete().uri("/books/{id}", created.id()).exchange().expectStatus().isNoContent();
		client.get().uri("/books/{id}", created.id()).exchange()
				.expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
				.expectBody().jsonPath("$.detail").isEqualTo("no book with id 4");
	}

	// Lesson 45: the endpoints we expose on purpose, and one we don't (lesson 46's container
	// healthcheck relies on /actuator/health).
	@Test
	void actuatorExposesHealthInfoAndMetricsOnly() {
		client.get().uri("/actuator/health").exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.status").isEqualTo("UP")
				.jsonPath("$.components.db.status").isEqualTo("UP");
		client.get().uri("/actuator/info").exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.build.artifact").isEqualTo("bookshelf");
		client.get().uri("/actuator/metrics/bookshelf.books").exchange().expectStatus().isOk();
		client.get().uri("/actuator/env").exchange().expectStatus().isNotFound();
	}

}
