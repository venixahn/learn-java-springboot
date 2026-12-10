package com.example.ex3.lib;

// Package-private class: usable only inside com.example.ex3.lib.
class Ex3CounterHelper {
    static void clear(Ex3Counter counter) {
        counter.count = 0;                   // package-private field, same package: OK
        System.out.println("  (helper in " + Ex3CounterHelper.class.getPackageName()
                + " set count directly)");
    }
}
