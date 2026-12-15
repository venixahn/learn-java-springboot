package com.example.plainweb;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/** Three ways a hand-written handler goes wrong, and one guarded handler. */
public class FailingServer {

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // 1. An exception escapes the handler: nobody turns it into a response.
        server.createContext("/throws", exchange -> {
            throw new IllegalStateException("bug in the handler");
        });

        // 2. The handler returns without sending anything and without closing the exchange.
        server.createContext("/silent", exchange -> System.out.println("/silent: returned without answering"));

        // 3. A 204 with a response length of 0 instead of -1.
        server.createContext("/wrong-length", exchange -> {
            exchange.sendResponseHeaders(204, 0);
            exchange.close();
        });

        // 4. The same bug as 1, but behind a guard that answers 500.
        server.createContext("/guarded", guarded(exchange -> {
            throw new IllegalStateException("bug in the handler");
        }));

        server.start();
        System.out.println("listening on http://localhost:8080");
    }

    /** Wraps a handler: any RuntimeException becomes a 500 response. */
    static HttpHandler guarded(HttpHandler inner) {
        return exchange -> {
            try (exchange) {              // closed after the catch below has answered
                try {
                    inner.handle(exchange);
                } catch (RuntimeException e) {
                    System.out.println("guard caught: " + e);
                    byte[] body = "{\"error\":\"internal server error\"}".getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(500, body.length);
                    try (OutputStream out = exchange.getResponseBody()) {
                        out.write(body);
                    }
                }
            }
        };
    }
}
