package com.example.mvc;

import com.example.mvc.controller.AuthorController;
import com.example.mvc.controller.BookController;
import com.example.mvc.model.BookStore;
import com.example.mvc.view.HtmlView;
import com.example.mvc.view.JsonView;
import com.example.mvc.web.FrontController;
import com.example.mvc.web.Router;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.Executors;

/** The composition root (lesson 34): creates every object and wires them by their constructors. */
public class MvcBookshelfApp {

    public static void main(String[] args) throws IOException {
        BookStore store = new BookStore();                        // model
        BookController books = new BookController(store);         // controller, gets the model
        AuthorController authors = new AuthorController(store);   // NEW: a second controller, same model

        Router router = new Router()                              // the route table
                .get("/books", books::list)
                .post("/books", books::create)
                .get("/books/{id}", books::get)
                .put("/books/{id}", books::update)
                .delete("/books/{id}", books::delete)
                .get("/authors/{author}/books", authors::booksBy);   // NEW: one more row

        FrontController front = new FrontController(router,      // views: JSON is the default
                List.of(new JsonView(), new HtmlView()));

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", front);                         // every request, one handler
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();

        System.out.println("Routes:");
        router.routes().forEach(r -> System.out.printf("  %-6s %s%n", r.method(), r.pattern()));
        System.out.println("MVC bookshelf on http://localhost:8080/books (Ctrl+C to stop)");
    }
}
