package com.example.plainweb;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Answers every request with a plain-text report of what arrived. */
public class RequestInspector {

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", RequestInspector::inspect);   // "/" matches every path
        server.start();
        System.out.println("listening on http://localhost:8080/");
    }

    private static void inspect(HttpExchange exchange) throws IOException {
        URI uri = exchange.getRequestURI();
        StringBuilder report = new StringBuilder();
        report.append("method:   ").append(exchange.getRequestMethod()).append('\n');
        report.append("protocol: ").append(exchange.getProtocol()).append('\n');
        report.append("uri:      ").append(uri).append('\n');
        report.append("path:     ").append(uri.getPath()).append('\n');
        report.append("query:    ").append(uri.getRawQuery()).append('\n');
        report.append("context:  ").append(exchange.getHttpContext().getPath()).append('\n');

        report.append("headers:\n");
        // Headers is a Map<String, List<String>>; sort it so the output is stable
        Map<String, List<String>> sorted = new TreeMap<>(exchange.getRequestHeaders());
        sorted.forEach((name, values) -> report.append("  ").append(name).append(" = ").append(values).append('\n'));

        // Lookups ignore case: the stored name is "Content-type", this finds it anyway
        report.append("getFirst(\"content-type\"): ")
              .append(exchange.getRequestHeaders().getFirst("content-type")).append('\n');

        // The body is a stream of bytes; turning it into text is our job
        byte[] raw = exchange.getRequestBody().readAllBytes();
        report.append("body:     ").append(raw.length).append(" bytes: ")
              .append(new String(raw, StandardCharsets.UTF_8)).append('\n');

        byte[] out = report.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(200, out.length);
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(out);
        }
    }
}
