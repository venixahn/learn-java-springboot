package com.example.mvc.web;

import com.example.mvc.model.ErrorMessage;

import java.util.Map;

/**
 * What a controller hands back: a status, the model to show, and extra headers.
 * It says nothing about JSON or HTML; the front controller picks a view for that.
 */
public record Result(int status, Object model, Map<String, String> headers) {

    public static Result ok(Object model) {
        return new Result(200, model, Map.of());
    }

    public static Result created(Object model, String location) {
        return new Result(201, model, Map.of("Location", location));
    }

    public static Result noContent() {
        return new Result(204, null, Map.of());
    }

    public static Result error(int status, String message) {
        return new Result(status, new ErrorMessage(message), Map.of());
    }
}
