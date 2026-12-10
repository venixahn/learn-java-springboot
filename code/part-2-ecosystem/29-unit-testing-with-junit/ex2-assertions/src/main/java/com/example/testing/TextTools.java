package com.example.testing;

import java.util.Arrays;
import java.util.List;

public class TextTools {

    /** Splits on whitespace; blank input gives an empty list. */
    public static List<String> words(String text) {
        if (text.isBlank()) {
            return List.of();
        }
        return Arrays.asList(text.trim().split("\\s+"));
    }

    public static double average(int... values) {
        if (values.length == 0) {
            throw new IllegalArgumentException("no values");
        }
        return (double) Arrays.stream(values).sum() / values.length;
    }

    /** "50%" -> 50; anything else is rejected. */
    public static int parsePercent(String text) {
        if (!text.endsWith("%")) {
            throw new IllegalArgumentException("not a percentage: " + text);
        }
        return Integer.parseInt(text.substring(0, text.length() - 1));
    }

    /** Returns null when there is no word to take. */
    public static String firstWord(String text) {
        List<String> all = words(text);
        return all.isEmpty() ? null : all.get(0);
    }
}
