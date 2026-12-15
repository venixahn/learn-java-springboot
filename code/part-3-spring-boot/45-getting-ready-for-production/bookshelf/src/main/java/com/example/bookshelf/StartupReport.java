package com.example.bookshelf;

import java.util.Arrays;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.example.bookshelf.service.BookService;
import com.example.bookshelf.service.Notifier;

// A CommandLineRunner bean: Spring Boot calls run(...) once the context is fully started.
// Lesson 40: it lists our beans by package, so the layers are visible.
// Lesson 45: it writes through the logger, not System.out, so prod's JSON log stays valid JSON;
// the bean list is DEBUG, so it only shows with the dev profile.
@Component
@Order(2)
public class StartupReport implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(StartupReport.class);
	private static final String BASE = "com.example.bookshelf";

	private final ApplicationContext context;
	private final BookService service;
	private final Notifier notifier;
	private final BookshelfProperties properties;

	// @Qualifier picks the EmailNotifier bean by name instead of the @Primary one.
	public StartupReport(ApplicationContext context, BookService service,
			@Qualifier("emailNotifier") Notifier notifier, BookshelfProperties properties) {
		this.context = context;
		this.service = service;
		this.notifier = notifier;
		this.properties = properties;
	}

	@Override
	public void run(String... args) {
		log.info("active profiles: {}", Arrays.toString(context.getEnvironment().getActiveProfiles()));
		log.info("settings: {}", properties);

		// Each of our beans as "package: beanName", sorted by package
		List<String> ours = Arrays.stream(context.getBeanDefinitionNames())
				.filter(name -> {
					Class<?> type = context.getType(name);
					return type != null && type.getPackageName().startsWith(BASE);
				})
				.map(name -> {
					String pkg = context.getType(name).getPackageName().substring(BASE.length());
					return (pkg.isEmpty() ? "(root)" : pkg.substring(1)) + ": " + name;
				})
				.sorted()
				.toList();
		ours.forEach(line -> log.debug("bean {}", line));

		notifier.send("bookshelf started with " + service.count() + " books");
	}

}
