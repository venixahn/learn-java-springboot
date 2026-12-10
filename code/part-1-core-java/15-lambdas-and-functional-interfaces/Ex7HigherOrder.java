// Exercise 7: higher-order functions, i.e. methods that take a function,
// return a function, or both.
import java.util.List;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public class Ex7HigherOrder {
    // Returns a function. Each call makes a new lambda that captured its own factor.
    static IntUnaryOperator makeMultiplier(int factor) {
        return x -> x * factor;
    }

    // Takes a function and returns a new one that applies it twice.
    static <T> UnaryOperator<T> twice(UnaryOperator<T> f) {
        return x -> f.apply(f.apply(x));
    }

    // Returns a predicate built from a parameter.
    static Predicate<String> longerThan(int n) {
        return s -> s.length() > n;
    }

    // Takes a function as data: counts the elements that pass the test.
    static <T> int countIf(List<T> items, Predicate<? super T> test) {
        int count = 0;
        for (T item : items) {
            if (test.test(item)) {
                count++;
            }
        }
        return count;
    }

    // Takes an action and calls it until it succeeds or the attempts run out.
    static <T> T retry(int attempts, Supplier<T> action) {
        RuntimeException last = null;
        for (int i = 1; i <= attempts; i++) {
            try {
                return action.get();
            } catch (RuntimeException e) {
                System.out.println("  attempt " + i + " failed: " + e.getMessage());
                last = e;
            }
        }
        throw last;
    }

    public static void main(String[] args) {
        IntUnaryOperator triple = makeMultiplier(3);
        IntUnaryOperator tenTimes = makeMultiplier(10);
        System.out.println("triple(7) = " + triple.applyAsInt(7) + ", tenTimes(7) = " + tenTimes.applyAsInt(7));
        System.out.println("triple then tenTimes: " + triple.andThen(tenTimes).applyAsInt(2));

        UnaryOperator<String> exclaim = s -> s + "!";
        UnaryOperator<Integer> square = x -> x * x;
        System.out.println(twice(exclaim).apply("hey") + " " + twice(square).apply(3));

        List<String> words = List.of("map", "filter", "lambda", "fold", "closure");
        System.out.println("longer than 4: " + countIf(words, longerThan(4)));
        System.out.println("contains 'l':  " + countIf(words, w -> w.contains("l")));

        int[] calls = {0};                               // an array: the reference stays final
        String result = retry(3, () -> {
            calls[0]++;
            if (calls[0] < 3) {
                throw new IllegalStateException("not ready (call " + calls[0] + ")");
            }
            return "connected on call " + calls[0];
        });
        System.out.println(result);

        try {
            retry(2, () -> Integer.parseInt("twelve"));
        } catch (NumberFormatException e) {
            System.out.println("gave up: " + e.getMessage());
        }

        Function<Integer, Function<Integer, Integer>> adder = a -> b -> a + b;   // returns a function
        System.out.println("adder.apply(2).apply(5) = " + adder.apply(2).apply(5));
    }
}
