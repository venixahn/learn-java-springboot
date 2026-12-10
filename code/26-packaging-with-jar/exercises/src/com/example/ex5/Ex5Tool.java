package com.example.ex5;

import java.util.Arrays;

// Exercise 5: a second class with a main method in the same jar.
// It can only be started with java -cp ex5.jar com.example.ex5.Ex5Tool.
public class Ex5Tool {
    public static void main(String[] args) {
        System.out.println("Ex5Tool (another class in the jar), args " + Arrays.toString(args));
    }
}
