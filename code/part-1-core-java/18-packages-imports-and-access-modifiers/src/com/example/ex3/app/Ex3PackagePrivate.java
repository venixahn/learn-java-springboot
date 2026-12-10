package com.example.ex3.app;

import com.example.ex3.lib.Ex3Counter;

// Exercise 3: package-private (no keyword) means "this package only".
// This class is in com.example.ex3.app, so it sees only the public parts of
// com.example.ex3.lib. Not even a subclass in another package gets more.
//
// Broken version 1: "c.count = 99;" in main. javac says:
//     src/com/example/ex3/app/Ex3PackagePrivate.java:40: error: count is not public in Ex3Counter; cannot be accessed from outside package
//             c.count = 99;
//              ^
//
// Broken version 2: importing com.example.ex3.lib.Ex3CounterHelper and calling
// "Ex3CounterHelper.clear(c);" in main (instead of c.reset()). The import
// line already fails, and the call fails again:
//     src/com/example/ex3/app/Ex3PackagePrivate.java:4: error: Ex3CounterHelper is not public in com.example.ex3.lib; cannot be accessed from outside package
//     import com.example.ex3.lib.Ex3CounterHelper;
//                               ^
//     src/com/example/ex3/app/Ex3PackagePrivate.java:43: error: Ex3CounterHelper is not public in com.example.ex3.lib; cannot be accessed from outside package
//             Ex3CounterHelper.clear(c);
//             ^
//
// Broken version 3: "count += 10;" inside the subclass below. javac says:
//     src/com/example/ex3/app/Ex3PackagePrivate.java:31: error: count is not public in Ex3Counter; cannot be accessed from outside package
//                 count += 10;
//                 ^
class Ex3SubCounter extends Ex3Counter {
    void bump() {
        for (int i = 0; i < 10; i++) {
            increment();                     // the public method is fine
        }
    }
}

public class Ex3PackagePrivate {
    public static void main(String[] args) {
        Ex3Counter c = new Ex3Counter();
        c.increment();
        c.increment();
        System.out.println("after 2 increments: " + c.value());
        c.reset();
        System.out.println("after reset:        " + c.value());

        Ex3SubCounter sub = new Ex3SubCounter();
        sub.bump();
        System.out.println("subclass bumped:    " + sub.value());
    }
}
