package com.example.greetapp;

import com.example.greeting.Greeter;

public class GreetingApp {
    public static void main(String[] args) {
        System.out.println(Greeter.greet("Maven"));
        System.out.println("Greeter loaded from: "
                + Greeter.class.getProtectionDomain().getCodeSource().getLocation());
    }
}
