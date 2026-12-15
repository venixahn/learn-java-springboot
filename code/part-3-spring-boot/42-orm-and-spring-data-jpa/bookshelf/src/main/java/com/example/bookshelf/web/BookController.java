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

// The web layer: HTTP in, HTTP out. It reads the request, calls the service,
// and maps the result to a DTO and a status code. No rules, no storage.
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

	// GET /books/2 -> 200 with the book, or 404 with no body
	@GetMapping("/{id}")
	public ResponseEntity<BookResponse> get(@PathVariable long id) {
		return service.find(id)
				.map(BookResponse::from)
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}

	// POST /books -> 201 Created, a Location header and the new book
	@PostMapping
	public ResponseEntity<BookResponse> create(@RequestBody BookRequest request) {
		BookResponse created = BookResponse.from(
				service.add(request.title(), request.author(), request.year()));
		return ResponseEntity.created(URI.create("/books/" + created.id())).body(created);
	}

	// PUT /books/2 -> 200 with the replaced book, or 404
	@PutMapping("/{id}")
	public ResponseEntity<BookResponse> update(@PathVariable long id, @RequestBody BookRequest request) {
		return service.update(id, request.title(), request.author(), request.year())
				.map(BookResponse::from)
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}

	// DELETE /books/2 -> 204 No Content, or 404
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		if (service.delete(id)) {
			return ResponseEntity.noContent().build();
		}
		return ResponseEntity.notFound().build();
	}

}
