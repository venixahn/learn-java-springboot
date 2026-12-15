package com.example.params;

import java.time.LocalDate;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Each method shows one way to take input from the URL or the headers.
// Spring converts the text to the parameter's type; if it can't, the answer is a 400.
@RestController
public class ParamsController {

	// One path variable, a String: /hello/Ada
	@GetMapping("/hello/{name}")
	public String hello(@PathVariable String name) {
		return "hello, " + name;
	}

	// Two path variables, converted to int: /shelves/3/slots/12
	@GetMapping("/shelves/{shelf}/slots/{slot}")
	public String slot(@PathVariable int shelf, @PathVariable int slot) {
		return "shelf " + shelf + ", slot " + slot + " (sum " + (shelf + slot) + ")";
	}

	// A required query parameter and one with a default: /search?q=java&page=2
	@GetMapping("/search")
	public String search(@RequestParam String q, @RequestParam(defaultValue = "1") int page) {
		return "searching for '" + q + "', page " + page;
	}

	// An optional parameter: null when absent
	@GetMapping("/sort")
	public String sort(@RequestParam(required = false) String by) {
		return by == null ? "no sorting" : "sorted by " + by;
	}

	// A repeated parameter becomes a List: /tags?tag=java&tag=web
	@GetMapping("/tags")
	public String tags(@RequestParam List<String> tag) {
		return tag.size() + " tags: " + tag;
	}

	// Conversion to other types: enums and ISO dates
	@GetMapping("/due")
	public String due(@RequestParam LocalDate from, @RequestParam Shelf shelf) {
		return shelf + " books borrowed on " + from + " are due on " + from.plusWeeks(shelf.weeks);
	}

	// A request header instead of a query parameter
	@GetMapping("/agent")
	public String agent(@RequestHeader("User-Agent") String userAgent) {
		return "your client: " + userAgent;
	}

	enum Shelf {
		NOVELS(3), REFERENCE(1);

		final int weeks;

		Shelf(int weeks) {
			this.weeks = weeks;
		}
	}

}
