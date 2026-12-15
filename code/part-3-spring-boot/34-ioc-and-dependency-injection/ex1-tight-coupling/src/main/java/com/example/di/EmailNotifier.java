package com.example.di;

public class EmailNotifier {

    public void send(String message) {
        // Stands in for a real mail server: imagine this line costs money and spams a person.
        System.out.println("  EMAIL to librarian@example.com: " + message);
    }
}
