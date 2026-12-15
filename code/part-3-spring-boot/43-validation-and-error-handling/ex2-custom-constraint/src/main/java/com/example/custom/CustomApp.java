package com.example.custom;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CustomApp {

	public static void main(String[] args) {
		SpringApplication.run(CustomApp.class, args);
	}

	// "Now" as a bean, fixed to a date in 2026, so the output doesn't depend on when it runs.
	// A real application would use Clock.systemDefaultZone().
	@Bean
	Clock clock() {
		return Clock.fixed(Instant.parse("2026-12-14T12:00:00Z"), ZoneOffset.UTC);
	}

}
