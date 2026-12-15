package com.example.bookshelf.service;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

// Two beans implement Notifier. @Primary makes this one the default choice
// wherever a single Notifier is injected without further hints.
@Component
@Primary
public class ConsoleNotifier implements Notifier {

	@Override
	public void send(String message) {
		System.out.println("[notify] " + message);
	}

}
