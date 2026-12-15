package com.example.plainweb;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Starts the same slow server twice and sends it three requests at once:
 * first with HttpServer's default executor, then with one virtual thread per request.
 */
public class ExecutorDemo {

    public static void main(String[] args) throws Exception {
        run("default executor", null);
        try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
            run("virtual threads", virtual);
        }
    }

    private static void run(String label, ExecutorService executor) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/slow", exchange -> {
            String thread = Thread.currentThread().toString();
            sleep(1000);                                 // pretend to call a slow database
            byte[] body = thread.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.setExecutor(executor);                    // null = the default
        server.start();

        System.out.println("== " + label);
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:8080/slow")).build();
            long start = System.nanoTime();
            List<CompletableFuture<HttpResponse<String>>> calls = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                calls.add(client.sendAsync(request, HttpResponse.BodyHandlers.ofString()));
            }
            for (var call : calls) {
                System.out.println("  handled by " + call.join().body());
            }
            System.out.printf("  3 requests took %.1f s%n", (System.nanoTime() - start) / 1e9);
        }
        server.stop(0);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
