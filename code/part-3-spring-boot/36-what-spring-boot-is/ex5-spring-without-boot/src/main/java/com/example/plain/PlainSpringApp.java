package com.example.plain;

import java.util.Arrays;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

// Spring Framework without Spring Boot: we pick the container class and
// tell it where to scan. No banner, no auto-configuration, no web server.
@Configuration
@ComponentScan
public class PlainSpringApp {

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(PlainSpringApp.class)) {
            Greeter greeter = context.getBean(Greeter.class);
            System.out.println(greeter.greet("reader"));

            String[] ours = Arrays.stream(context.getBeanDefinitionNames())
                    .filter(name -> !name.startsWith("org.springframework"))
                    .toArray(String[]::new);
            System.out.println("our beans:   " + Arrays.toString(ours));
            System.out.println("all beans:   " + context.getBeanDefinitionCount());
        }
    }
}
