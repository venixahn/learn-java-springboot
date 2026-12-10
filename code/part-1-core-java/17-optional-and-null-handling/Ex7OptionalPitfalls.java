// Exercise 7: misusing Optional. An Optional variable that is itself null,
// isPresent() + get() instead of orElse, Optional as a parameter, and the primitive
// OptionalInt that streams of int return.
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

public class Ex7OptionalPitfalls {
    static Optional<String> badLookup(String key) {
        return null;                                   // DON'T: defeats the purpose
    }

    static String greetBad(Optional<String> name) {    // DON'T: Optional parameter
        return "Hello, " + name.orElse("guest");
    }

    static String greet(String name) {                 // DO: plain parameter...
        return "Hello, " + name;
    }

    static String greet() {                            // ...and an overload
        return greet("guest");
    }

    public static void main(String[] args) {
        try {
            System.out.println(badLookup("x").isPresent());
        } catch (NullPointerException e) {
            System.out.println("badLookup(\"x\").isPresent() -> " + e.getMessage());
        }

        Optional<String> maybe = Optional.empty();
        if (maybe.isPresent()) {                       // works, but is an if != null in disguise
            System.out.println(maybe.get());
        }
        System.out.println("orElse instead: " + maybe.orElse("(none)"));

        System.out.println(greetBad(Optional.of("Ada")) + " / " + greetBad(Optional.empty()));
        try {
            System.out.println(greetBad(null));        // the caller can still pass null
        } catch (NullPointerException e) {
            System.out.println("greetBad(null) -> NullPointerException");
        }
        System.out.println(greet("Ada") + " / " + greet());

        OptionalInt max = IntStream.of(4, 9, 2).max();
        OptionalInt none = IntStream.empty().max();
        System.out.println("max of [4, 9, 2] = " + max + ", getAsInt() = " + max.getAsInt());
        System.out.println("max of []        = " + none + ", orElse(-1) = " + none.orElse(-1));
        Optional<Integer> boxed = Optional.of(9);
        System.out.println("Optional<Integer> " + boxed + " vs OptionalInt " + OptionalInt.of(9));
    }
}
