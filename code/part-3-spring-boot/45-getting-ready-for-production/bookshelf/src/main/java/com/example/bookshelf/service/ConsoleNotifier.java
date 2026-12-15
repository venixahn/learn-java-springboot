package com.example.bookshelf.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

// Two beans implement Notifier. @Primary makes this one the default choice
// wherever a single Notifier is injected without further hints.
@Component
@Primary
public class ConsoleNotifier implements Notifier {

	// Lesson 45: through the logger instead of System.out, so it follows the log format (JSON in prod)
	private static final Logger log = LoggerFactory.getLogger(ConsoleNotifier.class);

	@Override
	public void send(String message) {
		log.info("[notify] {}", message);
	}

}
