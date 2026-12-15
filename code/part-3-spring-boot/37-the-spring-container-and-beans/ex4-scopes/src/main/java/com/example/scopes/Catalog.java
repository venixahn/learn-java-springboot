package com.example.scopes;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

// Default scope: singleton. One instance per application context.
@Component
public class Catalog {

	static final AtomicInteger created = new AtomicInteger();
	final int number = created.incrementAndGet();

	@Override
	public String toString() {
		return "Catalog#" + number;
	}

}
