package com.example.oneway;

import java.util.ArrayList;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

// The right way: the repository depends on nothing above it.
@Repository
@Profile("!upward")
public class InMemoryBookRepository implements BookRepository {

	private final List<String> titles = new ArrayList<>();

	@Override
	public void save(String title) {
		titles.add(title);
	}

	@Override
	public List<String> findAll() {
		return List.copyOf(titles);
	}

}
