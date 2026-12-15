package com.example.tx;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Each method saves a good book, then a bad one (author null) or throws.
// Spring wraps @Transactional methods in a proxy: begin before the call,
// commit if the method returns, roll back if it throws (by default: unchecked exceptions only).
@Service
public class ShelfService {

	private final BookRepository books;

	public ShelfService(BookRepository books) {
		this.books = books;
	}

	// No @Transactional: each save() runs in its own short transaction (like auto-commit).
	public void addTwoWithoutTransaction() {
		books.save(new Book("Refactoring", "Martin Fowler"));
		books.save(new Book("Mystery", null));
	}

	// One transaction around both saves.
	@Transactional
	public void addTwoInTransaction() {
		books.save(new Book("Refactoring", "Martin Fowler"));
		books.save(new Book("Mystery", null));
	}

	// A checked exception does NOT roll back by default.
	@Transactional
	public void addThenCheckedException() throws Exception {
		books.save(new Book("Refactoring", "Martin Fowler"));
		throw new Exception("checked: the shelf is full");
	}

	// rollbackFor makes checked exceptions roll back too.
	@Transactional(rollbackFor = Exception.class)
	public void addThenCheckedExceptionWithRollbackFor() throws Exception {
		books.save(new Book("Refactoring", "Martin Fowler"));
		throw new Exception("checked: the shelf is full");
	}

}
