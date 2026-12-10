package com.example.temperature;

import java.util.Locale;

/**
 * Converts temperatures given on the command line, such as "100C" or "-40F".
 * With no arguments it converts a few sample values.
 */
public class TemperatureApp {

    public static void main(String[] args) {
        String[] inputs = args.length > 0 ? args : new String[] {"100C", "37C", "-40F", "451F"};
        for (String input : inputs) {
            System.out.println(convert(input));
        }
    }

    static String convert(String input) {
        String text = input.trim().toUpperCase(Locale.ROOT);
        if (text.length() < 2) {
            return input + " -> expected a number followed by C or F";
        }
        char unit = text.charAt(text.length() - 1);
        double value;
        try {
            value = Double.parseDouble(text.substring(0, text.length() - 1));
        } catch (NumberFormatException e) {
            return input + " -> not a number";
        }
        // Locale.ROOT keeps the decimal point a '.', whatever the machine's locale is.
        return switch (unit) {
            case 'C' -> String.format(Locale.ROOT, "%7.1f C = %7.1f F",
                    value, Converter.celsiusToFahrenheit(value));
            case 'F' -> String.format(Locale.ROOT, "%7.1f F = %7.1f C",
                    value, Converter.fahrenheitToCelsius(value));
            default -> input + " -> unknown unit '" + unit + "' (use C or F)";
        };
    }
}
