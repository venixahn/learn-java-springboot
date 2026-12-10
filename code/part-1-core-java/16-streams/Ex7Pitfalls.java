// Exercise 7: stream pitfalls. A stream can be used only once, side
// effects in lambdas are fragile, the source must not be modified during
// the pipeline, and a parallel stream gives up encounter order in forEach.
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Ex7Pitfalls {
    public static void main(String[] args) {
        Stream<String> once = Stream.of("a", "b", "c");
        System.out.println("first use: " + once.count());
        try {
            once.count();
        } catch (IllegalStateException e) {
            System.out.println("second use -> " + e);
        }

        // Side effect: filling an outside list from inside the pipeline.
        List<Integer> evensBad = new ArrayList<>();
        IntStream.rangeClosed(1, 10).filter(n -> n % 2 == 0).forEach(evensBad::add);
        // Better: let the stream build the result.
        List<Integer> evensGood = IntStream.rangeClosed(1, 10).filter(n -> n % 2 == 0).boxed().toList();
        System.out.println("side effect: " + evensBad + ", collected: " + evensGood);

        // A peek-based count that a clever stream may skip entirely.
        int[] seen = {0};
        long size = List.of("x", "y", "z").stream().peek(s -> seen[0]++).count();
        System.out.println("count() = " + size + ", but peek ran " + seen[0] + " times");

        // Modifying the source while the stream runs.
        List<String> names = new ArrayList<>(List.of("Ana", "Ben", "Cleo"));
        try {
            names.stream().forEach(n -> names.add(n + "2"));
        } catch (java.util.ConcurrentModificationException e) {
            System.out.println("adding to the source -> " + e);
        }
        System.out.println("source now: " + names);

        // Parallel: forEach visits elements in no particular order.
        System.out.print("parallel forEach:        ");
        IntStream.rangeClosed(1, 8).parallel().forEach(n -> System.out.print(n + " "));
        System.out.println();
        System.out.println("parallel toList keeps order: "
                + IntStream.rangeClosed(1, 8).parallel().boxed().toList());
    }
}
