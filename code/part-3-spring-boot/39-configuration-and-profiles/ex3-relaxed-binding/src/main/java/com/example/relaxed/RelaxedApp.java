package com.example.relaxed;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RelaxedApp {

	public static void main(String[] args) {
		SpringApplication.run(RelaxedApp.class, args);
	}

}
