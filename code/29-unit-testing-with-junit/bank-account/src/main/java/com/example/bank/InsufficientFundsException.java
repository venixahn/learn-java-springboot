package com.example.bank;

public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(long balance, long requested) {
        super("balance " + balance + " is less than " + requested);
    }
}
