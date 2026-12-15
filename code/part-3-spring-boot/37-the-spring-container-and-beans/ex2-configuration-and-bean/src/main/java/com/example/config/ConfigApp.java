package com.example.config;

import java.time.Clock;
import java.time.format.DateTimeFormatter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class ConfigApp {

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(ConfigApp.class, args);

		System.out.println("1) @Bean methods made beans out of JDK classes");
		System.out.println("  clock:     " + context.getBean("clock", Clock.class));
		System.out.println("  formatter: " + context.getBean("isoDate", DateTimeFormatter.class));

		System.out.println("2) a bean built from other beans (method parameters are injected)");
		System.out.println("  " + context.getBean(LibraryCard.class));

		System.out.println("3) @Configuration classes are proxied, so calling a @Bean method returns the bean");
		ProxiedConfig proxied = context.getBean(ProxiedConfig.class);
		System.out.println("  class: " + proxied.getClass().getSimpleName());
		System.out.println("  proxied.clock() twice, same object? " + (proxied.clock() == proxied.clock()));
		System.out.println("  and it is the bean in the context? " + (proxied.clock() == context.getBean("clock")));

		LiteConfig lite = context.getBean(LiteConfig.class);
		System.out.println("  class: " + lite.getClass().getSimpleName());
		System.out.println("  lite.counter() twice, same object? " + (lite.counter() == lite.counter()));
		context.close();
	}

}
