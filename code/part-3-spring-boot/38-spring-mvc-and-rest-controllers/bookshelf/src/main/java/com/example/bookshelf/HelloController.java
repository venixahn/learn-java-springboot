package com.example.bookshelf;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// A controller is a bean too, so it can receive the catalog through its constructor.
// Lesson 38 adds the /books API next to it, in BookController.
@RestController
public class HelloController {

	private final BookCatalog catalog;

	public HelloController(BookCatalog catalog) {
		this.catalog = catalog;
	}

	@GetMapping("/hello")
	public String hello() {
		return "Hello from bookshelf! " + catalog.count() + " books on the shelf.";
	}

}
