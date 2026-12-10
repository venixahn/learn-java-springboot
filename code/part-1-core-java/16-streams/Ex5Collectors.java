// Exercise 5: collecting results. toList() vs Collectors.toList(),
// toSet, toMap (and its IllegalStateException on a duplicate key, fixed
// with a merge function), and joining.
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

record Ex5Book(String title, String author, int pages) { }

public class Ex5Collectors {
    public static void main(String[] args) {
        List<Ex5Book> books = List.of(
                new Ex5Book("Dune", "Herbert", 412),
                new Ex5Book("Emma", "Austen", 474),
                new Ex5Book("Persuasion", "Austen", 249),
                new Ex5Book("Ubik", "Dick", 202));

        List<String> fixed = books.stream().map(Ex5Book::title).toList();
        List<String> growable = books.stream().map(Ex5Book::title).collect(Collectors.toList());
        growable.add("Kindred");
        System.out.println("Collectors.toList() then add: " + growable);
        try {
            fixed.add("Kindred");
        } catch (UnsupportedOperationException e) {
            System.out.println("toList() then add -> " + e);
        }

        Set<String> authors = books.stream().map(Ex5Book::author).collect(Collectors.toSet());
        System.out.println("toSet: " + authors + "   (order unspecified)");

        Map<String, Integer> pagesByTitle = books.stream()
                .collect(Collectors.toMap(Ex5Book::title, Ex5Book::pages));
        System.out.println("toMap: " + pagesByTitle + "   (order unspecified)");

        try {
            books.stream().collect(Collectors.toMap(Ex5Book::author, Ex5Book::title));
        } catch (IllegalStateException e) {
            System.out.println("toMap by author -> " + e);
        }

        Map<String, String> titlesByAuthor = books.stream()
                .collect(Collectors.toMap(Ex5Book::author, Ex5Book::title,
                        (a, b) -> a + " & " + b,     // merge: what to do on a duplicate key
                        TreeMap::new));
        System.out.println("toMap with merge: " + titlesByAuthor);

        System.out.println("joining:          "
                + books.stream().map(Ex5Book::title).collect(Collectors.joining()));
        System.out.println("joining(\", \"):    "
                + books.stream().map(Ex5Book::title).collect(Collectors.joining(", ")));
        System.out.println("with prefix/suffix: "
                + books.stream().map(Ex5Book::title).collect(Collectors.joining(" | ", "<", ">")));
    }
}
