package com.example.ex4.app;

import com.example.ex4.base.Ex4Account;

// A subclass in ANOTHER package: it may use the protected members it
// inherits, through "this" (or a reference of its own type).
//
// Broken version: takeOver(Ex4Account other), i.e. a parameter of the PARENT
// type. "other" might be some other kind of account, which this class has
// no business poking into, so javac says:
//     src/com/example/ex4/app/Ex4SavingsAccount.java:29: error: balanceCents has protected access in Ex4Account
//             balanceCents += other.balanceCents;          // other is a SavingsAccount: OK
//                                  ^
//     src/com/example/ex4/app/Ex4SavingsAccount.java:30: error: balanceCents has protected access in Ex4Account
//             other.balanceCents = 0;
//                  ^
public class Ex4SavingsAccount extends Ex4Account {
    public Ex4SavingsAccount(long balanceCents) {
        super(balanceCents);                         // protected constructor via super: OK
    }

    public void addInterest(int percent) {
        long interest = balanceCents * percent / 100; // this.balanceCents: OK
        balanceCents += interest;
        log("added " + interest + " cents interest");  // protected method: OK
    }

    public void takeOver(Ex4SavingsAccount other) {
        balanceCents += other.balanceCents;          // other is a SavingsAccount: OK
        other.balanceCents = 0;
    }
}
