package com.example.ex3;

// Exercise 3: java -jar ignores -cp and CLASSPATH. The helper class lives in a
// separate jar (lib/ex3-helper.jar). The program asks for it by name, so a
// missing helper is reported instead of crashing. The notes show the jar commands.
public class Ex3ClasspathCheck {
    public static void main(String[] args) {
        System.out.println("java.class.path: " + System.getProperty("java.class.path"));
        try {
            Class<?> helper = Class.forName("com.example.ex3.helper.Ex3Helper");
            System.out.println("found " + helper.getSimpleName() + ": "
                    + helper.getMethod("message").invoke(null));
        } catch (ClassNotFoundException e) {
            System.out.println("not found: " + e.getMessage());
        } catch (ReflectiveOperationException e) {
            System.out.println("failed: " + e);
        }
    }
}
