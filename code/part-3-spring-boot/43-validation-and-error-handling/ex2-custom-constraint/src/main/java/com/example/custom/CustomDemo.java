package com.example.custom;

import java.util.Comparator;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

@Component
public class CustomDemo implements CommandLineRunner {

	private final Validator validator;

	public CustomDemo(Validator validator) {
		this.validator = validator;
	}

	@Override
	public void run(String... args) {
		List<NewBook> books = List.of(
				new NewBook("Effective Java", "9780134685991", 2018),
				new NewBook("Effective Java", "9780134685992", 2018), // last digit wrong
				new NewBook("Unknown ISBN", null, 2026),
				new NewBook("X", "978013468599", 2027));
		for (NewBook book : books) {
			System.out.println(book);
			List<ConstraintViolation<NewBook>> violations = validator.validate(book).stream()
					.sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
					.toList();
			if (violations.isEmpty()) {
				System.out.println("   valid");
			}
			violations.forEach(v -> System.out.println("   " + v.getPropertyPath() + ": " + v.getMessage()));
		}
	}

}
