package com.example.di;

/** What the tiny framework expects from "your code". It calls these; you never call them. */
public interface Plugin {
    void onStart();
    String handle(String command);
    void onStop();
}
