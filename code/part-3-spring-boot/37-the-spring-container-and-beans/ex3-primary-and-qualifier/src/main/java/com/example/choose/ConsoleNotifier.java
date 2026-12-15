package com.example.choose;

import org.springframework.context.annotation.Primary;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// @Primary: the winner when exactly one Notifier is wanted and nothing else decides.
// @Order only affects the order inside an injected List.
@Component
@Primary
@Order(2)
public class ConsoleNotifier implements Notifier {
	public String send(String message) {
		return "[console] " + message;
	}
}
