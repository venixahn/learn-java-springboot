package com.example.bookshelf.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

// The second Notifier. Its bean name is "emailNotifier" (class name, first letter lower-case);
// a constructor parameter marked @Qualifier("emailNotifier") asks for exactly this one.
@Component
public class EmailNotifier implements Notifier {

	// Lesson 45: through the logger instead of System.out, so it follows the log format (JSON in prod)
	private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);

	@Override
	public void send(String message) {
		log.info("[email to librarian@example.com] {}", message);
	}

}
