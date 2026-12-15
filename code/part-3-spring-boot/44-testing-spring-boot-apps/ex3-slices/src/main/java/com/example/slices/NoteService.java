package com.example.slices;

import org.springframework.stereotype.Service;

@Service
public class NoteService {

	private final NoteRepository repository;

	public NoteService(NoteRepository repository) {
		this.repository = repository;
	}

	public long count() {
		return repository.count();
	}

}
