package com.example.context;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class ContextDemo implements CommandLineRunner {

	private final LibraryService library;
	private final BookRepository books;

	public ContextDemo(LibraryService library, BookRepository books) {
		this.library = library;
		this.books = books;
	}

	@Override
	public void run(String... args) {
		long id = books.save(new Book("Clean Code")).getId();

		System.out.println("-- 1. two findById calls without a transaction");
		Book a = books.findById(id).orElseThrow();
		Book b = books.findById(id).orElseThrow();
		System.out.println("same object: " + (a == b));

		System.out.println("-- 2. two findById calls in one transaction");
		library.loadTwice(id);

		System.out.println("-- 3. change a loaded book in a transaction, no save()");
		library.renameWithoutSave(id, "Clean Code (2nd ed.)");
		System.out.println("title now: " + books.findById(id).orElseThrow().getTitle());

		System.out.println("-- 4. change a loaded book outside a transaction, no save()");
		Book detached = books.findById(id).orElseThrow();
		detached.setTitle("Clean Code (detached edit)");
		System.out.println("title now: " + books.findById(id).orElseThrow().getTitle());

		System.out.println("-- 5. ...and with save(): it is merged back");
		books.save(detached);
		System.out.println("title now: " + books.findById(id).orElseThrow().getTitle());

		System.out.println("-- 6. set the same value in a transaction");
		library.setSameTitle(id);
	}

}
