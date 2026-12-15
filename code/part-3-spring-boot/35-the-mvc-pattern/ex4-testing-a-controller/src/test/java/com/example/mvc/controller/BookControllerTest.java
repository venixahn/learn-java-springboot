package com.example.mvc.controller;

import com.example.mvc.model.Book;
import com.example.mvc.model.BookStore;
import com.example.mvc.web.BadRequestException;
import com.example.mvc.model.ErrorMessage;
import com.example.mvc.web.Request;
import com.example.mvc.web.Result;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The controller is a plain object: no server, no port, no HTTP. Just call its methods. */
class BookControllerTest {

    private final BookController controller = new BookController(new BookStore());

    private static Request get(String path, String id) {
        return new Request("GET", path, id == null ? Map.of() : Map.of("id", id), null, null);
    }

    @Test
    void listReturnsTheThreeSeededBooks() {
        Result result = controller.list(get("/books", null));

        assertEquals(200, result.status());
        assertEquals(3, ((List<?>) result.model()).size());
    }

    @Test
    void getReturnsTheBookAsTheModel() {
        Result result = controller.get(get("/books/2", "2"));

        assertEquals(200, result.status());
        assertEquals(new Book(2, "Clean Code", "Robert C. Martin", 2008), result.model());
    }

    @Test
    void getUnknownIdIs404() {
        Result result = controller.get(get("/books/9", "9"));

        assertEquals(404, result.status());
        assertEquals(new ErrorMessage("book 9 not found"), result.model());
    }

    @Test
    void idThatIsNotANumberIsABadRequest() {
        var e = assertThrows(BadRequestException.class, () -> controller.get(get("/books/abc", "abc")));

        assertEquals("invalid id: abc", e.getMessage());
    }

    @Test
    void createAnswers201WithALocation() {
        Request request = new Request("POST", "/books", Map.of(), "application/json",
                "{\"title\":\"Dune\",\"author\":\"Frank Herbert\",\"year\":1965}");

        Result result = controller.create(request);

        assertEquals(201, result.status());
        assertEquals(new Book(4, "Dune", "Frank Herbert", 1965), result.model());
        assertEquals(Map.of("Location", "/books/4"), result.headers());
    }

    @Test
    void createNeedsJson() {
        Request request = new Request("POST", "/books", Map.of(), "text/plain", "Dune");

        var e = assertThrows(BadRequestException.class, () -> controller.create(request));

        assertEquals("Content-Type must be application/json", e.getMessage());
    }

    @Test
    void deleteThenGetIs404() {
        Request delete = new Request("DELETE", "/books/1", Map.of("id", "1"), null, null);

        Result deleted = controller.delete(delete);

        assertEquals(204, deleted.status());
        assertNull(deleted.model());
        assertEquals(404, controller.get(get("/books/1", "1")).status());
    }
}
