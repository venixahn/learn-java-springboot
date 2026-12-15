package com.example.docker;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

// GET /health answers 200 UP until someone sends POST /break; then 503 DOWN.
// The same contract as Actuator's /actuator/health (lesson 45), by hand.
public class HealthApp {

    private static volatile boolean healthy = true;

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/health", exchange ->
                send(exchange, healthy ? 200 : 503, healthy ? "UP" : "DOWN"));
        server.createContext("/break", exchange -> {
            healthy = false;
            System.out.println("health switched to DOWN");
            send(exchange, 200, "broken");
        });
        server.start();
        System.out.println("listening on port 8080");
    }

    private static void send(HttpExchange exchange, int status, String text) throws IOException {
        byte[] body = (text + "\n").getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
