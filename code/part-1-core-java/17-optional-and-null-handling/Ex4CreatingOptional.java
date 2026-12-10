// Exercise 4: creating an Optional (of, ofNullable, empty), asking it whether
// it holds a value, and what happens when you take a value that isn't there.
import java.util.NoSuchElementException;
import java.util.Optional;

public class Ex4CreatingOptional {
    public static void main(String[] args) {
        String found = "Ada";
        String missing = null;

        Optional<String> a = Optional.of(found);
        Optional<String> b = Optional.ofNullable(missing);
        Optional<String> c = Optional.empty();
        System.out.println("of(\"Ada\")          = " + a);
        System.out.println("ofNullable(null)   = " + b);
        System.out.println("empty()            = " + c);
        System.out.println("ofNullable(\"Ada\")  = " + Optional.ofNullable(found));
        try {
            Optional.of(missing);
        } catch (NullPointerException e) {
            System.out.println("of(null)           -> " + e);
            System.out.println("  thrown at " + e.getStackTrace()[0]);
        }

        System.out.println("a.isPresent() " + a.isPresent() + ", a.isEmpty() " + a.isEmpty());
        System.out.println("b.isPresent() " + b.isPresent() + ", b.isEmpty() " + b.isEmpty());
        System.out.println("b.equals(c) " + b.equals(c) + ", a.equals(Optional.of(\"Ada\")) " + a.equals(Optional.of("Ada")));

        System.out.println("a.get()         = " + a.get());
        System.out.println("a.orElseThrow() = " + a.orElseThrow());
        try {
            b.get();
        } catch (NoSuchElementException e) {
            System.out.println("b.get()         -> " + e);
        }
        try {
            b.orElseThrow();
        } catch (NoSuchElementException e) {
            System.out.println("b.orElseThrow() -> " + e);
        }
        try {
            b.orElseThrow(() -> new IllegalStateException("no nickname on file"));
        } catch (IllegalStateException e) {
            System.out.println("b.orElseThrow(supplier) -> " + e);
        }

        b.orElseThrow();                  // uncaught: ends the program
    }
}
