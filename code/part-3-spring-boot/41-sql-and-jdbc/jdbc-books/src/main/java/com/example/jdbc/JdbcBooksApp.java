package com.example.jdbc;

import java.sql.SQLException;
import java.util.List;

public class JdbcBooksApp {

    // mem: the database lives in this JVM's memory only.
    // DB_CLOSE_DELAY=-1 keeps it alive between connections (otherwise it vanishes
    // when the last connection closes, and BookDao opens a new connection per method).
    private static final String URL = "jdbc:h2:mem:books;DB_CLOSE_DELAY=-1";

    public static void main(String[] args) throws SQLException {
        BookDao dao = new BookDao(URL);
        dao.createTable();

        System.out.println("-- insert the seed books");
        for (Book book : List.of(
                new Book(null, "Effective Java", "Joshua Bloch", 2018),
                new Book(null, "Clean Code", "Robert C. Martin", 2008),
                new Book(null, "Head First Design Patterns", "Eric Freeman", 2004))) {
            System.out.println("inserted " + dao.insert(book));
        }

        System.out.println("-- findAll");
        dao.findAll().forEach(System.out::println);

        System.out.println("-- findById");
        System.out.println("2  -> " + dao.findById(2));
        System.out.println("99 -> " + dao.findById(99));

        System.out.println("-- published since 2005, newest first");
        dao.findPublishedSince(2005).forEach(System.out::println);

        System.out.println("-- update and delete");
        Book refactoring = dao.insert(new Book(null, "Refactoring", "Martin Fowler", 1999));
        System.out.println("inserted " + refactoring);
        System.out.println("update id " + refactoring.id() + ": " + dao.update(new Book(refactoring.id(), "Refactoring (2nd ed.)", "Martin Fowler", 2018)));
        System.out.println("update id 99: " + dao.update(new Book(99L, "Ghost", "Nobody", 2000)));
        System.out.println("delete id 3: " + dao.deleteById(3));
        System.out.println("delete id 3 again: " + dao.deleteById(3));
        dao.findAll().forEach(System.out::println);

        System.out.println("-- insertAll in one transaction, the 2nd book has no author");
        try {
            dao.insertAll(List.of(
                    new Book(null, "The Pragmatic Programmer", "Andrew Hunt", 2019),
                    new Book(null, "Anonymous Notes", null, 2020)));
        } catch (SQLException e) {
            System.out.println("failed: " + e.getMessage());
        }
        System.out.println("rows after rollback: " + dao.count());
    }
}
