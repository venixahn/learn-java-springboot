package com.example.lifecycle;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

// Runners are beans that Boot calls once, after the context has started.
@Configuration
public class Runners {

	@Bean
	@Order(1)
	public CommandLineRunner first() {
		return args -> System.out.println("  CommandLineRunner: args = " + String.join(" ", args));
	}

	@Bean
	@Order(2)
	public ApplicationRunner second() {
		return args -> System.out.println("  ApplicationRunner: option names = " + args.getOptionNames());
	}

}
