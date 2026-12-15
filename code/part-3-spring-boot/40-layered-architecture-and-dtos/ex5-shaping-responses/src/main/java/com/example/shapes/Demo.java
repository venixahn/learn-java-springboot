package com.example.shapes;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

// Writes the JSON that a controller would return, with Spring Boot's JsonMapper.
@Component
public class Demo implements CommandLineRunner {

	private final JsonMapper json;

	public Demo(JsonMapper json) {
		this.json = json;
	}

	@Override
	public void run(String... args) {
		List<Book> books = List.of(
				new Book(1L, "Effective Java", new Author("Joshua", "Bloch"), 2018),
				new Book(2L, "Clean Code", new Author("Robert C.", "Martin"), 2008));

		System.out.println("GET /books/1 if the domain object were returned:");
		System.out.println("  " + json.writeValueAsString(books.get(0)));
		System.out.println("GET /books/1 with BookResponse (same JSON as before the refactoring):");
		System.out.println("  " + json.writeValueAsString(BookResponse.from(books.get(0))));
		System.out.println("GET /books with BookSummary:");
		System.out.println("  " + json.writeValueAsString(books.stream().map(BookSummary::from).toList()));
	}

}
