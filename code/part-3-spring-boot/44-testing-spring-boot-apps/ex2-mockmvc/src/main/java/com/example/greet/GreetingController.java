package com.example.greet;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GreetingController {

	public record Greeting(String name, String text) {
	}

	private final GreetingService service;

	public GreetingController(GreetingService service) {
		this.service = service;
	}

	// GET /greet?name=Ann -> {"name":"Ann","text":"..."}; without name -> 400
	@GetMapping("/greet")
	public Greeting greet(@RequestParam String name) {
		return new Greeting(name, service.greet(name));
	}

}
