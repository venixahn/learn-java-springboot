package com.example.json;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class JsonController {

	// Java objects out: Jackson writes the return value as JSON.
	@GetMapping("/book")
	public Book book() {
		Map<String, Integer> ratings = new LinkedHashMap<>();
		ratings.put("plot", 5);
		ratings.put("style", 4);
		return new Book("Good Omens",
				List.of(new Author("Terry Pratchett", 1948), new Author("Neil Gaiman", null)),
				Genre.NOVEL, LocalDate.of(1990, 5, 1), true, "B-17", ratings);
	}

	// Other return types: a list, a map, a plain String
	@GetMapping("/genres")
	public List<Genre> genres() {
		return List.of(Genre.values());
	}

	@GetMapping("/counts")
	public Map<String, Object> counts() {
		return Map.of("books", 3);
	}

	@GetMapping("/text")
	public String text() {
		return "a String is written as it is, not as JSON";
	}

	// JSON in: Jackson reads the request body into a Loan record.
	@PostMapping("/loans")
	public String borrow(@RequestBody Loan loan) {
		return "read " + loan;
	}

}
