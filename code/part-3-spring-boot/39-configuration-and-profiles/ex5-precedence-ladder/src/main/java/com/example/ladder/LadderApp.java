package com.example.ladder;

import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LadderApp {

	public static void main(String[] args) {
		SpringApplication app = new SpringApplication(LadderApp.class);
		// The lowest rung: used only when no other source sets the property.
		app.setDefaultProperties(Map.of("ladder.source", "default properties (set in main)"));
		app.run(args);
	}

}
