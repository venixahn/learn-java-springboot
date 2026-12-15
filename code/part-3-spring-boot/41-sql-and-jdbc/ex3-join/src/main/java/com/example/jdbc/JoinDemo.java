package com.example.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Authors in one table, books in another, linked by a foreign key. */
public class JoinDemo {

    public static void main(String[] args) throws SQLException {
        try (Connection con = DriverManager.getConnection("jdbc:h2:mem:join");
             Statement st = con.createStatement()) {

            st.execute("""
                    CREATE TABLE author (
                        id   BIGINT PRIMARY KEY,
                        name VARCHAR(100) NOT NULL
                    )""");
            st.execute("""
                    CREATE TABLE book (
                        id             BIGINT PRIMARY KEY,
                        title          VARCHAR(200) NOT NULL,
                        published_year INT NOT NULL,
                        author_id      BIGINT NOT NULL REFERENCES author (id)
                    )""");
            st.execute("""
                    INSERT INTO author VALUES
                        (1, 'Joshua Bloch'), (2, 'Robert C. Martin'),
                        (3, 'Eric Freeman'), (4, 'Kathy Sierra')""");
            st.execute("""
                    INSERT INTO book VALUES
                        (1, 'Effective Java', 2018, 1),
                        (2, 'Clean Code', 2008, 2),
                        (3, 'Head First Design Patterns', 2004, 3),
                        (4, 'Clean Architecture', 2017, 2)""");

            System.out.println("-- INNER JOIN: every book with its author's name");
            try (ResultSet rs = st.executeQuery("""
                    SELECT b.title, a.name
                    FROM book b JOIN author a ON b.author_id = a.id
                    ORDER BY a.name, b.title""")) {
                while (rs.next()) {
                    System.out.println(rs.getString("title") + " | " + rs.getString("name"));
                }
            }

            System.out.println("-- LEFT JOIN + GROUP BY: books per author, authors with none included");
            try (ResultSet rs = st.executeQuery("""
                    SELECT a.name, COUNT(b.id) AS books
                    FROM author a LEFT JOIN book b ON b.author_id = a.id
                    GROUP BY a.name
                    ORDER BY books DESC, a.name""")) {
                while (rs.next()) {
                    System.out.println(rs.getString("name") + " | " + rs.getInt("books"));
                }
            }

            System.out.println("-- JOIN with a parameter: books by one author");
            String sql = """
                    SELECT b.title FROM book b JOIN author a ON b.author_id = a.id
                    WHERE a.name = ? ORDER BY b.published_year""";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, "Robert C. Martin");
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        System.out.println(rs.getString(1));
                    }
                }
            }

            System.out.println("-- the foreign key protects the link");
            try {
                st.executeUpdate("INSERT INTO book VALUES (5, 'Orphan Book', 2020, 99)");
            } catch (SQLException e) {
                System.out.println(e.getMessage().lines().findFirst().orElseThrow());
            }
            try {
                st.executeUpdate("DELETE FROM author WHERE id = 2");
            } catch (SQLException e) {
                System.out.println(e.getMessage().lines().findFirst().orElseThrow());
            }
        }
    }
}
