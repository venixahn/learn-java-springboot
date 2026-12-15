package com.example.trace;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Web layer: knows HTTP. Path variables and DTOs come in; status codes and DTOs go out.
@RestController
@RequestMapping("/books")
public class BookController {

	private final BookService service;

	public BookController(BookService service) {
		this.service = service;
	}

	@GetMapping("/{id}")
	public ResponseEntity<BookDtos.Response> get(@PathVariable long id) {
		System.out.println("controller: GET /books/" + id);
		ResponseEntity<BookDtos.Response> result = service.find(id)
				.map(this::toResponse)
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
		System.out.println("controller: -> " + result.getStatusCode() + " " + result.getBody());
		return result;
	}

	@PostMapping
	public ResponseEntity<BookDtos.Response> create(@RequestBody BookDtos.Request request) {
		System.out.println("controller: POST /books " + request);
		BookDtos.Response created = toResponse(service.add(request.title(), request.year()));
		System.out.println("controller: -> 201 " + created);
		return ResponseEntity.created(URI.create("/books/" + created.id())).body(created);
	}

	private BookDtos.Response toResponse(Book book) {
		return new BookDtos.Response(book.id(), book.title(), book.year(), service.ageInYears(book));
	}

}
