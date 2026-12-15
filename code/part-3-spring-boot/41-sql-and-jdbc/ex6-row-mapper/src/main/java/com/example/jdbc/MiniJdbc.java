package com.example.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * The connection / statement / parameters / loop / close code, written once.
 * Callers pass only the SQL, the parameter values, and how to map one row.
 */
public class MiniJdbc {

    private final String url;

    public MiniJdbc(String url) {
        this.url = url;
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection con = DriverManager.getConnection(url);
             PreparedStatement ps = prepare(con, sql, params);
             ResultSet rs = ps.executeQuery()) {
            List<T> results = new ArrayList<>();
            while (rs.next()) {
                results.add(mapper.mapRow(rs));
            }
            return results;
        } catch (SQLException e) {
            // checked SQLException turned into an unchecked one, as Spring's JdbcTemplate does
            throw new IllegalStateException("query failed: " + sql, e);
        }
    }

    public int update(String sql, Object... params) {
        try (Connection con = DriverManager.getConnection(url);
             PreparedStatement ps = prepare(con, sql, params)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("update failed: " + sql, e);
        }
    }

    private static PreparedStatement prepare(Connection con, String sql, Object... params)
            throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);     // parameters are numbered from 1
        }
        return ps;
    }
}
