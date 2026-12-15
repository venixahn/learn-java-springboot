package com.example.beans;

import org.springframework.stereotype.Service;

// @Service: a component that holds business logic. It needs the repository,
// and Spring passes it in through the constructor.
@Service
public class ShelfService {

	private final ShelfRepository repository;

	public ShelfService(ShelfRepository repository) {
		this.repository = repository;
	}

	public String describe() {
		return "ShelfService sees " + repository.titles().size() + " titles";
	}

}
