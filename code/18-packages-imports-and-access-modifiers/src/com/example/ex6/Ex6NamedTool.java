package com.example.ex6;

// A class in a named package. It can't see classes in the unnamed package:
// there is no name to import them by.
//
// Broken version 1: "import Ex6DefaultPackage;" right under the package line.
// javac says:
//     src/com/example/ex6/Ex6NamedTool.java:2: error: '.' expected
//     import Ex6DefaultPackage;
//                             ^
//
// Broken version 2: a method using it without an import,
//     static String fromUnnamed() { return Ex6DefaultPackage.hello(); }
// javac says:
//     src/com/example/ex6/Ex6NamedTool.java:21: error: cannot find symbol
//         static String fromUnnamed() { return Ex6DefaultPackage.hello(); }
//                                              ^
//       symbol:   variable Ex6DefaultPackage
//       location: class Ex6NamedTool
public class Ex6NamedTool {
    public static String describe() {
        return Ex6NamedTool.class.getName() + " in package \""
                + Ex6NamedTool.class.getPackageName() + "\"";
    }
}
