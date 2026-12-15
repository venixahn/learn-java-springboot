package com.example.mvc.web;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/** The route table, tested on its own with dummy handlers. */
class RouterTest {

    private final Router router = new Router()
            .get("/books", r -> Result.ok("list"))
            .post("/books", r -> Result.ok("create"))
            .get("/books/{id}", r -> Result.ok("get"))
            .delete("/books/{id}", r -> Result.ok("delete"));

    @Test
    void findsTheHandlerAndThePathVariable() {
        var found = assertInstanceOf(Router.Found.class, router.find("GET", "/books/42"));

        assertEquals(Map.of("id", "42"), found.pathVariables());
        assertEquals("get", found.handler().handle(null).model());
    }

    @Test
    void knownPathWithAnotherMethodIs405() {
        var m = assertInstanceOf(Router.MethodNotAllowed.class, router.find("PUT", "/books"));

        assertEquals(Set.of("GET", "POST"), m.allowed());
    }

    @Test
    void unknownPathIs404() {
        assertInstanceOf(Router.NotFound.class, router.find("GET", "/books/1/reviews"));
    }
}
