package com.example.di.bookshelf;

import com.example.di.container.Component;

@Component
public class ConsoleNotifier implements Notifier {
    @Override
    public void send(String message) {
        System.out.println("[notify] " + message);
    }
}
