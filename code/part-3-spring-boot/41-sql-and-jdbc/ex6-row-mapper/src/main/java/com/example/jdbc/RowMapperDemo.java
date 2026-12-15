package com.example.jdbc;

import java.util.List;

public class RowMapperDemo {

    record Book(long id, String title, String author, int year) {}

    record TitleAndYear(String title, int year) {}

    // written once, reused by every query that returns whole books
    static final RowMapper<Book> BOOK = rs -> new Book(
            rs.getLong("id"), rs.getString("title"),
            rs.getString("author"), rs.getInt("published_year"));

    public static void main(String[] args) {
        MiniJdbc db = new MiniJdbc("jdbc:h2:mem:mapper;DB_CLOSE_DELAY=-1");

        db.update("""
                CREATE TABLE book (
                    id BIGINT PRIMARY KEY, title VARCHAR(200) NOT NULL,
                    author VARCHAR(100) NOT NULL, published_year INT NOT NULL)""");
        int rows = db.update("INSERT INTO book VALUES (?, ?, ?, ?), (?, ?, ?, ?), (?, ?, ?, ?)",
                1, "Effective Java", "Joshua Bloch", 2018,
                2, "Clean Code", "Robert C. Martin", 2008,
                3, "Head First Design Patterns", "Eric Freeman", 2004);
        System.out.println("inserted: " + rows);

        List<Book> all = db.query("SELECT * FROM book ORDER BY id", BOOK);
        all.forEach(System.out::println);

        List<Book> old = db.query("SELECT * FROM book WHERE published_year < ? ORDER BY title", BOOK, 2010);
        System.out.println("before 2010: " + old.stream().map(Book::title).toList());

        List<TitleAndYear> pairs = db.query(
                "SELECT title, published_year FROM book WHERE author LIKE ?",
                rs -> new TitleAndYear(rs.getString("title"), rs.getInt("published_year")),
                "%Martin%");
        System.out.println("by a Martin: " + pairs);

        List<Long> counts = db.query("SELECT COUNT(*) FROM book", rs -> rs.getLong(1));
        System.out.println("count: " + counts.getFirst());

        try {
            db.query("SELECT * FROM books", BOOK);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
            System.out.println("  cause: " + e.getCause().getMessage().lines().findFirst().orElseThrow());
        }
    }
}
