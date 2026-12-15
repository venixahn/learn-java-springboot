import java.util.List;

/**
 * JSON is just text with six kinds of value. This program builds JSON strings
 * by hand for the seed books, including the escaping a real library would do.
 * No server needed.
 */
public class Ex4JsonByHand {

    record Book(long id, String title, String author, int year) {}

    // Minimal string escaping: quote, backslash, and the common control characters.
    static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        return sb.append('"').toString();
    }

    static String toJson(Book b) {
        return "{\"id\":" + b.id()
                + ",\"title\":" + quote(b.title())
                + ",\"author\":" + quote(b.author())
                + ",\"year\":" + b.year() + "}";
    }

    static String toJson(List<Book> books) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < books.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(toJson(books.get(i)));
        }
        return sb.append(']').toString();
    }

    public static void main(String[] args) {
        List<Book> books = List.of(
                new Book(1, "Effective Java", "Joshua Bloch", 2018),
                new Book(2, "Clean Code", "Robert C. Martin", 2008),
                new Book(3, "Head First Design Patterns", "Eric Freeman", 2004));

        System.out.println("one object:");
        System.out.println(toJson(books.get(0)));
        System.out.println("an array of objects:");
        System.out.println(toJson(books));

        System.out.println("escaping:");
        System.out.println(quote("The \"Gang of Four\" book"));
        System.out.println(quote("C:\\books\\new"));
        System.out.println(quote("line one\nline two"));
        System.out.println(quote("中文"));

        System.out.println("all six value types in one object:");
        System.out.println("{\"string\":\"Clean Code\",\"number\":2008,\"decimal\":4.5,"
                + "\"boolean\":true,\"nothing\":null,\"array\":[1,2,3],\"object\":{\"id\":2}}");

        System.out.println("what toString() gives instead (not JSON):");
        System.out.println(books.get(0));
    }
}
