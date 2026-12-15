package com.example.leak;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LeakApp {

	public static void main(String[] args) {
		SpringApplication.run(LeakApp.class, args);
	}

}
