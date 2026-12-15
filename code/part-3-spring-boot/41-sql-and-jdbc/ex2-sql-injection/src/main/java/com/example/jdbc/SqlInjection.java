package com.example.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** The same search written twice: by gluing strings together, and with a PreparedStatement. */
public class SqlInjection {

    public static void main(String[] args) throws SQLException {
        try (Connection con = DriverManager.getConnection("jdbc:h2:mem:injection")) {
            try (Statement st = con.createStatement()) {
                st.execute("CREATE TABLE book (id BIGINT PRIMARY KEY, title VARCHAR(200), author VARCHAR(100))");
                st.execute("""
                        INSERT INTO book VALUES
                            (1, 'Effective Java', 'Joshua Bloch'),
                            (2, 'Clean Code', 'Robert C. Martin'),
                            (3, 'Head First Design Patterns', 'Eric Freeman')""");
                st.execute("CREATE TABLE app_user (name VARCHAR(50), password VARCHAR(50))");
                st.execute("INSERT INTO app_user VALUES ('admin', 's3cret!')");
            }

            // what a user might type into a "search by author" box
            List<String> inputs = List.of(
                    "Joshua Bloch",
                    "Tim O'Reilly",
                    "' OR '1'='1",
                    "' UNION SELECT password FROM app_user --");

            for (String input : inputs) {
                System.out.println("input: " + input);
                System.out.println("  concatenated: " + unsafeSearch(con, input));
                System.out.println("  prepared:     " + safeSearch(con, input));
            }
        }
    }

    /** DON'T: the input becomes part of the SQL text. */
    static String unsafeSearch(Connection con, String author) {
        String sql = "SELECT title FROM book WHERE author = '" + author + "'";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return titles(rs).toString();
        } catch (SQLException e) {
            return "SQLException: " + e.getMessage().lines().findFirst().orElseThrow();
        }
    }

    /** DO: the SQL text is fixed; the input is sent separately as a value. */
    static String safeSearch(Connection con, String author) {
        String sql = "SELECT title FROM book WHERE author = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, author);
            try (ResultSet rs = ps.executeQuery()) {
                return titles(rs).toString();
            }
        } catch (SQLException e) {
            return "SQLException: " + e.getMessage().lines().findFirst().orElseThrow();
        }
    }

    private static List<String> titles(ResultSet rs) throws SQLException {
        List<String> titles = new ArrayList<>();
        while (rs.next()) {
            titles.add(rs.getString(1));
        }
        return titles;
    }
}
