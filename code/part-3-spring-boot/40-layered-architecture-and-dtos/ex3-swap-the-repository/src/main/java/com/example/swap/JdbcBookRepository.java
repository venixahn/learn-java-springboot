package com.example.swap;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

// The same contract, kept in an H2 database with plain JDBC (lesson 41).
// The column is published_year because YEAR is a reserved word in H2.
@Repository
@Profile("jdbc")
public class JdbcBookRepository implements BookRepository {

	// DB_CLOSE_DELAY=-1 keeps the in-memory database alive between connections.
	private static final String URL = "jdbc:h2:mem:shelf;DB_CLOSE_DELAY=-1";

	public JdbcBookRepository() throws SQLException {
		try (Connection c = DriverManager.getConnection(URL);
				Statement s = c.createStatement()) {
			s.execute("""
					CREATE TABLE book (
					  id BIGINT AUTO_INCREMENT PRIMARY KEY,
					  title VARCHAR(200) NOT NULL,
					  author VARCHAR(200) NOT NULL,
					  published_year INT NOT NULL)""");
		}
	}

	@Override
	public List<Book> findAll() {
		String sql = "SELECT id, title, author, published_year FROM book ORDER BY id";
		System.out.println("  [jdbc] " + sql);
		try (Connection c = DriverManager.getConnection(URL);
				PreparedStatement ps = c.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {
			List<Book> books = new ArrayList<>();
			while (rs.next()) {
				books.add(new Book(rs.getLong("id"), rs.getString("title"),
						rs.getString("author"), rs.getInt("published_year")));
			}
			return books;
		} catch (SQLException e) {
			throw new IllegalStateException(e);
		}
	}

	@Override
	public Book save(Book book) {
		String sql = "INSERT INTO book (title, author, published_year) VALUES (?, ?, ?)";
		System.out.println("  [jdbc] " + sql);
		try (Connection c = DriverManager.getConnection(URL);
				PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			ps.setString(1, book.title());
			ps.setString(2, book.author());
			ps.setInt(3, book.year());
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				keys.next();
				return new Book(keys.getLong(1), book.title(), book.author(), book.year());
			}
		} catch (SQLException e) {
			throw new IllegalStateException(e);
		}
	}

}
