package com.example.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// No Jetty code anywhere: the pom swapped the server, auto-configuration did the rest.
@SpringBootApplication
public class JettyApp {

	public static void main(String[] args) {
		SpringApplication.run(JettyApp.class, args);
	}

}
