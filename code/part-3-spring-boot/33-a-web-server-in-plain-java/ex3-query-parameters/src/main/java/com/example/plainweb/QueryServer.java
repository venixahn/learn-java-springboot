package com.example.plainweb;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GET /search?author=...&after=... filters three books. The query string is parsed by hand. */
public class QueryServer {

    record Book(String title, String author, int year) {
    }

    private static final List<Book> BOOKS = List.of(
            new Book("Effective Java", "Joshua Bloch", 2018),
            new Book("Clean Code", "Robert C. Martin", 2008),
            new Book("Head First Design Patterns", "Eric Freeman", 2004));

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/search", QueryServer::search);
        server.start();
        System.out.println("listening on http://localhost:8080/search");
    }

    private static void search(HttpExchange exchange) throws IOException {
        String rawQuery = exchange.getRequestURI().getRawQuery();   // still %-encoded, may be null
        Map<String, String> params = parseQuery(rawQuery);

        StringBuilder out = new StringBuilder("params: " + params + "\n");
        String author = params.get("author");
        String after = params.get("after");
        int status = 200;
        try {
            int afterYear = after == null ? Integer.MIN_VALUE : Integer.parseInt(after);
            BOOKS.stream()
                 .filter(b -> author == null || b.author().equalsIgnoreCase(author))
                 .filter(b -> b.year() > afterYear)
                 .forEach(b -> out.append("  ").append(b).append('\n'));
        } catch (NumberFormatException e) {
            status = 400;
            out.append("after must be a year, got: ").append(after).append('\n');
        }

        byte[] bytes = out.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(bytes);
        }
    }

    /** "a=1&b=x%20y" -> {a=1, b=x y}. A repeated name keeps its last value. */
    static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> params = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isEmpty()) {
            return params;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            String name = eq < 0 ? pair : pair.substring(0, eq);
            String value = eq < 0 ? "" : pair.substring(eq + 1);
            params.put(decode(name), decode(value));
        }
        return params;
    }

    /** %20 and + both become a space; %E4%B8%AD becomes 中. */
    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }
}
