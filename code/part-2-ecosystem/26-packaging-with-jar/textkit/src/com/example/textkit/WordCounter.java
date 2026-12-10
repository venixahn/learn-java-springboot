package com.example.textkit;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// The "library": a tiny word-counting toolkit, built into its own jar (textkit.jar)
// and used by the wordstats app. It knows nothing about the app.
public final class WordCounter {

    private WordCounter() { }

    /** Splits text into lower-case words; anything that isn't a letter or an apostrophe separates words. */
    public static List<String> words(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}']+"))
                .filter(w -> !w.isEmpty())
                .toList();
    }

    /** Counts each word, most frequent first; ties are sorted alphabetically. */
    public static Map<String, Long> count(List<String> words) {
        Map<String, Long> counts = words.stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new));
    }

    /** The library's version, read from Implementation-Version in textkit.jar's manifest (null outside a jar). */
    public static String version() {
        return WordCounter.class.getPackage().getImplementationVersion();
    }
}
