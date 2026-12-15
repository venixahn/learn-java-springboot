package com.example.relations;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class RelationsDemo implements CommandLineRunner {

	private final CatalogService catalog;
	private final BookRepository books;

	public RelationsDemo(CatalogService catalog, BookRepository books) {
		this.catalog = catalog;
		this.books = books;
	}

	@Override
	public void run(String... args) {
		System.out.println("-- save 4 authors and 4 books");
		catalog.seed();

		System.out.println("-- derived query across the relationship: findByAuthorNameOrderByTitle");
		catalog.booksByOneAuthor("Robert C. Martin");

		System.out.println("-- books per author, lazy loading: 1 + N queries");
		catalog.countPerAuthorLazily();

		System.out.println("-- books per author with join fetch: 1 query");
		catalog.countPerAuthorWithJoinFetch();

		System.out.println("-- lazy author used after the transaction ended");
		Book first = books.findAll().getFirst();
		try {
			System.out.println(first.getAuthor().getName());
		} catch (RuntimeException e) {
			System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
		}
	}

}
