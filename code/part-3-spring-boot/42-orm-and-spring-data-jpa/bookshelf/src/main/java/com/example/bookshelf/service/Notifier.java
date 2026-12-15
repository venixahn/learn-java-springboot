package com.example.bookshelf.service;

// Same idea as lesson 34: something that tells someone that something happened.
public interface Notifier {
	void send(String message);
}
