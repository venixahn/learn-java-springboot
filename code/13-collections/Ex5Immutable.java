// Exercise 5: List.of, Set.of and Map.of make collections that can't change.
// List.copyOf makes an independent unmodifiable copy, while
// Collections.unmodifiableList only wraps the original: a read-only view.
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Ex5Immutable {
    public static void main(String[] args) {
        List<String> fixed = List.of("red", "green");
        try {
            fixed.add("blue");
        } catch (UnsupportedOperationException e) {
            System.out.println("List.of(...).add -> " + e);
            System.out.println("  thrown at " + e.getStackTrace()[0]);
        }
        try {
            List.of("red", null);
        } catch (NullPointerException e) {
            System.out.println("List.of with null -> " + e.getClass().getName());
        }
        try {
            Set.of("red", "red");
        } catch (IllegalArgumentException e) {
            System.out.println("Set.of duplicates -> " + e);
        }
        try {
            Map.of("red", 1, "red", 2);
        } catch (IllegalArgumentException e) {
            System.out.println("Map.of duplicate keys -> " + e);
        }

        List<String> source = new ArrayList<>(List.of("red", "green"));   // modifiable copy
        List<String> copy = List.copyOf(source);                          // snapshot
        List<String> view = Collections.unmodifiableList(source);         // window
        source.add("blue");
        System.out.println("source " + source + ", copy " + copy + ", view " + view);
        try {
            view.add("pink");
        } catch (UnsupportedOperationException e) {
            System.out.println("view.add -> " + e);
        }
    }
}
