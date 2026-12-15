package com.example.bookshelf;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

// A CommandLineRunner bean: Spring Boot calls run(...) once the context is fully started.
@Component
public class StartupReport implements CommandLineRunner {

	private final ApplicationContext context;
	private final BookCatalog catalog;
	private final Notifier notifier;
	private final BookshelfProperties properties;

	// @Qualifier picks the EmailNotifier bean by name instead of the @Primary one.
	public StartupReport(ApplicationContext context, BookCatalog catalog,
			@Qualifier("emailNotifier") Notifier notifier, BookshelfProperties properties) {
		this.context = context;
		this.catalog = catalog;
		this.notifier = notifier;
		this.properties = properties;
	}

	@Override
	public void run(String... args) {
		System.out.println("--- 3. CommandLineRunner: the context is ready");
		// Lesson 39: which profiles are active, and the settings they produced
		System.out.println("active profiles: " + Arrays.toString(context.getEnvironment().getActiveProfiles()));
		System.out.println("settings: " + properties);
		System.out.println("beans in the context: " + context.getBeanDefinitionCount());

		List<String> ours = Arrays.stream(context.getBeanDefinitionNames())
				.filter(name -> {
					Class<?> type = context.getType(name);
					return type != null && type.getPackageName().equals("com.example.bookshelf");
				})
				.sorted()
				.toList();
		System.out.println("our beans: " + ours);

		catalog.findAll().forEach(book -> System.out.println("  " + book));

		BookCatalog again = context.getBean(BookCatalog.class);
		System.out.println("getBean(BookCatalog.class) is the injected one? " + (again == catalog));

		notifier.send("bookshelf started with " + catalog.count() + " books");
	}

}
