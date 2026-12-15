package com.example.plainweb;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.function.UnaryOperator;

/** The same data as JSON twice: /naive glues strings together, /escaped escapes them. */
public class JsonEscapingServer {

    record Book(String title, String author, String note) {
    }

    private static final Book[] BOOKS = {
            new Book("红楼梦", "曹雪芹", "a classic"),
            new Book("The \"C\" Book", "Mike Banahan", "files in C:\\books\nsecond line"),
    };

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/naive", exchange -> send(exchange, toJson(s -> "\"" + s + "\"")));
        server.createContext("/escaped", exchange -> send(exchange, toJson(JsonEscapingServer::quote)));
        server.start();
        System.out.println("listening on http://localhost:8080/naive and /escaped");
    }

    /** Builds the array; the only difference between the endpoints is how a string is written. */
    private static String toJson(UnaryOperator<String> str) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < BOOKS.length; i++) {
            Book b = BOOKS[i];
            if (i > 0) sb.append(',');
            sb.append("{\"title\":").append(str.apply(b.title()))
              .append(",\"author\":").append(str.apply(b.author()))
              .append(",\"note\":").append(str.apply(b.note())).append('}');
        }
        return sb.append(']').toString();
    }

    /** Quotes and escapes: " becomes \", \ becomes \\, a newline becomes \n. */
    static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append('"').toString();
    }

    private static void send(HttpExchange exchange, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);   // each Chinese character is 3 bytes in UTF-8
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(bytes);
        }
        System.out.println(exchange.getRequestURI() + ": " + json.length() + " chars, " + bytes.length + " bytes");
    }
}
