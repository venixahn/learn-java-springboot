// Exercise 6: the collection methods that take a lambda (forEach, removeIf,
// replaceAll, Map.forEach, computeIfAbsent, merge) and Comparator chains
// built from method references on a record.
//
// Broken version (in main, a lambda instead of the method reference before
// .reversed(): the chain gives the lambda no target type, so b is an Object):
//     books.sort(Comparator.comparingInt(b -> b.year()).reversed());
// javac says:
//     Ex6CollectionLambdas.java:58: error: cannot find symbol
//             books.sort(Comparator.comparingInt(b -> b.year()).reversed());
//                                                      ^
//       symbol:   method year()
//       location: variable b of type Object
//     1 error
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

record Ex6Book(String title, String author, int year) { }

public class Ex6CollectionLambdas {
    public static void main(String[] args) {
        List<String> words = new ArrayList<>(List.of("apple", "", "kiwi", "plum", " ", "fig", "pear"));
        words.removeIf(String::isBlank);                 // Predicate: drop "" and " "
        words.replaceAll(w -> w.toUpperCase());          // UnaryOperator: change each element
        words.forEach(w -> System.out.print("[" + w + "]"));   // Consumer: one call per element
        System.out.println();

        // merge: put 1 the first time, otherwise combine old and new with Integer::sum
        Map<Character, Integer> counts = new TreeMap<>();
        for (char c : "mississippi".toCharArray()) {
            counts.merge(c, 1, Integer::sum);
        }
        counts.forEach((letter, n) -> System.out.print("(" + letter + " " + n + ")"));   // BiConsumer
        System.out.println();

        // computeIfAbsent: create the list only the first time a key is seen
        Map<Integer, List<String>> byLength = new TreeMap<>();
        for (String w : words) {
            byLength.computeIfAbsent(w.length(), len -> new ArrayList<>()).add(w);
        }
        System.out.println(byLength);

        List<Ex6Book> books = new ArrayList<>(List.of(
                new Ex6Book("Dune", "Herbert", 1965),
                new Ex6Book("Emma", "Austen", 1815),
                new Ex6Book("Persuasion", "Austen", 1817),
                new Ex6Book("Neuromancer", "Gibson", 1984),
                new Ex6Book("Pride and Prejudice", "Austen", 1813)));

        books.sort(Comparator.comparing(Ex6Book::author)
                .thenComparing(Ex6Book::year));
        print("by author, then year:", books, b -> b.author() + " " + b.year());

        books.sort(Comparator.comparingInt(Ex6Book::year).reversed());
        print("newest first:", books, b -> b.year() + " " + b.title());

        books.sort(Comparator.comparing(Ex6Book::author).reversed()
                .thenComparing(Ex6Book::title));
        print("author Z to A, then title:", books, b -> b.author() + " " + b.title());
    }

    // Higher-order helper: the caller chooses how each book is labelled.
    static void print(String heading, List<Ex6Book> books, Function<Ex6Book, String> label) {
        List<String> labels = new ArrayList<>();
        books.forEach(b -> labels.add(label.apply(b)));
        System.out.println(heading + " " + String.join(", ", labels));
    }
}
