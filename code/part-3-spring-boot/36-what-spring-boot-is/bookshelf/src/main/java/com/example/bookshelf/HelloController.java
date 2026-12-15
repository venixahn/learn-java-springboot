package com.example.bookshelf;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// The only endpoint for now. Lesson 38 explains these annotations and adds /books.
@RestController
public class HelloController {

	@GetMapping("/hello")
	public String hello() {
		return "Hello from bookshelf!";
	}

}
