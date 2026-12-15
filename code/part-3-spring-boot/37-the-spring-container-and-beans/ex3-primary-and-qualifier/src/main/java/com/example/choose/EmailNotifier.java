package com.example.choose;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class EmailNotifier implements Notifier {
	public String send(String message) {
		return "[email] " + message;
	}
}
