package com.example.shop.model;

// A public class: any package may use it. Its fields are private, so only
// this class can touch them; everyone else goes through the public methods.
public class Product {
    private final String name;
    private final long priceCents;

    public Product(String name, long priceCents) {
        this.name = name;
        this.priceCents = PriceRules.requireValidPrice(priceCents);
    }

    public String name() {
        return name;
    }

    public long priceCents() {
        return priceCents;
    }

    @Override
    public String toString() {
        return name + " @ " + Money.format(priceCents);
    }
}
