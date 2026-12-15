package com.example.slices;

import java.util.List;

import org.mockito.Mockito;
import org.springframework.context.ApplicationContext;

// Prints which of this app's beans a test context contains (real, a Mockito mock, or missing),
// and how many beans the context has in all.
final class BeanReport {

	private static final List<Class<?>> OURS = List.of(
			NoteController.class, NoteService.class, NoteRepository.class, WelcomeRunner.class);

	static void print(String title, ApplicationContext context) {
		System.out.println(title);
		for (Class<?> type : OURS) {
			String state = "-";
			if (context.getBeanNamesForType(type).length > 0) {
				state = Mockito.mockingDetails(context.getBean(type)).isMock() ? "mock" : "loaded";
			}
			System.out.printf("    %-15s %s%n", type.getSimpleName(), state);
		}
		System.out.println("    beans in total: " + context.getBeanDefinitionCount());
	}

	private BeanReport() {
	}

}
