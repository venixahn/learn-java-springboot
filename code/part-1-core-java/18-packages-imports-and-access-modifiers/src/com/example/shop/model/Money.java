package com.example.shop.model;

// A public utility class with one public static method (Main imports it
// with "import static").
public final class Money {
    private Money() { }

    public static String format(long cents) {
        long rest = cents % 100;
        return cents / 100 + "." + (rest < 10 ? "0" : "") + rest + " EUR";
    }
}
