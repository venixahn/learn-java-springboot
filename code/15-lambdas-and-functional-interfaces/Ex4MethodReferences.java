// Exercise 4: the four kinds of method reference, each next to the lambda
// it stands for. Each pair gives the same results.
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class Ex4MethodReferences {
    public static void main(String[] args) {
        // 1. Static method:  Class::staticMethod
        Function<String, Integer> parseL = s -> Integer.parseInt(s);
        Function<String, Integer> parseR = Integer::parseInt;
        System.out.println("static:      " + parseL.apply("42") + " " + parseR.apply("42"));

        // 2. Bound instance: object::method  (the object is fixed now)
        String prefix = "Mr. ";
        Function<String, String> greetL = s -> prefix.concat(s);
        Function<String, String> greetR = prefix::concat;
        System.out.println("bound:       " + greetL.apply("Bean") + " / " + greetR.apply("Bean"));

        // 3. Unbound instance: Class::method  (the first argument is the object)
        Function<String, String> upperL = s -> s.toUpperCase();
        Function<String, String> upperR = String::toUpperCase;
        BiFunction<String, String, Boolean> startsL = (s, p) -> s.startsWith(p);
        BiFunction<String, String, Boolean> startsR = String::startsWith;
        System.out.println("unbound:     " + upperL.apply("abc") + " " + upperR.apply("abc")
                + " " + startsL.apply("lambda", "lam") + " " + startsR.apply("lambda", "lam"));

        // 4. Constructor: Class::new
        Supplier<List<String>> newListL = () -> new ArrayList<>();
        Supplier<List<String>> newListR = ArrayList::new;
        Function<String, StringBuilder> builderR = StringBuilder::new;   // calls new StringBuilder(String)
        List<String> list = newListR.get();
        list.add("first");
        System.out.println("constructor: " + newListL.get() + " " + list + " "
                + builderR.apply("abc").reverse());

        // A bound reference captures the object once, when it is created.
        StringBuilder log = new StringBuilder();
        Function<String, StringBuilder> append = log::append;
        append.apply("one ");
        append.apply("two");
        System.out.println("log:         " + log);

        // System.out::println is a bound reference too: System.out is the object.
        Predicate<String> isEmpty = String::isEmpty;
        List.of("a", "", "b").forEach(s -> System.out.println("  \"" + s + "\" empty? " + isEmpty.test(s)));
        List.of("x", "y").forEach(System.out::println);
    }
}
