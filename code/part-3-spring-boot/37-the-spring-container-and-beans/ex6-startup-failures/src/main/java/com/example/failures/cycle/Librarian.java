package com.example.failures.cycle;

import org.springframework.stereotype.Component;

// Library needs a Librarian and the Librarian needs the Library: neither can be built first.
@Component
public class Librarian {
	public Librarian(Library library) {
	}
}
