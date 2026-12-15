package com.example.ops;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// A tiny app whose only purpose is to be looked at through Actuator.
// The runs in the lesson change only command-line arguments, never the code.
@SpringBootApplication
@RestController
public class ExposureApp {

	public static void main(String[] args) {
		SpringApplication.run(ExposureApp.class, args);
	}

	@GetMapping("/hello")
	public String hello() {
		return "hello";
	}

}
