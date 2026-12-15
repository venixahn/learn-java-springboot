package com.example.bookshelf;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// A controller is a bean too, so it can receive the catalog through its constructor.
// Lesson 38 explains the web annotations and adds the /books API.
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
