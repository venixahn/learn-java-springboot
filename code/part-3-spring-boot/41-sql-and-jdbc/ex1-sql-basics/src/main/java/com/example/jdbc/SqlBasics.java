package com.example.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.StringJoiner;

/** The basic SQL statements, sent one by one through a plain Statement. */
public class SqlBasics {

    public static void main(String[] args) throws SQLException {
        try (Connection con = DriverManager.getConnection("jdbc:h2:mem:basics");
             Statement st = con.createStatement()) {

            // YEAR is a reserved word in H2, so it cannot be a bare column name
            run(st, "CREATE TABLE book (id BIGINT PRIMARY KEY, title VARCHAR(200), year INT)");

            run(st, """
                    CREATE TABLE book (
                        id             BIGINT PRIMARY KEY,
                        title          VARCHAR(200) NOT NULL,
                        author         VARCHAR(100) NOT NULL,
                        published_year INT
                    )""");
            run(st, """
                    INSERT INTO book (id, title, author, published_year) VALUES
                        (1, 'Effective Java', 'Joshua Bloch', 2018),
                        (2, 'Clean Code', 'Robert C. Martin', 2008),
                        (3, 'Head First Design Patterns', 'Eric Freeman', 2004)""");
            run(st, "SELECT * FROM book");
            run(st, "SELECT title, published_year FROM book WHERE published_year < 2010 ORDER BY published_year");
            run(st, "SELECT title FROM book WHERE author LIKE '%Martin%'");
            run(st, "INSERT INTO book (id, title, author) VALUES (1, 'Duplicate', 'Someone')");
            run(st, "UPDATE book SET published_year = 2009 WHERE id = 2");
            run(st, "UPDATE book SET published_year = 2000 WHERE author = 'Nobody'");
            run(st, "DELETE FROM book WHERE published_year < 2005");
            run(st, "SELECT COUNT(*) AS books, MIN(published_year) AS oldest FROM book");
        }
    }

    /** execute() works for any statement; it returns true if the result is a ResultSet. */
    private static void run(Statement st, String sql) {
        System.out.println("> " + sql.lines().findFirst().orElseThrow().strip()
                + (sql.lines().count() > 1 ? " ..." : ""));
        try {
            if (st.execute(sql)) {
                try (ResultSet rs = st.getResultSet()) {
                    printTable(rs);
                }
            } else {
                System.out.println("  update count: " + st.getUpdateCount());
            }
        } catch (SQLException e) {
            // only the first line of H2's message; the rest repeats the SQL
            System.out.println("  SQLException (SQLState " + e.getSQLState() + "): "
                    + e.getMessage().lines().findFirst().orElseThrow());
        }
    }

    /** Prints any result: ResultSetMetaData tells us the column names and count. */
    private static void printTable(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        StringJoiner header = new StringJoiner(" | ", "  ", "");
        for (int c = 1; c <= meta.getColumnCount(); c++) {
            header.add(meta.getColumnLabel(c));
        }
        System.out.println(header);
        while (rs.next()) {
            StringJoiner row = new StringJoiner(" | ", "  ", "");
            for (int c = 1; c <= meta.getColumnCount(); c++) {
                row.add(String.valueOf(rs.getObject(c)));
            }
            System.out.println(row);
        }
    }
}
