package com.example.bookshelf.web;

// What a client may send for POST and PUT /books: no id, because the server assigns it.
// A DTO (data transfer object): a plain carrier for data crossing the HTTP boundary.
public record BookRequest(String title, String author, int year) {
}
