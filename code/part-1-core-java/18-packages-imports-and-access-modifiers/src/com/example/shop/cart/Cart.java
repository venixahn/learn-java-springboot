package com.example.shop.cart;

import java.util.ArrayList;
import java.util.List;

import com.example.shop.model.Money;
import com.example.shop.model.Product;

// The public face of the cart package. CartLine stays hidden behind it.
public class Cart {
    private final List<CartLine> lines = new ArrayList<>();

    public void add(Product product, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        lines.add(new CartLine(product, quantity));
    }

    public long totalCents() {
        long total = 0;
        for (CartLine line : lines) {
            total += line.subtotalCents();
        }
        return total;
    }

    public void printReceipt() {
        for (CartLine line : lines) {
            System.out.printf("%-10s x%d  %s%n", line.product().name(),
                    line.quantity(), Money.format(line.subtotalCents()));
        }
        System.out.println("total:          " + Money.format(totalCents()));
    }
}
