package com.example.temperature;

/** Pure conversion formulas, kept apart from input and output. */
public final class Converter {

    private Converter() { }

    public static double celsiusToFahrenheit(double c) {
        return c * 9 / 5 + 32;
    }

    public static double fahrenheitToCelsius(double f) {
        return (f - 32) * 5 / 9;
    }
}
