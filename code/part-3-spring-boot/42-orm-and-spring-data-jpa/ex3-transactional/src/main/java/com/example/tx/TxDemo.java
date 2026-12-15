package com.example.tx;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class TxDemo implements CommandLineRunner {

	// A task that may throw any exception, checked or not.
	interface Step {
		void run() throws Exception;
	}

	private final ShelfService shelf;
	private final BookRepository books;

	public TxDemo(ShelfService shelf, BookRepository books) {
		this.shelf = shelf;
		this.books = books;
	}

	@Override
	public void run(String... args) {
		attempt("1. without @Transactional", shelf::addTwoWithoutTransaction);
		attempt("2. with @Transactional", shelf::addTwoInTransaction);
		attempt("3. @Transactional, checked exception", shelf::addThenCheckedException);
		attempt("4. @Transactional(rollbackFor = Exception.class)", shelf::addThenCheckedExceptionWithRollbackFor);
		System.out.println("-- is the service a proxy?");
		System.out.println(shelf.getClass().getName());
	}

	private void attempt(String title, Step step) {
		books.deleteAllInBatch();          // one DELETE statement: start each case with an empty table
		System.out.println("-- " + title);
		try {
			step.run();
		} catch (Exception e) {
			System.out.println("failed: " + e.getClass().getSimpleName() + ": " + firstLine(e.getMessage()));
		}
		System.out.println("books stored afterwards: "
				+ books.findAll().stream().map(Book::getTitle).toList());
	}

	private static String firstLine(String message) {
		return message == null ? "" : message.lines().findFirst().orElse("");
	}

}
