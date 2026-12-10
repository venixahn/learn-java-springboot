package com.example.failure;

/**
 * Builds fine. The notes show what Maven prints when a scratch copy of this file
 * has the broken line below instead of the fixed one.
 */
public class Invoice {

    public static void main(String[] args) {
        double unitPrice = 19.99;
        int quantity = 3;

        // Broken version (in a scratch copy):
        //     int total = unitPrice * quantity;
        // mvn compile fails with:
        //     [ERROR] .../Invoice.java:[17,31] incompatible types: possible lossy conversion from double to int
        double total = unitPrice * quantity;

        System.out.printf("%d x %.2f = %.2f%n", quantity, unitPrice, total);
    }
}
