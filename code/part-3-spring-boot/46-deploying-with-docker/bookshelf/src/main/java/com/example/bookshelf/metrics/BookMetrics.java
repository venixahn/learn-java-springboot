package com.example.bookshelf.metrics;

import org.springframework.stereotype.Component;

import com.example.bookshelf.repository.BookRepository;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;

// Lesson 45: our own metric next to the built-in ones.
// A gauge is a value that goes up and down; Micrometer calls repository.count()
// each time someone reads it (here: GET /actuator/metrics/bookshelf.books).
@Component
public class BookMetrics {

	public BookMetrics(MeterRegistry registry, BookRepository repository) {
		Gauge.builder("bookshelf.books", repository, BookRepository::count)
				.description("Number of books on the shelf")
				.register(registry);
	}

}
