package com.example.trace;

// The two DTOs of the web layer, as nested records to keep the exercise short.
public final class BookDtos {

	private BookDtos() {
	}

	public record Request(String title, int year) {
	}

	public record Response(Long id, String title, int year, int ageInYears) {
	}

}
