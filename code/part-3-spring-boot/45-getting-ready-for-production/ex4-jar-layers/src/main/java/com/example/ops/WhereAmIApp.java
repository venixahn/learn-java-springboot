package com.example.ops;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Prints where the JVM loaded three classes from: our own class, a Spring class
// from a library jar, and the class that started everything.
// The same jar gives different answers when run as a fat jar and after "extract".
@SpringBootApplication
public class WhereAmIApp implements CommandLineRunner {

	public static void main(String[] args) {
		SpringApplication.run(WhereAmIApp.class, args);
	}

	@Override
	public void run(String... args) {
		System.out.println("our class:    " + where(WhereAmIApp.class));
		System.out.println("Spring class: " + where(SpringApplication.class));
		System.out.println("launched by:  " + System.getProperty("sun.java.command"));
	}

	private static String where(Class<?> type) {
		return type.getProtectionDomain().getCodeSource().getLocation().toString();
	}

}
