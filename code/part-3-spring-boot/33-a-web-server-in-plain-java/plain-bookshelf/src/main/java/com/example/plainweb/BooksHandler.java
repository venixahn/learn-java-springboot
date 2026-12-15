package com.example.plainweb;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Handles every request whose path starts with /books.
 * Everything a framework would do for us is done here by hand:
 * routing, path ids, reading the body, JSON, status codes and headers.
 */
public class BooksHandler implements HttpHandler {

    private final BookStore store;

    public BooksHandler(BookStore store) {
        this.store = store;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {                       // always close the exchange, even after an exception
            try {
                route(exchange);
            } catch (BadRequestException e) {
                sendJson(exchange, 400, Json.error(e.getMessage()));
            } catch (RuntimeException e) {     // a bug: answer 500 instead of dropping the connection
                e.printStackTrace();
                sendJson(exchange, 500, Json.error("internal server error"));
            }
            System.out.println(exchange.getRequestMethod() + " " + exchange.getRequestURI()
                    + " -> " + exchange.getResponseCode());
        }
    }

    // ---- routing: method + path -> code ----------------------------------

    private void route(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();   // e.g. "/books/2"

        // The context matches any path that starts with "/books", even "/booksxyz".
        if (path.equals("/books") || path.equals("/books/")) {
            switch (method) {
                case "GET" -> listBooks(exchange);
                case "POST" -> createBook(exchange);
                default -> methodNotAllowed(exchange, "GET, POST");
            }
        } else if (path.startsWith("/books/") && path.indexOf('/', "/books/".length()) == -1) {
            long id = parseId(path.substring("/books/".length()));
            switch (method) {
                case "GET" -> getBook(exchange, id);
                case "PUT" -> updateBook(exchange, id);
                case "DELETE" -> deleteBook(exchange, id);
                default -> methodNotAllowed(exchange, "GET, PUT, DELETE");
            }
        } else {
            sendJson(exchange, 404, Json.error("no route for " + path));
        }
    }

    // ---- one method per endpoint ------------------------------------------

    private void listBooks(HttpExchange exchange) throws IOException {
        List<String> items = store.findAll().stream().map(Book::toJson).toList();
        sendJson(exchange, 200, Json.array(items));
    }

    private void getBook(HttpExchange exchange, long id) throws IOException {
        var book = store.findById(id);
        if (book.isPresent()) {
            sendJson(exchange, 200, book.get().toJson());
        } else {
            sendJson(exchange, 404, Json.error("book " + id + " not found"));
        }
    }

    private void createBook(HttpExchange exchange) throws IOException {
        BookInput input = BookInput.from(readJsonBody(exchange));
        Book book = store.add(input.title(), input.author(), input.year());
        exchange.getResponseHeaders().set("Location", "/books/" + book.id());
        sendJson(exchange, 201, book.toJson());
    }

    private void updateBook(HttpExchange exchange, long id) throws IOException {
        BookInput input = BookInput.from(readJsonBody(exchange));
        var book = store.update(id, input.title(), input.author(), input.year());
        if (book.isPresent()) {
            sendJson(exchange, 200, book.get().toJson());
        } else {
            sendJson(exchange, 404, Json.error("book " + id + " not found"));
        }
    }

    private void deleteBook(HttpExchange exchange, long id) throws IOException {
        if (store.delete(id)) {
            exchange.sendResponseHeaders(204, -1);         // -1 = no body at all
        } else {
            sendJson(exchange, 404, Json.error("book " + id + " not found"));
        }
    }

    private void methodNotAllowed(HttpExchange exchange, String allowed) throws IOException {
        exchange.getResponseHeaders().set("Allow", allowed);
        sendJson(exchange, 405, Json.error("method " + exchange.getRequestMethod() + " not allowed"));
    }

    // ---- request helpers -----------------------------------------------------

    private static long parseId(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new BadRequestException("invalid id: " + text);
        }
    }

    private static Map<String, Object> readJsonBody(HttpExchange exchange) throws IOException {
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.startsWith("application/json")) {
            throw new BadRequestException("Content-Type must be application/json");
        }
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        try {
            return Json.parseObject(body);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
    }

    // ---- response helper -----------------------------------------------------

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);  // status line + headers go out now
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(bytes);
        }
    }

    // ---- small types used above ----------------------------------------------

    /** The fields a client sends for POST and PUT, checked by hand. */
    record BookInput(String title, String author, int year) {

        static BookInput from(Map<String, Object> json) {
            String title = requireText(json, "title");
            String author = requireText(json, "author");
            if (!(json.get("year") instanceof Long year)) {
                throw new BadRequestException("year must be a number");
            }
            if (year < 0 || year > 9999) {
                throw new BadRequestException("year must be between 0 and 9999");
            }
            return new BookInput(title, author, year.intValue());
        }

        private static String requireText(Map<String, Object> json, String field) {
            if (json.get(field) instanceof String s && !s.isBlank()) {
                return s;
            }
            throw new BadRequestException(field + " must be a non-empty string");
        }
    }

    /** Thrown anywhere during routing; handle() turns it into a 400 response. */
    static class BadRequestException extends RuntimeException {
        BadRequestException(String message) {
            super(message);
        }
    }
}
