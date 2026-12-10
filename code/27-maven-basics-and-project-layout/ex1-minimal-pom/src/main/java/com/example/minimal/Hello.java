package com.example.minimal;

/** The smallest Maven project: one class, and a pom that only names the project. */
public class Hello {

    public static void main(String[] args) {
        System.out.println("Hello from a Maven build");
        // Where did the JVM find this class? Maven compiled it into target/classes.
        System.out.println("classpath:   " + System.getProperty("java.class.path"));
        System.out.println("loaded from: "
                + Hello.class.getProtectionDomain().getCodeSource().getLocation());
        System.out.println("Java:        " + Runtime.version().feature());
    }
}
