package com.example.di;

public class EmailNotifier implements Notifier {
    @Override
    public void send(String message) {
        System.out.println("[email to librarian@example.com] " + message);
    }
}
