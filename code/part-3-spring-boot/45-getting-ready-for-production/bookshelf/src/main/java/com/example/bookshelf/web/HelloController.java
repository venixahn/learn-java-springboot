package com.example.bookshelf.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.bookshelf.BookshelfProperties;
import com.example.bookshelf.service.BookService;

// The greeting text comes from configuration (bookshelf.welcome-message, lesson 39);
// the count comes from the service, like every other piece of book data.
@RestController
public class HelloController {

	private final BookService service;
	private final BookshelfProperties properties;

	public HelloController(BookService service, BookshelfProperties properties) {
		this.service = service;
		this.properties = properties;
	}

	@GetMapping("/hello")
	public String hello() {
		return properties.welcomeMessage() + " " + service.count() + " books on the shelf.";
	}

}
