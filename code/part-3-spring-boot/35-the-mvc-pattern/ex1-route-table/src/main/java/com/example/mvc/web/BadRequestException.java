package com.example.mvc.web;

/** Thrown by a controller (or Request) for bad input; the front controller turns it into a 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
