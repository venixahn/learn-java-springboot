package com.example.config;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Each @Bean method is a recipe. The bean name is the method name unless given.
@Configuration
public class ProxiedConfig {

	// A fixed clock, so the output below is the same on every run.
	@Bean
	public Clock clock() {
		return Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneOffset.UTC);
	}

	@Bean("isoDate")
	public DateTimeFormatter dateFormatter() {
		return DateTimeFormatter.ISO_LOCAL_DATE;
	}

	// Parameters of a @Bean method are resolved like constructor parameters.
	@Bean
	public LibraryCard libraryCard(Clock clock, DateTimeFormatter isoDate) {
		return new LibraryCard("reader", LocalDate.now(clock).format(isoDate));
	}

}
