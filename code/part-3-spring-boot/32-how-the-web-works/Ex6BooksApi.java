import java.util.List;

/**
 * The /books REST API from the notes, written down as a table of endpoints,
 * plus a matcher that decides what a server should answer to a request line:
 * the endpoint that handles it, 404 (no such resource) or 405 (resource exists,
 * method not supported). Lesson 33 builds a real server for this table.
 * No server needed.
 */
public class Ex6BooksApi {

    record Endpoint(String method, String pathPattern, String meaning, String success) {}

    static final List<Endpoint> API = List.of(
            new Endpoint("GET", "/books", "list all books", "200 OK + JSON array"),
            new Endpoint("GET", "/books/{id}", "one book", "200 OK + JSON object"),
            new Endpoint("POST", "/books", "create a book", "201 Created + Location"),
            new Endpoint("PUT", "/books/{id}", "replace a book", "200 OK + JSON object"),
            new Endpoint("DELETE", "/books/{id}", "delete a book", "204 No Content"));

    // "/books/2" matches "/books/{id}" when the last segment is a number.
    static boolean pathMatches(String pattern, String path) {
        String[] p = pattern.split("/");
        String[] a = path.split("/");
        if (p.length != a.length) return false;
        for (int i = 0; i < p.length; i++) {
            if (p[i].equals("{id}")) {
                if (!a[i].matches("\\d+")) return false;
            } else if (!p[i].equals(a[i])) {
                return false;
            }
        }
        return true;
    }

    static String answer(String method, String path) {
        boolean pathKnown = false;
        for (Endpoint e : API) {
            if (pathMatches(e.pathPattern(), path)) {
                pathKnown = true;
                if (e.method().equals(method)) {
                    return e.meaning() + " -> " + e.success();
                }
            }
        }
        return pathKnown ? "405 Method Not Allowed" : "404 Not Found";
    }

    public static void main(String[] args) {
        System.out.println("The /books API:");
        for (Endpoint e : API) {
            System.out.printf("  %-6s %-12s %-15s %s%n", e.method(), e.pathPattern(), e.meaning(), e.success());
        }

        String[][] requests = {
                {"GET", "/books"},
                {"GET", "/books/2"},
                {"POST", "/books"},
                {"PUT", "/books/2"},
                {"DELETE", "/books/3"},
                {"DELETE", "/books"},
                {"POST", "/books/2"},
                {"GET", "/books/abc"},
                {"GET", "/authors"},
        };
        System.out.println("Requests:");
        for (String[] r : requests) {
            System.out.printf("  %-6s %-11s => %s%n", r[0], r[1], answer(r[0], r[1]));
        }
    }
}
