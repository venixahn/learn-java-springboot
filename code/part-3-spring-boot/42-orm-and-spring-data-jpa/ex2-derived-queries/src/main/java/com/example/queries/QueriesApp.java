package com.example.queries;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Calls one derived query method after another and shows the SQL behind each one.
@SpringBootApplication
public class QueriesApp {

	public static void main(String[] args) {
		SpringApplication.run(QueriesApp.class, args);
	}

}
