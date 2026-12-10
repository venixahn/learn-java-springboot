// Exercise 3: fail fast. A constructor that checks for null throws at the
// line that caused the problem; one that doesn't stores the null and fails
// later, somewhere else. Methods returning a collection return an empty one.
import java.util.List;
import java.util.Map;
import java.util.Objects;

class Ex3LazyTicket {                     // no checks: accepts null silently
    private final String owner;

    Ex3LazyTicket(String owner) {
        this.owner = owner;
    }

    String label() {
        return owner.toUpperCase() + "-01";
    }
}

class Ex3StrictTicket {                   // checks at the door
    private final String owner;

    Ex3StrictTicket(String owner) {
        this.owner = Objects.requireNonNull(owner, "owner must not be null");
    }

    String label() {
        return owner.toUpperCase() + "-01";
    }
}

record Ex3Seat(String row, int number) {
    Ex3Seat {                             // compact constructor (lesson 11)
        Objects.requireNonNull(row, "row must not be null");
    }
}

public class Ex3FailFast {
    static final Map<String, List<String>> TAGS = Map.of("java", List.of("jvm", "oop"));

    static List<String> tagsOrNull(String topic) {
        return TAGS.get(topic);                          // null when absent
    }

    static List<String> tags(String topic) {
        return TAGS.getOrDefault(topic, List.of());      // never null
    }

    public static void main(String[] args) {
        Ex3LazyTicket lazy = new Ex3LazyTicket(null);    // no complaint here...
        System.out.println("lazy ticket created");
        try {
            System.out.println(lazy.label());            // ...the NPE comes later
        } catch (NullPointerException e) {
            System.out.println("lazy.label() -> " + e.getMessage());
        }

        try {
            new Ex3StrictTicket(null);
        } catch (NullPointerException e) {
            System.out.println("new Ex3StrictTicket(null) -> " + e.getMessage());
        }
        try {
            new Ex3Seat(null, 7);
        } catch (NullPointerException e) {
            System.out.println("new Ex3Seat(null, 7) -> " + e.getMessage());
        }
        System.out.println(new Ex3Seat("F", 7));

        System.out.println("tags(\"java\") = " + tags("java") + ", tags(\"rust\") = " + tags("rust"));
        for (String t : tags("rust")) {
            System.out.println("never printed: " + t);
        }
        System.out.println("loop over tags(\"rust\") ran 0 times");
        try {
            for (String t : tagsOrNull("rust")) {
                System.out.println("never printed: " + t);
            }
        } catch (NullPointerException e) {
            System.out.println("loop over tagsOrNull(\"rust\") -> " + e.getMessage());
        }
    }
}
