package com.example.json;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

// The Java types Jackson turns into JSON and back. Records are read through their
// canonical constructor, and written through their accessor methods.

enum Genre { NOVEL, SCIENCE, HISTORY }

record Author(String name, Integer born) { }

record Book(
		String title,
		List<Author> authors,              // a list of objects -> a JSON array
		Genre genre,                       // an enum -> its name as a string
		@JsonProperty("published") LocalDate publishedOn,  // renamed in JSON; java.time -> ISO text
		boolean available,
		@JsonIgnore String shelfCode,      // never written or read
		Map<String, Integer> ratings) {    // a Map -> a JSON object
}

// The request body for POST /loans
record Loan(String title, String borrower, int days) { }
