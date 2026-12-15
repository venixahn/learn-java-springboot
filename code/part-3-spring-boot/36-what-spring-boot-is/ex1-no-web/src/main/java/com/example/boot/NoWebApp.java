package com.example.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

// Only spring-boot-starter (no web starter): no Tomcat on the classpath,
// so Boot builds a plain application context and main simply ends.
@SpringBootApplication
public class NoWebApp {

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(NoWebApp.class, args);
		System.out.println("context type: " + context.getClass().getSimpleName());
		System.out.println("still running? " + context.isRunning());
	}

}
