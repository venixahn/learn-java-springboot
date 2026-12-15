package com.example.plainweb;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/** The smallest useful HttpServer: one context, one handler written as a lambda. */
public class HelloServer {

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/hello", exchange -> {
            String path = exchange.getRequestURI().getPath();
            System.out.println("handling " + path + " on thread " + Thread.currentThread().getName());

            byte[] body = ("Hello from HttpServer! You asked for " + path + "\n")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });

        server.start();
        System.out.println("listening on http://localhost:8080/hello");
    }
}
