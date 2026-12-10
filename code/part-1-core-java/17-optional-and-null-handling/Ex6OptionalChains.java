// Exercise 6: working with the value inside an Optional without unwrapping it:
// map, filter, flatMap, ifPresent, ifPresentOrElse, or, and stream.
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class Ex6OptionalChains {
    static final Map<String, String> EMAILS = Map.of(
            "ada", "Ada@Example.org",
            "linus", "linus@kernel.example");

    static Optional<String> emailOf(String user) {
        return Optional.ofNullable(EMAILS.get(user));
    }

    static Optional<String> domainOf(String email) {
        int at = email.indexOf('@');
        return at < 0 ? Optional.empty() : Optional.of(email.substring(at + 1));
    }

    public static void main(String[] args) {
        System.out.println("map:      " + emailOf("ada").map(String::toLowerCase));
        System.out.println("map:      " + emailOf("bob").map(String::toLowerCase));
        System.out.println("map->null " + emailOf("ada").map(e -> (String) null));

        System.out.println("filter:   " + emailOf("ada").filter(e -> e.endsWith(".org")));
        System.out.println("filter:   " + emailOf("linus").filter(e -> e.endsWith(".org")));

        Optional<Optional<String>> nested = emailOf("ada").map(Ex6OptionalChains::domainOf);
        Optional<String> flat = emailOf("ada").flatMap(Ex6OptionalChains::domainOf);
        System.out.println("map with an Optional-returning function:     " + nested);
        System.out.println("flatMap with an Optional-returning function: " + flat);

        emailOf("ada").ifPresent(e -> System.out.println("ifPresent: send to " + e));
        emailOf("bob").ifPresent(e -> System.out.println("never printed"));
        emailOf("bob").ifPresentOrElse(
                e -> System.out.println("send to " + e),
                () -> System.out.println("ifPresentOrElse: bob has no email"));

        Optional<String> contact = emailOf("bob").or(() -> emailOf("linus"));
        System.out.println("or:       " + contact);

        System.out.println("stream(): " + emailOf("ada").stream().toList() + " and " + emailOf("bob").stream().toList());
        List<String> found = List.of("ada", "bob", "linus", "grace").stream()
                .map(Ex6OptionalChains::emailOf)
                .flatMap(Optional::stream)
                .toList();
        System.out.println("emails of 4 users: " + found);
    }
}
