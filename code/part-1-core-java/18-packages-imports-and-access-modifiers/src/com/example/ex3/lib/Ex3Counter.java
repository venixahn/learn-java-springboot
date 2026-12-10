package com.example.ex3.lib;

// A public class with a package-private field (no modifier). Every class in
// com.example.ex3.lib may read and write "count"; nobody outside may.
public class Ex3Counter {
    int count;                               // package-private

    public void increment() {
        count++;
    }

    public int value() {
        return count;
    }

    public void reset() {
        Ex3CounterHelper.clear(this);        // a package-private class, same package: OK
    }
}
