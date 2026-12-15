package com.example.mvc.controller;

import com.example.mvc.model.Book;
import com.example.mvc.model.BookStore;
import com.example.mvc.web.BadRequestException;
import com.example.mvc.web.Request;
import com.example.mvc.web.Result;

import java.util.Map;

/**
 * The controller: one small method per endpoint. Each one reads the request,
 * asks the model, and returns a Result. It never touches HttpExchange, never
 * writes JSON or HTML, and never matches a path; the front controller does that.
 */
public class BookController {

    private final BookStore store;

    public BookController(BookStore store) {          // the model is injected (lesson 34)
        this.store = store;
    }

    public Result list(Request request) {
        return Result.ok(store.findAll());
    }

    public Result get(Request request) {
        long id = request.pathLong("id");
        return store.findById(id)
                .map(Result::ok)
                .orElseGet(() -> notFound(id));
    }

    public Result create(Request request) {
        BookInput input = BookInput.from(request.jsonBody());
        Book book = store.add(input.title(), input.author(), input.year());
        return Result.created(book, "/books/" + book.id());
    }

    public Result update(Request request) {
        long id = request.pathLong("id");
        BookInput input = BookInput.from(request.jsonBody());
        return store.update(id, input.title(), input.author(), input.year())
                .map(Result::ok)
                .orElseGet(() -> notFound(id));
    }

    public Result delete(Request request) {
        long id = request.pathLong("id");
        return store.delete(id) ? Result.noContent() : notFound(id);
    }

    private static Result notFound(long id) {
        return Result.error(404, "book " + id + " not found");
    }

    /** The fields a client sends for POST and PUT, checked by hand (same as lesson 33). */
    record BookInput(String title, String author, int year) {

        static BookInput from(Map<String, Object> json) {
            String title = requireText(json, "title");
            String author = requireText(json, "author");
            if (!(json.get("year") instanceof Long year)) {
                throw new BadRequestException("year must be a number");
            }
            if (year < 0 || year > 9999) {
                throw new BadRequestException("year must be between 0 and 9999");
            }
            return new BookInput(title, author, year.intValue());
        }

        private static String requireText(Map<String, Object> json, String field) {
            if (json.get(field) instanceof String s && !s.isBlank()) {
                return s;
            }
            throw new BadRequestException(field + " must be a non-empty string");
        }
    }
}
