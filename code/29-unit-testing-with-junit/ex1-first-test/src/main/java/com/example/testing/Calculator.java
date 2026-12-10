package com.example.testing;

public class Calculator {

    public int add(int a, int b) {
        return a + b;
    }

    public int divide(int a, int b) {
        return a / b;   // throws ArithmeticException when b is 0
    }
}
