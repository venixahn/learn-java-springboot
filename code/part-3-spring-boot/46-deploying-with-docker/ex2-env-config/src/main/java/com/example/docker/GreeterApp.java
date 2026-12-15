package com.example.docker;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

// Prints its settings and exits. The same image gets different settings from
// ENV in the Dockerfile, "docker run -e", "--env-file", and arguments after the image name.
@SpringBootApplication
@ConfigurationPropertiesScan
public class GreeterApp {

	@ConfigurationProperties("greeter")
	record GreeterProperties(String name, String greeting, int times) {
	}

	public static void main(String[] args) {
		SpringApplication.run(GreeterApp.class, args);
	}

	@Bean
	CommandLineRunner greet(GreeterProperties props, Environment env) {
		return args -> {
			System.out.println("profiles: " + String.join(",", env.getActiveProfiles()));
			for (int i = 0; i < props.times(); i++) {
				System.out.println(props.greeting() + ", " + props.name() + "!");
			}
		};
	}
}
