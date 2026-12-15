package com.example.bookshelf.service;

import org.springframework.stereotype.Component;

// The second Notifier. Its bean name is "emailNotifier" (class name, first letter lower-case);
// a constructor parameter marked @Qualifier("emailNotifier") asks for exactly this one.
@Component
public class EmailNotifier implements Notifier {

	@Override
	public void send(String message) {
		System.out.println("[email to librarian@example.com] " + message);
	}

}
