package com.example.relations;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {

	private final AuthorRepository authors;
	private final BookRepository books;

	public CatalogService(AuthorRepository authors, BookRepository books) {
		this.authors = authors;
		this.books = books;
	}

	@Transactional
	public void seed() {
		Author bloch = authors.save(new Author("Joshua Bloch"));
		Author martin = authors.save(new Author("Robert C. Martin"));
		Author freeman = authors.save(new Author("Eric Freeman"));
		authors.save(new Author("Kathy Sierra"));
		books.save(new Book("Effective Java", bloch));
		books.save(new Book("Clean Code", martin));
		books.save(new Book("Clean Architecture", martin));
		books.save(new Book("Head First Design Patterns", freeman));
	}

	// Lazy loading needs an open persistence context, so these run in a (read-only) transaction.
	@Transactional(readOnly = true)
	public void booksByOneAuthor(String name) {
		books.findByAuthorNameOrderByTitle(name)
				.forEach(b -> System.out.println(b.getTitle() + " | " + b.getAuthor().getName()));
	}

	@Transactional(readOnly = true)
	public void countPerAuthorLazily() {
		for (Author a : authors.findAllByOrderByName()) {
			System.out.println(a.getName() + " | " + a.getBooks().size());   // one SELECT per author
		}
	}

	@Transactional(readOnly = true)
	public void countPerAuthorWithJoinFetch() {
		for (Author a : authors.findAllWithBooks()) {
			System.out.println(a.getName() + " | " + a.getBooks().size());   // already loaded
		}
	}

}
