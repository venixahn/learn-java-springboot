package com.example.bank;

import java.util.ArrayList;
import java.util.List;

/** A bank account. Amounts are whole cents (long), so there is no rounding. */
public class BankAccount {

    private final String owner;
    private long balance;
    private final List<String> history = new ArrayList<>();

    public BankAccount(String owner) {
        if (owner == null || owner.isBlank()) {
            throw new IllegalArgumentException("owner is required");
        }
        this.owner = owner;
    }

    public void deposit(long cents) {
        requirePositive(cents);
        balance += cents;
        history.add("deposit " + cents);
    }

    public void withdraw(long cents) {
        requirePositive(cents);
        if (cents > balance) {
            throw new InsufficientFundsException(balance, cents);
        }
        balance -= cents;
        history.add("withdraw " + cents);
    }

    public void transferTo(BankAccount target, long cents) {
        if (target == this) {
            throw new IllegalArgumentException("cannot transfer to the same account");
        }
        withdraw(cents);          // throws before anything changes if funds are short
        target.deposit(cents);
    }

    public String owner() {
        return owner;
    }

    public long balance() {
        return balance;
    }

    public List<String> history() {
        return List.copyOf(history);
    }

    private static void requirePositive(long cents) {
        if (cents <= 0) {
            throw new IllegalArgumentException("amount must be positive: " + cents);
        }
    }
}
