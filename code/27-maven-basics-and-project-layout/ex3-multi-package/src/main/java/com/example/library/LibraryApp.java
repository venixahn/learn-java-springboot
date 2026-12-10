package com.example.library;

import com.example.library.model.Book;
import com.example.library.service.Catalog;

/** Three packages under src/main/java; Maven compiles them all in one go. */
public class LibraryApp {

    public static void main(String[] args) {
        Catalog catalog = new Catalog();
        catalog.add(new Book("Effective Java", "Joshua Bloch", 2001));
        catalog.add(new Book("Java Concurrency in Practice", "Brian Goetz", 2006));
        catalog.add(new Book("The Pragmatic Programmer", "Andrew Hunt", 1999));
        catalog.add(new Book("Modern Java in Action", "Raoul-Gabriel Urma", 2018));

        System.out.println(catalog.size() + " books in the catalog");
        System.out.println("published before 2005:");
        for (Book b : catalog.publishedBefore(2005)) {
            System.out.println("  " + b.year() + "  " + b.title() + " (" + b.author() + ")");
        }
    }
}
