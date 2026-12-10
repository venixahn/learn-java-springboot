package com.example.testing;

public class PriceCalculator {

    /** Price after a discount, in whole cents. */
    public static long discounted(long cents, int percent) {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("percent must be 0..100, was " + percent);
        }
        return cents * (100 - percent) / 100;
    }
}
