package com.example.ex1;

// Exercise 1: a class's full name is its package plus its simple name.
// Ex1Greeter is in the subpackage com.example.ex1.util. Being "inside"
// com.example.ex1 gives no special access: it still needs an import.
//
// Broken version (the same file without the import line):
// javac says (and the same again for the Ex1Greeter.greet line):
//     src/com/example/ex1/Ex1PackageNames.java:20: error: cannot find symbol
//             System.out.println("greeter:      " + Ex1Greeter.class.getName());
//                                                   ^
//       symbol:   class Ex1Greeter
//       location: class Ex1PackageNames
import com.example.ex1.util.Ex1Greeter;

public class Ex1PackageNames {
    public static void main(String[] args) {
        System.out.println("simple name:  " + Ex1PackageNames.class.getSimpleName());
        System.out.println("package:      " + Ex1PackageNames.class.getPackageName());
        System.out.println("full name:    " + Ex1PackageNames.class.getName());
        System.out.println("greeter:      " + Ex1Greeter.class.getName());
        System.out.println(Ex1Greeter.greet("packages"));

        // String, Math and System come from java.lang, imported automatically.
        System.out.println("String is     " + String.class.getName());
        System.out.println("Math is       " + Math.class.getName());

        // An FQCN works anywhere without an import.
        java.time.LocalDate date = java.time.LocalDate.of(2026, 12, 8);
        System.out.println("FQCN, no import: " + date + " is a " + date.getClass().getName());
    }
}
