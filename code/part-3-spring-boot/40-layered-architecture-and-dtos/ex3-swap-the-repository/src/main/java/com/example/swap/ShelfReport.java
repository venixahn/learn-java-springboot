package com.example.swap;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class ShelfReport implements CommandLineRunner {

	private final BookService service;

	public ShelfReport(BookService service) {
		this.service = service;
	}

	@Override
	public void run(String... args) {
		System.out.println("BookService uses: " + service.storage());
		service.add("Effective Java", "Joshua Bloch", 2018);
		service.add("Clean Code", "Robert C. Martin", 2008);
		service.list().forEach(book -> System.out.println("  " + book));
	}

}
