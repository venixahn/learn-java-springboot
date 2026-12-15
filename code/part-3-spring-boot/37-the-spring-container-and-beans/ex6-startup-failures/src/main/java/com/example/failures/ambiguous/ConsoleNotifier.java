package com.example.failures.ambiguous;

import org.springframework.stereotype.Component;

@Component
public class ConsoleNotifier implements Notifier {
	public void send(String message) {
		System.out.println(message);
	}
}
