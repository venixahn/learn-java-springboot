package com.example.incremental;

/** Only here so that compileJava has something to compile. */
public class Counter {
    private int count;

    public int next() {
        return ++count;
    }
}
