import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

// Exercise 2: checked vs unchecked. Files.readString declares
// "throws IOException" (checked), so the compiler forces us to handle it.
// Integer.parseInt can throw NumberFormatException (unchecked): no force.
//
// Broken version (the same file without "throws IOException" on load):
//     static String load(String name) {
//         return Files.readString(Path.of(name));
//     }
// javac says (the second error is because main now catches an IOException
// that, as far as the compiler knows, nothing in its try can throw):
//     Ex2CheckedUnchecked.java:25: error: unreported exception IOException; must be caught or declared to be thrown
//             return Files.readString(Path.of(name));
//                                    ^
//     Ex2CheckedUnchecked.java:43: error: exception IOException is never thrown in body of corresponding try statement
//             } catch (IOException e) {
//               ^
//     2 errors
public class Ex2CheckedUnchecked {
    // Fix 1: declare it, and let the caller decide.
    static String load(String name) throws IOException {
        return Files.readString(Path.of(name));
    }

    // Walks up the class hierarchy of an exception object.
    // Class<?> describes a class at runtime (the <?> is generics, lesson 14).
    static void printParents(Throwable t) {
        Class<?> c = t.getClass();
        StringBuilder sb = new StringBuilder(c.getSimpleName());
        while ((c = c.getSuperclass()) != null) {
            sb.append(" -> ").append(c.getSimpleName());
        }
        System.out.println("  " + sb);
    }

    public static void main(String[] args) {
        // Fix 2: catch it.
        try {
            System.out.println(load("missing.txt"));
        } catch (IOException e) {
            System.out.println("checked:   " + e.getClass().getName() + ": " + e.getMessage());
            printParents(e);
        }

        try {
            Integer.parseInt("12x");                    // compiles without try: unchecked
        } catch (NumberFormatException e) {
            System.out.println("unchecked: " + e.getClass().getName() + ": " + e.getMessage());
            printParents(e);
        }

        printParents(new StackOverflowError());
    }
}
