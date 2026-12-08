// Full example: a small library with repository-style lookups that return
// Optional, fields that stay plain (nullable) and are wrapped only on the way
// out, chains of map/flatMap, and Optional.stream to skip missing ids.
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

record Member(int id, String name, String email) {      // email may be null
    Member {
        Objects.requireNonNull(name, "name must not be null");
    }

    Optional<String> contactEmail() {
        return Optional.ofNullable(email);
    }
}

record Book(int id, String title, Integer borrowerId) { // borrowerId: null when on the shelf
    Book {
        Objects.requireNonNull(title, "title must not be null");
    }

    Optional<Integer> borrower() {
        return Optional.ofNullable(borrowerId);
    }
}

class Library {
    private final Map<Integer, Book> books = new HashMap<>();
    private final Map<Integer, Member> members = new HashMap<>();

    void add(Book b) {
        books.put(b.id(), b);
    }

    void add(Member m) {
        members.put(m.id(), m);
    }

    Optional<Book> findBook(int id) {
        return Optional.ofNullable(books.get(id));
    }

    Optional<Member> findMember(int id) {
        return Optional.ofNullable(members.get(id));
    }

    Optional<Member> borrowerOf(int bookId) {
        return findBook(bookId)                 // Optional<Book>
                .flatMap(Book::borrower)        // Optional<Integer>
                .flatMap(this::findMember);     // Optional<Member>
    }

    List<Book> booksBorrowedBy(int memberId) {  // empty list, never null
        return books.values().stream()
                .filter(b -> Objects.equals(b.borrowerId(), memberId))
                .toList();
    }
}

public class LibraryDemo {
    public static void main(String[] args) {
        Library lib = new Library();
        lib.add(new Member(1, "Ada", "ada@example.org"));
        lib.add(new Member(2, "Linus", null));
        lib.add(new Book(10, "Dune", 1));
        lib.add(new Book(11, "Emma", 2));
        lib.add(new Book(12, "Ulysses", null));
        lib.add(new Book(13, "Hamlet", 99));    // borrower id with no member

        for (int id : List.of(10, 11, 12, 13, 14)) {
            String title = lib.findBook(id).map(Book::title).orElse("(no such book)");
            String who = lib.borrowerOf(id).map(Member::name).orElse("nobody");
            System.out.printf("%d %-15s borrowed by %s%n", id, title, who);
        }

        for (int id : List.of(10, 11, 12)) {
            lib.borrowerOf(id)
                    .flatMap(Member::contactEmail)
                    .ifPresentOrElse(
                            e -> System.out.println("remind " + e + " about book " + id),
                            () -> System.out.println("book " + id + ": no one to email"));
        }

        List<String> titles = List.of(12, 14, 10).stream()
                .map(lib::findBook)
                .flatMap(Optional::stream)
                .map(Book::title)
                .toList();
        System.out.println("titles for ids [12, 14, 10]: " + titles);
        System.out.println("borrowed by Ada: " + lib.booksBorrowedBy(1).size()
                + ", by member 7: " + lib.booksBorrowedBy(7));

        try {
            Book b = lib.findBook(14).orElseThrow(() -> new IllegalArgumentException("no book with id 14"));
            System.out.println(b);
        } catch (IllegalArgumentException e) {
            System.out.println(e);
        }
    }
}
