package com.example.bookshelf.web;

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

import com.example.bookshelf.service.BookService;

import jakarta.validation.Valid;

// The web layer: HTTP in, HTTP out. It reads the request, calls the service,
// and maps the result to a DTO and a status code. No rules, no storage.
// Lesson 43: no error handling in here any more; see ApiExceptionHandler.
@RestController
@RequestMapping("/books")
public class BookController {

	private final BookService service;

	public BookController(BookService service) {
		this.service = service;
	}

	// GET /books, GET /books?author=bloch, GET /books?limit=2
	@GetMapping
	public List<BookResponse> list(@RequestParam(required = false) String author,
			@RequestParam(required = false) Integer limit) {
		return service.list(author, limit).stream()
				.map(BookResponse::from)
				.toList();
	}

	// GET /books/search?title=code -> books whose title contains the word (a @Query method)
	@GetMapping("/search")
	public List<BookResponse> search(@RequestParam String title) {
		return service.searchByTitle(title).stream()
				.map(BookResponse::from)
				.toList();
	}

	// GET /books/2 -> 200 with the book. An unknown id makes the service throw
	// BookNotFoundException, which ApiExceptionHandler turns into a 404 problem.
	@GetMapping("/{id}")
	public BookResponse get(@PathVariable long id) {
		return BookResponse.from(service.find(id));
	}

	// POST /books -> 201 Created, a Location header and the new book.
	// @Valid: check BookRequest's constraints before this method runs; if any fails,
	// the method is never called and the client gets a 400.
	@PostMapping
	public ResponseEntity<BookResponse> create(@Valid @RequestBody BookRequest request) {
		BookResponse created = BookResponse.from(
				service.add(request.title(), request.author(), request.year()));
		return ResponseEntity.created(URI.create("/books/" + created.id())).body(created);
	}

	// PUT /books/2 -> 200 with the replaced book; 400 for invalid input, 404 for an unknown id
	@PutMapping("/{id}")
	public BookResponse update(@PathVariable long id, @Valid @RequestBody BookRequest request) {
		return BookResponse.from(
				service.update(id, request.title(), request.author(), request.year()));
	}

	// DELETE /books/2 -> 204 No Content, or 404 for an unknown id
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

}
