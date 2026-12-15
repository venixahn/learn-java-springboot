package com.example.beans;

import java.util.List;

import org.springframework.stereotype.Repository;

// @Repository: a component that stores data. Bean name: "shelfRepository".
@Repository
public class ShelfRepository {

	public List<String> titles() {
		return List.of("Effective Java", "Clean Code", "Head First Design Patterns");
	}

}
