package com.example.plain;

import org.springframework.stereotype.Component;

// A class the container creates for us (lesson 37 covers @Component properly).
@Component
public class Greeter {

    public String greet(String name) {
        return "Hello, " + name + ", from a plain Spring container";
    }
}
