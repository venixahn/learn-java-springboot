package com.example.choose;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class ChooseApp {

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(ChooseApp.class, args);
		Alerts alerts = context.getBean(Alerts.class);

		System.out.println("plain Notifier parameter    -> " + alerts.usual.send("shelf is full"));
		System.out.println("@Qualifier(\"emailNotifier\") -> " + alerts.byName.send("shelf is full"));
		System.out.println("@Qualifier(\"urgent\")        -> " + alerts.urgent.send("shelf is on fire"));
		System.out.println("List<Notifier>, by @Order:");
		alerts.all.forEach(n -> System.out.println("  " + n.send("hello")));
		System.out.println("Map<String, Notifier> keys: " + alerts.byNames.keySet());
		System.out.println("getBean(Notifier.class)     -> " + context.getBean(Notifier.class).send("hi"));
		context.close();
	}

}
