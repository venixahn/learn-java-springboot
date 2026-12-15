package com.example.oneway;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class Runner implements CommandLineRunner {

	private final BookService service;

	public Runner(BookService service) {
		this.service = service;
	}

	@Override
	public void run(String... args) {
		service.add("  Clean    Code ");
		service.add("Effective Java");
		System.out.println("titles: " + service.list());
	}

}
