package com.example.ex2;

import static java.lang.Math.*;          // static import: every static member of Math

import java.util.*;                      // on-demand: every type in java.util
import java.util.function.Function;      // NOT covered by java.util.* (a different package)

// Exercise 2: the kinds of import, and a name clash.
//
// Broken version 1 (without the java.util.function.Function import):
// "*" brings in the types of one package, not of its subpackages.
// javac says:
//     src/com/example/ex2/Ex2Imports.java:35: error: cannot find symbol
//             Function<String, Integer> length = String::length;
//             ^
//       symbol:   class Function
//       location: class Ex2Imports
//
// Broken version 2 (adding "import java.sql.*;" under "import java.util.*;"):
// both packages have a class called Date. javac says (the same error is
// reported a second time for the "new Date(0)" on that line):
//     src/com/example/ex2/Ex2Imports.java:44: error: reference to Date is ambiguous
//             Date utilDate = new Date(0);                       // java.util.Date
//             ^
//       both class java.sql.Date in java.sql and class java.util.Date in java.util match
//
// Two fixes: a single-type "import java.util.Date;" (it beats any "*" import),
// or, as here, only java.util.* is imported and java.sql.Date is written out
// in full (its fully qualified name) wherever it is used.
public class Ex2Imports {
    public static void main(String[] args) {
        List<String> langs = new ArrayList<>(List.of("Java", "Kotlin", "Scala"));
        Collections.sort(langs, Comparator.reverseOrder());
        System.out.println("java.util.*:     " + langs);

        Function<String, Integer> length = String::length;
        System.out.println("Function import: " + length.apply("packages"));

        // Thanks to the static import: sqrt, max and PI without "Math."
        System.out.println("static import:   sqrt(16) = " + sqrt(16) + ", max(3, 7) = " + max(3, 7)
                + ", PI = " + PI);

        Date utilDate = new Date(0);                       // java.util.Date
        java.sql.Date sqlDate = java.sql.Date.valueOf("2026-12-08");
        System.out.println("Date is          " + utilDate.getClass().getName());
        System.out.println("java.sql.Date is " + sqlDate.getClass().getName() + ": " + sqlDate);
    }
}
