package com.example.failures.ambiguous;

import org.springframework.stereotype.Component;

// Two Notifier beans and neither is @Primary: Spring refuses to guess.
@Component
public class EmailNotifier implements Notifier {
	public void send(String message) {
		System.out.println("[email] " + message);
	}
}
