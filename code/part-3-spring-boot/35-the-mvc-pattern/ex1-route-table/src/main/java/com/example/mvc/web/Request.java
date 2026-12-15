package com.example.mvc.web;

import com.example.mvc.view.Json;

import java.util.Map;

/**
 * What a controller gets to see of a request: no HttpExchange, no streams, just values.
 * Because it is a plain record, a test can build one with new Request(...) (exercise 4).
 */
public record Request(String method, String path, Map<String, String> pathVariables,
                      String contentType, String body) {

    /** A path variable such as {id}, converted to a long; not a number gives a 400. */
    public long pathLong(String name) {
        String text = pathVariables.get(name);
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new BadRequestException("invalid " + name + ": " + text);
        }
    }

    /** The body as a flat JSON object; wrong Content-Type or bad JSON gives a 400. */
    public Map<String, Object> jsonBody() {
        if (contentType == null || !contentType.startsWith("application/json")) {
            throw new BadRequestException("Content-Type must be application/json");
        }
        try {
            return Json.parseObject(body);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
    }
}
