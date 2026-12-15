package com.example.di;

public class ConsoleNotifier implements Notifier {
    @Override
    public void send(String message) {
        System.out.println("[notify] " + message);
    }
}
