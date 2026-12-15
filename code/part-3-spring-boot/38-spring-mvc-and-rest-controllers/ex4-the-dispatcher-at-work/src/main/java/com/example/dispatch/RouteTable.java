package com.example.dispatch;

import java.util.Comparator;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

// Prints the route table that Spring MVC built from the mapping annotations,
// the counterpart of lesson 35's Router rows.
@Component
public class RouteTable implements CommandLineRunner {

	private final RequestMappingHandlerMapping mapping;
	private final DispatcherServlet dispatcher;

	public RouteTable(@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mapping,
			DispatcherServlet dispatcher) {
		this.mapping = mapping;
		this.dispatcher = dispatcher;
	}

	@Override
	public void run(String... args) {
		System.out.println("the front controller: " + dispatcher.getClass().getName());
		System.out.println("route table built from the annotations:");
		mapping.getHandlerMethods().entrySet().stream()
				.sorted(Comparator.comparing((Map.Entry<RequestMappingInfo, HandlerMethod> e) -> e.getKey().toString()))
				.forEach(e -> System.out.printf("  %-36s -> %s.%s()%n",
						e.getKey(),
						e.getValue().getBeanType().getSimpleName(),
						e.getValue().getMethod().getName()));
	}

}
