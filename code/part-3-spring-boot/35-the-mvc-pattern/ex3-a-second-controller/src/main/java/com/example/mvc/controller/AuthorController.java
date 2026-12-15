package com.example.mvc.controller;

import com.example.mvc.model.Book;
import com.example.mvc.model.BookStore;
import com.example.mvc.web.Request;
import com.example.mvc.web.Result;

import java.util.List;

/** A second controller. It shares the model with BookController and reuses both views. */
public class AuthorController {

    private final BookStore store;

    public AuthorController(BookStore store) {
        this.store = store;
    }

    /** GET /authors/{author}/books: the author's books, matched ignoring case. */
    public Result booksBy(Request request) {
        String author = request.pathVariables().get("author");
        List<Book> books = store.findAll().stream()
                .filter(b -> b.author().equalsIgnoreCase(author))
                .toList();
        if (books.isEmpty()) {
            return Result.error(404, "no books by " + author);
        }
        return Result.ok(books);
    }
}
