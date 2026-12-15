package com.example.plainweb;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/** Starts the server: one port, one context, one handler. */
public class PlainBookshelfApp {

    public static void main(String[] args) throws IOException {
        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);  // 0 = default backlog

        server.createContext("/books", new BooksHandler(new BookStore()));

        // One virtual thread per request (lesson 24); without this, one thread handles everything.
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

        server.start();   // returns at once; the server keeps running on its own thread
        System.out.println("Plain bookshelf on http://localhost:" + port + "/books (Ctrl+C to stop)");
    }
}
