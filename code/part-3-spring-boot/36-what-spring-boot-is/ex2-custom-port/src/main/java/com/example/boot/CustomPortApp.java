package com.example.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Same code as bookshelf; only application.properties differs.
@SpringBootApplication
public class CustomPortApp {

	public static void main(String[] args) {
		SpringApplication.run(CustomPortApp.class, args);
	}

}
