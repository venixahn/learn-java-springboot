package com.example.ex4.base;

// Same package as Ex4Account, but NOT a subclass: protected still lets it in,
// because protected includes package access.
public class Ex4Auditor {
    public static String audit(Ex4Account account) {
        return "auditor read balanceCents = " + account.balanceCents;
    }
}
