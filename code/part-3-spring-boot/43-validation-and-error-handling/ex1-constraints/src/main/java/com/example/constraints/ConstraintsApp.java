package com.example.constraints;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// No web server: the validation starter alone, used through a Validator bean.
@SpringBootApplication
public class ConstraintsApp {

	public static void main(String[] args) {
		SpringApplication.run(ConstraintsApp.class, args);
	}

}
