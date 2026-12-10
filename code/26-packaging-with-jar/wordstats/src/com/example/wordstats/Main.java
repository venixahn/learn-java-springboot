package com.example.wordstats;

import com.example.textkit.WordCounter;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

// The app: counts the words of a text file (or of a bundled sample text) and prints
// the five most common ones, skipping a bundled list of stop words.
// Packaged as an executable jar (wordstats.jar) that finds textkit.jar through the
// Class-Path entry of its manifest. The notes show the build commands.
public class Main {

    private static final String SAMPLE = "/com/example/wordstats/sample.txt";
    private static final String STOP_WORDS = "/com/example/wordstats/stopwords.txt";

    public static void main(String[] args) throws IOException {
        // Both versions come from manifests; outside a jar they are null.
        System.out.println("wordstats " + Main.class.getPackage().getImplementationVersion()
                + " (textkit " + WordCounter.version() + ")");

        String source = args.length > 0 ? args[0] : "bundled sample";
        String text = args.length > 0 ? Files.readString(Path.of(args[0])) : resource(SAMPLE);
        Set<String> stopWords = Set.copyOf(resource(STOP_WORDS).lines().toList());

        List<String> words = WordCounter.words(text);
        List<String> kept = words.stream().filter(w -> !stopWords.contains(w)).toList();
        Map<String, Long> counts = WordCounter.count(kept);

        System.out.println("source:   " + source);
        System.out.println("words:    " + words.size() + " (" + kept.size() + " after stop words)");
        System.out.println("distinct: " + counts.size());
        System.out.println("top 5:");
        counts.entrySet().stream().limit(5)
                .forEach(e -> System.out.println("  " + e.getKey() + " " + e.getValue()));
    }

    // Reads a resource through the class loader, so it works from out/ and from inside a jar.
    private static String resource(String name) {
        try (InputStream in = Main.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("resource not found: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
