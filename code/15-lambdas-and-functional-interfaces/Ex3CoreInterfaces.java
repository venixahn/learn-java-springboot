// Exercise 3: the core interfaces of java.util.function, one primitive
// specialization, and the default methods that combine them.
import java.util.function.BiFunction;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public class Ex3CoreInterfaces {
    public static void main(String[] args) {
        Function<String, Integer> length = s -> s.length();         // T -> R
        BiFunction<String, Integer, String> repeat = (s, n) -> s.repeat(n);
        Predicate<String> isLong = s -> s.length() > 5;             // T -> boolean
        Consumer<String> printer = s -> System.out.println("  got " + s);   // T -> nothing
        Supplier<String> greeting = () -> "hello";                  // nothing -> T
        UnaryOperator<String> upper = s -> s.toUpperCase();         // T -> T
        BinaryOperator<Integer> plus = (a, b) -> a + b;             // (T, T) -> T
        IntPredicate even = n -> n % 2 == 0;                        // int -> boolean, no boxing

        System.out.println("apply:  " + length.apply("lambda"));
        System.out.println("apply:  " + repeat.apply("ab", 3));
        System.out.println("test:   " + isLong.test("lambda") + " " + isLong.test("java"));
        printer.accept("a value");
        System.out.println("get:    " + greeting.get());
        System.out.println("apply:  " + upper.apply("quiet") + " " + plus.apply(2, 3));
        System.out.println("test:   " + even.test(4) + " " + even.test(7));

        // Composing functions: andThen runs left to right, compose right to left.
        Function<Integer, Integer> plusOne = x -> x + 1;
        Function<Integer, Integer> times10 = x -> x * 10;
        System.out.println("plusOne.andThen(times10): " + plusOne.andThen(times10).apply(4));
        System.out.println("plusOne.compose(times10): " + plusOne.compose(times10).apply(4));
        System.out.println("length.andThen(times10):  " + length.andThen(times10).apply("abc"));
        System.out.println("identity:                 " + Function.<String>identity().apply("same"));

        // Combining predicates.
        Predicate<String> startsWithJ = s -> s.startsWith("J");
        Predicate<String> longJ = isLong.and(startsWithJ);
        Predicate<String> shortOrJ = isLong.negate().or(startsWithJ);
        for (String w : new String[] {"Java", "JavaScript", "Python", "Go"}) {
            System.out.printf("%-10s long and J: %-5b  short or J: %b%n",
                    w, longJ.test(w), shortOrJ.test(w));
        }
        Predicate<String> notBlank = Predicate.not(String::isBlank);  // a method reference (Ex4)
        System.out.println("not blank: " + notBlank.test("  ") + " " + notBlank.test(" x "));

        // A Consumer chain: both run, in order.
        Consumer<String> twice = printer.andThen(s -> System.out.println("  and again " + s));
        twice.accept("x");
    }
}
