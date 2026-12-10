// Exercise 6: groupingBy (plain, into a TreeMap, with counting, mapping
// and summingInt as downstream collectors) and partitioningBy.
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

enum Ex6Kind { FRUIT, VEGETABLE }

record Ex6Item(String name, Ex6Kind kind, int cents) { }

public class Ex6Grouping {
    public static void main(String[] args) {
        List<String> words = List.of("ant", "bee", "wasp", "moth", "beetle", "fly", "cricket");

        Map<String, List<String>> byLast = words.stream()
                .collect(Collectors.groupingBy(w -> w.substring(w.length() - 1)));
        System.out.println("groupingBy last letter: " + byLast + "   (a HashMap, order unspecified)");

        Map<String, List<String>> sorted = words.stream()
                .collect(Collectors.groupingBy(w -> w.substring(w.length() - 1),
                        TreeMap::new, Collectors.toList()));
        System.out.println("same, into a TreeMap:   " + sorted);

        Map<Integer, Long> countByLength = words.stream()
                .collect(Collectors.groupingBy(String::length, TreeMap::new, Collectors.counting()));
        System.out.println("counting by length:     " + countByLength);

        List<Ex6Item> basket = List.of(
                new Ex6Item("apple", Ex6Kind.FRUIT, 60),
                new Ex6Item("leek", Ex6Kind.VEGETABLE, 120),
                new Ex6Item("pear", Ex6Kind.FRUIT, 80),
                new Ex6Item("carrot", Ex6Kind.VEGETABLE, 30),
                new Ex6Item("mango", Ex6Kind.FRUIT, 250));

        Map<Ex6Kind, List<String>> namesByKind = basket.stream()
                .collect(Collectors.groupingBy(Ex6Item::kind, TreeMap::new,
                        Collectors.mapping(Ex6Item::name, Collectors.toList())));
        System.out.println("mapping to names:       " + namesByKind);

        Map<Ex6Kind, Integer> centsByKind = basket.stream()
                .collect(Collectors.groupingBy(Ex6Item::kind, TreeMap::new,
                        Collectors.summingInt(Ex6Item::cents)));
        System.out.println("summingInt:             " + centsByKind);

        Map<Boolean, List<String>> cheap = basket.stream()
                .collect(Collectors.partitioningBy(i -> i.cents() < 100,
                        Collectors.mapping(Ex6Item::name, Collectors.toList())));
        System.out.println("partitioningBy < 100:   " + cheap);
        System.out.println("cheap ones:             " + cheap.get(true));

        Map<Boolean, List<String>> none = basket.stream()
                .filter(i -> i.cents() > 1000)
                .collect(Collectors.partitioningBy(i -> i.cents() < 100,
                        Collectors.mapping(Ex6Item::name, Collectors.toList())));
        System.out.println("partitioning nothing:   " + none);
        Map<Ex6Kind, List<Ex6Item>> grouped = basket.stream()
                .filter(i -> i.cents() > 1000)
                .collect(Collectors.groupingBy(Ex6Item::kind));
        System.out.println("grouping nothing:       " + grouped);
    }
}
