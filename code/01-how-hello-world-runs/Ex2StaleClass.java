// Exercise 2: what happens when the source changes but isn't recompiled.
// The JVM only runs .class files, so it keeps running the old bytecode
// (printing "Version 1") until javac runs again.
public class Ex2StaleClass {
    public static void main(String[] args) {
        System.out.println("Version 1");
    }
}
