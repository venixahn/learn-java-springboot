package com.example.relations;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Lesson 41's author/book tables as two entities linked by @ManyToOne and @OneToMany.
@SpringBootApplication
public class RelationsApp {

	public static void main(String[] args) {
		SpringApplication.run(RelationsApp.class, args);
	}

}
