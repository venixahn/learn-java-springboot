package com.example.lifecycle;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

@Component
public class Catalog {

	private final ConnectionPool pool;

	public Catalog(ConnectionPool pool) {
		this.pool = pool;
		System.out.println("  Catalog: constructor (pool open? " + pool.isOpen() + ")");
	}

	@PostConstruct
	void loadBooks() {
		System.out.println("  Catalog: @PostConstruct, loading books through the pool");
	}

	@PreDestroy
	void saveBooks() {
		System.out.println("  Catalog: @PreDestroy, saving books (pool open? " + pool.isOpen() + ")");
	}

}
