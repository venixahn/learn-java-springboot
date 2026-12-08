// Exercise 4: creating streams (Arrays.stream, Stream.of, IntStream.range
// and rangeClosed, String.chars) and the primitive IntStream with sum,
// average, max and summaryStatistics. average and max return
// OptionalDouble / OptionalInt, which may be empty.
//
// Broken version (in main, sum() on a Stream<Integer>, not an IntStream):
//     int total = prices.stream().sum();
// javac says:
//     Ex4NumberStreams.java:26: error: cannot find symbol
//             int total = prices.stream().sum();
//                                        ^
//       symbol:   method sum()
//       location: interface Stream<Integer>
//     1 error
import java.util.Arrays;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Ex4NumberStreams {
    public static void main(String[] args) {
        List<Integer> prices = List.of(120, 450, 89, 300);
        int total = prices.stream().mapToInt(Integer::intValue).sum();   // fixed: mapToInt first
        System.out.println("sum " + total);

        int[] temps = {12, 17, 9, 21, 15};
        OptionalDouble avg = Arrays.stream(temps).average();
        OptionalInt max = Arrays.stream(temps).max();
        System.out.println("average " + avg + ", max " + max);
        System.out.println("getAsDouble " + avg.getAsDouble() + ", getAsInt " + max.getAsInt());

        OptionalDouble none = IntStream.empty().average();
        System.out.println("empty average " + none + ", orElse(0) " + none.orElse(0));
        try {
            none.getAsDouble();
        } catch (java.util.NoSuchElementException e) {
            System.out.println("getAsDouble on empty -> " + e);
        }

        IntSummaryStatistics stats = Arrays.stream(temps).summaryStatistics();
        System.out.println(stats);

        System.out.println("range(0, 5)       " + IntStream.range(0, 5).boxed().toList());
        System.out.println("rangeClosed(1, 5) " + IntStream.rangeClosed(1, 5).boxed().toList());
        System.out.println("1 + ... + 100     " + IntStream.rangeClosed(1, 100).sum());
        System.out.println("Stream.of         " + Stream.of("x", "y", "z").map(String::toUpperCase).toList());
        System.out.println("Arrays.stream     "
                + Arrays.stream(new String[] {"b", "a", "c"}).sorted().toList());

        String word = "banana";
        long as = word.chars().filter(c -> c == 'a').count();
        System.out.println("chars() first     " + word.chars().findFirst().getAsInt());
        System.out.println("'a' in banana     " + as);
        System.out.println("boxed squares     " + IntStream.rangeClosed(1, 4).map(n -> n * n).boxed().toList());
    }
}
