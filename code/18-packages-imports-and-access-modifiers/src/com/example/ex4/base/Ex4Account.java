package com.example.ex4.base;

// protected = this package + subclasses in any package.
public class Ex4Account {
    protected long balanceCents;

    protected Ex4Account(long balanceCents) {
        this.balanceCents = balanceCents;
    }

    protected void log(String message) {
        System.out.println("  [" + getClass().getSimpleName() + "] " + message);
    }

    public long balance() {
        return balanceCents;
    }
}
