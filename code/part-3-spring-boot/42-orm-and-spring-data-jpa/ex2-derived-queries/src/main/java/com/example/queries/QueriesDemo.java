package com.example.queries;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class QueriesDemo implements CommandLineRunner {

	private final BookRepository books;

	public QueriesDemo(BookRepository books) {
		this.books = books;
	}

	@Override
	public void run(String... args) {
		books.save(new Book("Effective Java", "Joshua Bloch", 2018));
		books.save(new Book("Java Puzzlers", "Joshua Bloch", 2005));
		books.save(new Book("Clean Code", "Robert C. Martin", 2008));
		books.save(new Book("Clean Architecture", "Robert C. Martin", 2017));
		books.save(new Book("Head First Design Patterns", "Eric Freeman", 2004));

		show("findByAuthor(\"Joshua Bloch\")", books.findByAuthor("Joshua Bloch"));
		show("findByYearLessThanOrderByYear(2008)", books.findByYearLessThanOrderByYear(2008));
		show("findByYearBetween(2005, 2010)", books.findByYearBetween(2005, 2010));
		show("findByTitleContainingIgnoreCase(\"CLEAN\")", books.findByTitleContainingIgnoreCase("CLEAN"));
		show("findByAuthorAndYearGreaterThan(\"Robert C. Martin\", 2010)",
				books.findByAuthorAndYearGreaterThan("Robert C. Martin", 2010));
		show("findByAuthorStartingWithOrYearGreaterThanEqual(\"Eric\", 2017)",
				books.findByAuthorStartingWithOrYearGreaterThanEqual("Eric", 2017));
		show("findFirstByOrderByYearDesc()", books.findFirstByOrderByYearDesc());
		show("countByAuthor(\"Joshua Bloch\")", books.countByAuthor("Joshua Bloch"));
		show("existsByTitle(\"Refactoring\")", books.existsByTitle("Refactoring"));
	}

	private static void show(String call, Object result) {
		System.out.println("   " + call + " -> " + result);
	}

}
