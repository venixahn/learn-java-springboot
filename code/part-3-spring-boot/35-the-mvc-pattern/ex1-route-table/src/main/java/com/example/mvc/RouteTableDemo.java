package com.example.mvc;

import com.example.mvc.web.BadRequestException;
import com.example.mvc.web.Request;
import com.example.mvc.web.Result;
import com.example.mvc.web.Router;

/** The route table on its own: no server, no controller, just lookups. */
public class RouteTableDemo {

    public static void main(String[] args) {
        Router router = new Router()
                .get("/books", r -> Result.ok("list all books"))
                .post("/books", r -> Result.ok("create a book"))
                .get("/books/{id}", r -> Result.ok("show book " + r.pathLong("id")))
                .put("/books/{id}", r -> Result.ok("replace book " + r.pathLong("id")))
                .delete("/books/{id}", r -> Result.ok("delete book " + r.pathLong("id")))
                .get("/books/latest", r -> Result.ok("the newest book"))   // added after {id}!
                .get("/authors/{author}/books/{year}", r -> Result.ok("books by " + r.pathVariables().get("author")
                        + " from " + r.pathVariables().get("year")));

        System.out.println("Route table:");
        router.routes().forEach(r -> System.out.printf("  %-6s %s%n", r.method(), r.pattern()));
        System.out.println();

        String[][] requests = {
                {"GET", "/books"},
                {"GET", "/books/2"},
                {"GET", "/books/2/"},
                {"DELETE", "/books/7"},
                {"GET", "/authors/Eric Freeman/books/2004"},
                {"PATCH", "/books/1"},
                {"DELETE", "/books"},
                {"GET", "/books/1/reviews"},
                {"GET", "/booksxyz"},
                {"GET", "/books/abc"},
                {"GET", "/books/latest"},
        };
        for (String[] req : requests) {
            String method = req[0];
            String path = req[1];
            String outcome = switch (router.find(method, path)) {
                case Router.Found f -> call(f, method, path);
                case Router.MethodNotAllowed m -> "405, Allow: " + String.join(", ", m.allowed());
                case Router.NotFound n -> "404";
            };
            System.out.printf("%-6s %-34s -> %s%n", method, path, outcome);
        }
    }

    private static String call(Router.Found found, String method, String path) {
        Request request = new Request(method, path, found.pathVariables(), null, null);
        try {
            return found.handler().handle(request).model() + "  " + found.pathVariables();
        } catch (BadRequestException e) {
            return "400, " + e.getMessage();
        }
    }
}
