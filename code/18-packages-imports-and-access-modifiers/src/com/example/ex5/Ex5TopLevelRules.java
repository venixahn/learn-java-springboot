package com.example.ex5;

import java.lang.reflect.Modifier;

// Exercise 5: a top-level class (not nested in another class) is either
// public or package-private. One file may hold many top-level classes, but
// at most one public one, and the file must be named after it.
//
// Broken version 1: "private class Ex5Secret { }" at the top level, just
// above Ex5Helper (protected gives the same error, with "protected").
// javac says:
//     src/com/example/ex5/Ex5TopLevelRules.java:32: error: modifier private not allowed here
//     private class Ex5Secret { }
//             ^
//
// Broken version 2: "public class Ex5Helper" in this file. javac says:
//     src/com/example/ex5/Ex5TopLevelRules.java:32: error: class Ex5Helper is public, should be declared in a file named Ex5Helper.java
//     public class Ex5Helper {
//            ^
//
// Broken version 3: Ex5Helper's toString() without "public". An override
// can't be less visible than the method it overrides. javac says:
//     src/com/example/ex5/Ex5TopLevelRules.java:38: error: toString() in Ex5Helper cannot override toString() in Object
//         String toString() {          // Object.toString() is public, so this must be too
//                ^
//       attempting to assign weaker access privileges; was public
//
// A NESTED class is a member of its outer class, so it may be private
// (or protected), like a field.

// A package-private top-level class: fine.
class Ex5Helper {
    static String help() {
        return "helping";
    }

    @Override
    public String toString() {          // Object.toString() is public, so this must be too
        return "an Ex5Helper";
    }
}

public class Ex5TopLevelRules {
    private static class Ex5Nested {    // nested: private is allowed
    }

    static String describe(Class<?> c) {
        String mods = Modifier.toString(c.getModifiers());
        return c.getSimpleName() + ": " + (mods.isEmpty() ? "(package-private)" : mods);
    }

    public static void main(String[] args) {
        System.out.println(describe(Ex5TopLevelRules.class));
        System.out.println(describe(Ex5Helper.class));
        System.out.println(describe(Ex5Nested.class));
        System.out.println("Ex5Helper.help() -> " + Ex5Helper.help() + ", " + new Ex5Helper());
    }
}
