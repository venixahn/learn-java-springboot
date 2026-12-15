package com.example.mapping;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class MappingDemo implements CommandLineRunner {

	private final EditionRepository repository;
	private final JdbcTemplate jdbc;

	public MappingDemo(EditionRepository repository, JdbcTemplate jdbc) {
		this.repository = repository;
		this.jdbc = jdbc;
	}

	@Override
	public void run(String... args) {
		System.out.println("-- save two editions");
		Edition first = repository.save(new Edition("Effective Java", "9780134685991",
				LocalDate.of(2018, 1, 6), new BigDecimal("45.99"), 412, true, Genre.PROGRAMMING));
		Edition second = repository.save(new Edition("Untitled Draft", null, null, null, null, false,
				Genre.FICTION));

		System.out.println("-- read them back with findById");
		System.out.println(repository.findById(first.getId()).orElseThrow());
		System.out.println(repository.findById(second.getId()).orElseThrow());

		System.out.println("-- the raw rows, read with plain SQL");
		jdbc.queryForList("SELECT * FROM editions ORDER BY id").forEach(System.out::println);
	}

}
