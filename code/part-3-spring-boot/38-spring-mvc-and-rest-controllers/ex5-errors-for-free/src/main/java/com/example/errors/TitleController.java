package com.example.errors;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// A tiny API with no error handling code of its own (lesson 43 adds that).
// Every error response below comes from Spring MVC and Spring Boot's defaults.
@RestController
@RequestMapping("/titles")
public class TitleController {

	record Title(String text) { }

	private final List<String> titles = List.of("Dune", "Emma", "Ulysses");

	@GetMapping("/{index}")
	public Title get(@PathVariable int index) {
		if (index < 0 || index >= titles.size()) {
			// An exception that carries an HTTP status
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "no title at index " + index);
		}
		return new Title(titles.get(index));
	}

	@PostMapping
	public Title add(@RequestBody Title title) {
		return title;
	}

	@GetMapping("/broken")
	public Title broken() {
		// A bug: an exception nobody catches
		throw new IllegalStateException("database password is hunter2");
	}

}
