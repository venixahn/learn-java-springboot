package com.example.mapping;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Shows the table Hibernate creates for an entity with many kinds of fields,
// then stores one object and reads it back.
@SpringBootApplication
public class MappingApp {

	public static void main(String[] args) {
		SpringApplication.run(MappingApp.class, args);
	}

}
