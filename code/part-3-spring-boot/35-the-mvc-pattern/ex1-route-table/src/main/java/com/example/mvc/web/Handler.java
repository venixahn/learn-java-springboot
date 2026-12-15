package com.example.mvc.web;

/** One controller method: takes the request, returns a result. Fits books::list and friends. */
@FunctionalInterface
public interface Handler {
    Result handle(Request request);
}
