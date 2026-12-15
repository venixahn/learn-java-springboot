package com.example.oneway;

import java.util.ArrayList;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

// The wrong way, active only with the "upward" profile: a repository that reaches UP
// to the service (here, to ask it for a rule). The service already depends on the
// repository, so the two need each other and constructor injection cannot build either.
@Repository
@Profile("upward")
public class UpwardBookRepository implements BookRepository {

	private final List<String> titles = new ArrayList<>();
	private final BookService service;

	public UpwardBookRepository(BookService service) {
		this.service = service;
	}

	@Override
	public void save(String title) {
		titles.add(service.normalize(title));
	}

	@Override
	public List<String> findAll() {
		return List.copyOf(titles);
	}

}
