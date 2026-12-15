package com.example.di;

import java.util.ArrayList;
import java.util.List;

/** Sends nothing; remembers every message so a test can check it. */
class RecordingNotifier implements Notifier {

    final List<String> messages = new ArrayList<>();

    @Override
    public void send(String message) {
        messages.add(message);
    }
}
