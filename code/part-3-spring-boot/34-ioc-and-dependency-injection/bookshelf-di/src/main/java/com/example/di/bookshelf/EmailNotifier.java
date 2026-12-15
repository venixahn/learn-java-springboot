package com.example.di.bookshelf;

/** Not a @Component, so the container ignores it even when it is passed in. */
public class EmailNotifier implements Notifier {
    @Override
    public void send(String message) {
        System.out.println("[email to librarian@example.com] " + message);
    }
}
