// Exercise 3: the everyday intermediate operations (filter, map, distinct,
// sorted, limit, skip, flatMap) and the terminal operations count and
// reduce.
import java.util.Comparator;
import java.util.List;

record Ex3Team(String name, List<String> members) { }

public class Ex3CoreOps {
    public static void main(String[] args) {
        List<Integer> nums = List.of(5, 3, 8, 3, 1, 8, 9, 2);
        System.out.println("nums:             " + nums);
        System.out.println("filter even:      " + nums.stream().filter(n -> n % 2 == 0).toList());
        System.out.println("map n * 10:       " + nums.stream().map(n -> n * 10).toList());
        System.out.println("distinct:         " + nums.stream().distinct().toList());
        System.out.println("sorted:           " + nums.stream().sorted().toList());
        System.out.println("sorted reversed:  "
                + nums.stream().sorted(Comparator.reverseOrder()).toList());
        System.out.println("skip 2, limit 3:  " + nums.stream().skip(2).limit(3).toList());
        System.out.println("count > 4:        " + nums.stream().filter(n -> n > 4).count());

        List<String> words = List.of("stream", "map", "filter");
        System.out.println("map to length:    " + words.stream().map(String::length).toList());

        List<Ex3Team> teams = List.of(
                new Ex3Team("red", List.of("Ana", "Ben")),
                new Ex3Team("blue", List.of("Cleo")),
                new Ex3Team("green", List.of("Dan", "Eve", "Ana")));
        System.out.println("map members:      " + teams.stream().map(Ex3Team::members).toList());
        System.out.println("flatMap members:  "
                + teams.stream().flatMap(t -> t.members().stream()).toList());
        System.out.println("distinct people:  "
                + teams.stream().flatMap(t -> t.members().stream()).distinct().count());

        int sum = nums.stream().reduce(0, (a, b) -> a + b);
        int product = nums.stream().reduce(1, (a, b) -> a * b);
        System.out.println("reduce sum:       " + sum);
        System.out.println("reduce product:   " + product);
        System.out.println("reduce max:       " + nums.stream().reduce(Integer::max));
        System.out.println("reduce on empty:  " + List.<Integer>of().stream().reduce(Integer::max));
        String joined = words.stream().reduce("", (acc, w) -> acc + w.charAt(0));
        System.out.println("first letters:    " + joined);
    }
}
