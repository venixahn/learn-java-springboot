package com.example.shop.model;

// No "public": this class is package-private, a helper for the model package
// only. Classes in com.example.shop or com.example.shop.cart can't even name it.
final class PriceRules {
    static final long MAX_PRICE_CENTS = 1_000_000;

    private PriceRules() { }

    static long requireValidPrice(long cents) {
        if (cents <= 0 || cents > MAX_PRICE_CENTS) {
            throw new IllegalArgumentException("bad price: " + cents);
        }
        return cents;
    }
}
