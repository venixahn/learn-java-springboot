package com.example.lifecycle;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class LifecycleApp {

	public static void main(String[] args) {
		System.out.println("== SpringApplication.run starts");
		ConfigurableApplicationContext context = SpringApplication.run(LifecycleApp.class, args);
		System.out.println("== run returned; asking for a prototype");
		context.getBean(Receipt.class);
		System.out.println("== closing the context");
		context.close();
		System.out.println("== closed");
	}

}
