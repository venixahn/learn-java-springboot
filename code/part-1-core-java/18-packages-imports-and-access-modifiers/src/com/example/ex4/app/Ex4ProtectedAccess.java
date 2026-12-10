package com.example.ex4.app;

import com.example.ex4.base.Ex4Account;
import com.example.ex4.base.Ex4Auditor;

// Exercise 4: protected across packages. Ex4Account's protected members are
// open to its own package (Ex4Auditor) and to subclasses (Ex4SavingsAccount),
// but this class is neither a subclass nor in com.example.ex4.base.
//
// Broken version: three extra lines at the end of main:
//     System.out.println(asParent.balanceCents);
//     asParent.log("hi");
//     Ex4Account plain = new Ex4Account(100);
// javac says:
//     src/com/example/ex4/app/Ex4ProtectedAccess.java:36: error: balanceCents has protected access in Ex4Account
//             System.out.println(asParent.balanceCents);
//                                        ^
//     src/com/example/ex4/app/Ex4ProtectedAccess.java:37: error: log(String) has protected access in Ex4Account
//             asParent.log("hi");
//                     ^
//     src/com/example/ex4/app/Ex4ProtectedAccess.java:38: error: Ex4Account(long) has protected access in Ex4Account
//             Ex4Account plain = new Ex4Account(100);
//                                ^
public class Ex4ProtectedAccess {
    public static void main(String[] args) {
        Ex4SavingsAccount savings = new Ex4SavingsAccount(10_000);
        savings.addInterest(5);
        System.out.println("savings balance: " + savings.balance());

        Ex4SavingsAccount old = new Ex4SavingsAccount(2_500);
        savings.takeOver(old);
        System.out.println("after takeOver:  " + savings.balance() + " and " + old.balance());

        Ex4Account asParent = savings;               // the parent type is public
        System.out.println(Ex4Auditor.audit(asParent));
    }
}
