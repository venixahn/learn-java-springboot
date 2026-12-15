package com.example.bookshelf.service;

import java.util.ArrayList;
import java.util.List;

// A hand-written fake, as in lesson 34: it only remembers what it was asked to send.
// It lives in src/test/java, so it never ends up in the application jar.
class RecordingNotifier implements Notifier {

	final List<String> messages = new ArrayList<>();

	@Override
	public void send(String message) {
		messages.add(message);
	}

}
