package com.example.slices;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class WelcomeRunner implements CommandLineRunner {

	@Override
	public void run(String... args) {
		System.out.println("    (WelcomeRunner ran)");
	}

}
