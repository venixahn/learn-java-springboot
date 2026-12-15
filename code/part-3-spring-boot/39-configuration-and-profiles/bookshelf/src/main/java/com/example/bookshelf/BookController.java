package com.example.bookshelf;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// The /books REST API. The DispatcherServlet (Spring's front controller) finds these
// methods through their mapping annotations, converts the inputs, calls the method and
// turns the return value into JSON with Jackson.
// The request body is a Book too, for now: its id is ignored. Lesson 40 adds separate DTOs.
// Lesson 39: GET /books gains an optional limit, capped by the bookshelf.max-limit setting.
@RestController
@RequestMapping("/books")
public class BookController {

	private final BookCatalog catalog;
	private final BookshelfProperties properties;

	public BookController(BookCatalog catalog, BookshelfProperties properties) {
		this.catalog = catalog;
		this.properties = properties;
	}

	// GET /books, GET /books?author=bloch, GET /books?limit=2
	// At most bookshelf.max-limit books are returned, whatever limit the client asks for.
	@GetMapping
	public List<Book> list(@RequestParam(required = false) String author,
			@RequestParam(required = false) Integer limit) {
		List<Book> books = author == null ? catalog.findAll() : catalog.findByAuthor(author);
		int max = properties.maxLimit();
		int size = limit == null ? max : Math.clamp(limit, 0, max);
		return books.stream().limit(size).toList();
	}

	// GET /books/2 -> 200 with the book, or 404 with no body
	@GetMapping("/{id}")
	public ResponseEntity<Book> get(@PathVariable long id) {
		return catalog.findById(id)
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}

	// POST /books -> 201 Created, a Location header and the new book
	@PostMapping
	public ResponseEntity<Book> create(@RequestBody Book input) {
		Book book = catalog.add(input.title(), input.author(), input.year());
		return ResponseEntity.created(URI.create("/books/" + book.id())).body(book);
	}

	// PUT /books/2 -> 200 with the replaced book, or 404
	@PutMapping("/{id}")
	public ResponseEntity<Book> update(@PathVariable long id, @RequestBody Book input) {
		return catalog.update(id, input.title(), input.author(), input.year())
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}

	// DELETE /books/2 -> 204 No Content, or 404
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		if (catalog.delete(id)) {
			return ResponseEntity.noContent().build();
		}
		return ResponseEntity.notFound().build();
	}

}
