package com.example.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.webmvc.autoconfigure.error.ErrorMvcAutoConfiguration;

// Switch off one auto-configuration: Spring MVC's JSON error responses.
@SpringBootApplication(exclude = ErrorMvcAutoConfiguration.class)
public class ExcludeApp {

	public static void main(String[] args) {
		SpringApplication.run(ExcludeApp.class, args);
	}

}
