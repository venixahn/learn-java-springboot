package com.example.json;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

// The same conversion without HTTP: Boot creates a JsonMapper bean (Jackson 3),
// and Spring MVC's JSON message converter uses it.
@Component
public class MapperDemo implements CommandLineRunner {

	private final JsonMapper mapper;

	public MapperDemo(JsonMapper mapper) {
		this.mapper = mapper;
	}

	@Override
	public void run(String... args) {
		System.out.println("mapper: " + mapper.getClass().getName());
		String json = mapper.writeValueAsString(List.of(new Author("Ursula K. Le Guin", 1929)));
		System.out.println("write: " + json);
		Loan loan = mapper.readValue("{\"title\":\"Dune\",\"borrower\":\"Ada\",\"days\":14}", Loan.class);
		System.out.println("read:  " + loan);
	}

}
