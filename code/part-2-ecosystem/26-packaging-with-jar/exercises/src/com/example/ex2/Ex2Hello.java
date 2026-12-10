package com.example.ex2;

import java.util.Arrays;

// Exercise 2: an executable jar. The notes build this class into a jar twice:
// once without a Main-Class entry (java -jar refuses it) and once with
// --main-class (java -jar runs it). Arguments after the jar name reach main.
public class Ex2Hello {
    public static void main(String[] args) {
        System.out.println("hello from " + Ex2Hello.class.getName());
        System.out.println("args: " + Arrays.toString(args));
        System.out.println("java.class.path: " + System.getProperty("java.class.path"));
    }
}
