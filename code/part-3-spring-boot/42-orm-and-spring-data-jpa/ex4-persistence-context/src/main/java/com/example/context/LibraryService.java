package com.example.context;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Every method here runs in ONE transaction, and so with ONE persistence context:
// Hibernate's map of "row id -> the object already loaded for it".
@Service
public class LibraryService {

	private final BookRepository books;

	public LibraryService(BookRepository books) {
		this.books = books;
	}

	@Transactional
	public void loadTwice(long id) {
		Book a = books.findById(id).orElseThrow();
		Book b = books.findById(id).orElseThrow();   // answered from the persistence context
		System.out.println("same object: " + (a == b));
	}

	@Transactional
	public void renameWithoutSave(long id, String title) {
		Book book = books.findById(id).orElseThrow();
		book.setTitle(title);                        // no save(): the change is found at commit
		System.out.println("setTitle done, method returns, commit follows");
	}

	@Transactional
	public void setSameTitle(long id) {
		Book book = books.findById(id).orElseThrow();
		book.setTitle(book.getTitle());              // nothing really changed: no UPDATE
		System.out.println("setTitle with the same value done");
	}

}
