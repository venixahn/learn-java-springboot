package com.example.trace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Three layers, each printing what it receives and what it returns,
// so one HTTP request can be followed down and back up.
@SpringBootApplication
public class TraceApp {

	public static void main(String[] args) {
		SpringApplication.run(TraceApp.class, args);
	}

}
