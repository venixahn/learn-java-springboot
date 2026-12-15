package com.example.lifecycle;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

// A prototype: Spring creates and initializes it, then hands it over and forgets it.
@Component
@Scope("prototype")
public class Receipt {

	@PostConstruct
	void init() {
		System.out.println("  Receipt: @PostConstruct");
	}

	@PreDestroy
	void destroy() {
		System.out.println("  Receipt: @PreDestroy");   // never printed: see the notes
	}

}
