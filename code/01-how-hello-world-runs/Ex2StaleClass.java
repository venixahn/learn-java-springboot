// Exercise 2: edit the source but DON'T recompile. Which message does `java` print?
// The JVM only runs .class files, so it keeps running the old bytecode
// until you run javac again.
public class Ex2StaleClass {
    public static void main(String[] args) {
        System.out.println("Version 1");
    }
}
