package com.example.bookshelf;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// The greeting text now comes from configuration (bookshelf.welcome-message)
// instead of being written into the code.
@RestController
public class HelloController {

	private final BookCatalog catalog;
	private final BookshelfProperties properties;

	public HelloController(BookCatalog catalog, BookshelfProperties properties) {
		this.catalog = catalog;
		this.properties = properties;
	}

	@GetMapping("/hello")
	public String hello() {
		return properties.welcomeMessage() + " " + catalog.count() + " books on the shelf.";
	}

}
