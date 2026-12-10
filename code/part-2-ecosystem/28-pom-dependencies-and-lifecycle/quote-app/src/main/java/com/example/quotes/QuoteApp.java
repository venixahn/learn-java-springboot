package com.example.quotes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class QuoteApp {

    record Quote(String author, String text, int year) {}

    public static void main(String[] args) throws IOException {
        List<Quote> quotes = load("/quotes.json");
        System.out.println("Loaded " + quotes.size() + " quotes from quotes.json");

        quotes.stream()
              .sorted(Comparator.comparingInt(Quote::year))
              .forEach(q -> System.out.println("  " + q.year() + "  " + q.author() + ": " + q.text()));

        // Java object -> JSON text
        Quote oldest = quotes.stream().min(Comparator.comparingInt(Quote::year)).orElseThrow();
        Gson pretty = new GsonBuilder().setPrettyPrinting().create();
        System.out.println("Oldest as JSON:");
        System.out.println(pretty.toJson(oldest));

        // Which jar (or folder) did the Gson class come from?
        var source = Gson.class.getProtectionDomain().getCodeSource().getLocation();
        System.out.println("Gson loaded from: " + source);
        System.out.println("Summary: " + new Gson().toJson(Map.of("count", quotes.size())));
    }

    static List<Quote> load(String resource) throws IOException {
        try (InputStream in = QuoteApp.class.getResourceAsStream(resource);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<List<Quote>>() {}.getType());
        }
    }
}
