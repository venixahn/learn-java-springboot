package com.example.di;

import java.util.ArrayList;
import java.util.List;

/** "Your code": only reacts when the framework calls it. */
public class BookshelfPlugin implements Plugin {

    private final List<String> titles = new ArrayList<>();

    @Override
    public void onStart() {
        titles.addAll(List.of("Effective Java", "Clean Code", "Head First Design Patterns"));
        System.out.println("  your code: loaded " + titles.size() + " books");
    }

    @Override
    public String handle(String command) {
        System.out.println("  your code: handling " + command);
        return switch (command) {
            case "count" -> titles.size() + " books";
            case "first" -> titles.getFirst();
            default -> "unknown command";
        };
    }

    @Override
    public void onStop() {
        System.out.println("  your code: cleaning up");
    }
}
