package com.example.di;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HollywoodDemo {
    public static void main(String[] args) {
        System.out.println("== a library: your code is in charge and calls it");
        List<String> titles = new ArrayList<>(List.of("Head First Design Patterns", "Effective Java", "Clean Code"));
        titles.sort(Comparator.comparing(String::length));   // you call sort, when you choose
        System.out.println("sorted by length: " + titles);

        System.out.println();
        System.out.println("== a framework: it is in charge and calls your code");
        // main only hands over control; the framework decides when each method runs.
        TinyFramework.run(new BookshelfPlugin(), List.of("count", "first", "delete"));
    }
}
