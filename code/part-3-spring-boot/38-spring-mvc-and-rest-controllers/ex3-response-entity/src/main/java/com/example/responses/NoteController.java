package com.example.responses;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

// Several ways to control the status line and headers of a response.
@RestController
@RequestMapping("/notes")
public class NoteController {

	record Note(long id, String text) { }

	record NewNote(String text) { }

	private final Map<Long, Note> notes = new ConcurrentHashMap<>();
	private final AtomicLong nextId = new AtomicLong(1);

	// 1) A plain return value: always 200 OK.
	@GetMapping
	public List<Note> all() {
		return notes.values().stream().sorted((a, b) -> Long.compare(a.id(), b.id())).toList();
	}

	// 2) ResponseEntity.of(Optional): 200 with the body, or 404 with none.
	@GetMapping("/{id}")
	public ResponseEntity<Note> one(@PathVariable long id) {
		return ResponseEntity.of(Optional.ofNullable(notes.get(id)));
	}

	// 3) 201 Created with an absolute Location built from the current request URL.
	@PostMapping
	public ResponseEntity<Note> create(@RequestBody NewNote input) {
		Note note = new Note(nextId.getAndIncrement(), input.text());
		notes.put(note.id(), note);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(note.id())
				.toUri();
		return ResponseEntity.created(location).body(note);
	}

	// 4) @ResponseStatus: a fixed status for a method that returns a plain value.
	@PostMapping("/quick")
	@ResponseStatus(HttpStatus.CREATED)
	public Note quick(@RequestBody NewNote input) {
		Note note = new Note(nextId.getAndIncrement(), input.text());
		notes.put(note.id(), note);
		return note;
	}

	// 5) Any status, plus custom headers.
	@GetMapping("/count")
	public ResponseEntity<String> count() {
		return ResponseEntity.status(HttpStatus.OK)
				.header("X-Total-Count", String.valueOf(notes.size()))
				.header("Cache-Control", "no-store")
				.body(notes.size() + " notes");
	}

	// 6) 204 No Content when there was something to delete, 404 otherwise.
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		return notes.remove(id) != null
				? ResponseEntity.noContent().build()
				: ResponseEntity.notFound().build();
	}

	// 7) A status that says "later": 202 Accepted.
	@PostMapping("/export")
	public ResponseEntity<Map<String, String>> export() {
		return ResponseEntity.accepted().body(Map.of("status", "export queued"));
	}

}
