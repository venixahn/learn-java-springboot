package com.example.dispatch;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Two small controllers whose annotations become rows in Spring's route table.
@RestController
@RequestMapping("/shelves")
public class ShelfController {

	@GetMapping
	public List<String> all() {
		return List.of("novels", "reference");
	}

	@GetMapping("/{name}")
	public String one(@PathVariable String name) {
		return "shelf " + name;
	}

	@PostMapping
	public String add() {
		return "added";
	}

	@DeleteMapping("/{name}")
	public String remove(@PathVariable String name) {
		return "removed " + name;
	}

}
