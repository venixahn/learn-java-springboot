// Exercise 2: laziness. Intermediate operations only build the pipeline;
// nothing runs until a terminal operation. Elements then flow one at a
// time through all stages, and short-circuiting operations stop early.
import java.util.List;
import java.util.stream.Stream;

public class Ex2Laziness {
    public static void main(String[] args) {
        List<String> words = List.of("kiwi", "apple", "fig", "banana", "plum");

        System.out.println("-- no terminal operation:");
        Stream<String> pipeline = words.stream()
                .filter(w -> {
                    System.out.println("  filter " + w);
                    return w.length() > 3;
                })
                .map(w -> {
                    System.out.println("  map    " + w);
                    return w.toUpperCase();
                });
        System.out.println("pipeline built, nothing printed yet");

        System.out.println("-- toList():");
        List<String> result = pipeline.toList();
        System.out.println("result " + result);

        System.out.println("-- findFirst() stops at the first match:");
        String first = words.stream()
                .peek(w -> System.out.println("  saw " + w))
                .filter(w -> w.length() > 4)
                .findFirst()
                .orElse("none");
        System.out.println("first long word: " + first);

        System.out.println("-- anyMatch():");
        boolean hasFig = words.stream()
                .peek(w -> System.out.println("  saw " + w))
                .anyMatch(w -> w.equals("fig"));
        System.out.println("has fig? " + hasFig);

        System.out.println("-- limit(2) on an endless stream:");
        List<Integer> powers = Stream.iterate(1, n -> n * 2)    // 1, 2, 4, 8, ... forever
                .peek(n -> System.out.println("  made " + n))
                .limit(2)
                .toList();
        System.out.println("powers " + powers);
        System.out.println("first 10 powers of 2: "
                + Stream.iterate(1, n -> n * 2).limit(10).toList());
    }
}
