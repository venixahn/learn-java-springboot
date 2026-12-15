package com.example.beans;

import java.util.Arrays;

import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;

// Looks inside the ApplicationContext that SpringApplication.run returns.
@SpringBootApplication
public class BeansApp {

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(BeansApp.class, args);

		System.out.println("1) our beans and their names");
		Arrays.stream(context.getBeanDefinitionNames())
				.filter(name -> {
					Class<?> type = context.getType(name);
					return type != null && type.getPackageName().equals("com.example.beans");
				})
				.sorted()
				.forEach(name -> System.out.printf("  %-22s %s%n", name, context.getType(name).getSimpleName()));

		System.out.println("2) three ways to ask for a bean");
		ShelfRepository byType = context.getBean(ShelfRepository.class);
		Object byName = context.getBean("shelfRepository");
		ShelfRepository byBoth = context.getBean("shelfRepository", ShelfRepository.class);
		System.out.println("  all the same object? " + (byType == byName && byName == byBoth));
		System.out.println("  " + context.getBean(ShelfService.class).describe());

		System.out.println("3) a class without an annotation is not a bean");
		System.out.println("  containsBean(\"notABean\")? " + context.containsBean("notABean"));
		try {
			context.getBean(NotABean.class);
		} catch (NoSuchBeanDefinitionException e) {
			System.out.println("  throws " + e.getClass().getSimpleName() + ": " + e.getMessage());
		}

		System.out.println("4) the stereotypes are all @Component underneath (meta-annotation, lesson 19)");
		for (Class<?> stereotype : new Class<?>[] { Service.class, Repository.class, Controller.class }) {
			System.out.println("  @" + stereotype.getSimpleName() + " annotated with @Component? "
					+ stereotype.isAnnotationPresent(Component.class));
		}

		System.out.println("5) and the container itself");
		System.out.println("  type: " + context.getClass().getSimpleName());
		System.out.println("  bean definitions in total: " + context.getBeanDefinitionCount());
		context.close();
	}

}
