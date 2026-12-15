package com.example.mvc.view;

import com.example.mvc.model.Book;
import com.example.mvc.model.ErrorMessage;

import java.util.List;
import java.util.stream.Collectors;

/** The model as JSON, built by hand (the code that was Book.toJson() in lesson 33). */
public class JsonView implements View {

    @Override
    public String mediaType() {
        return "application/json";
    }

    @Override
    public String render(Object model) {
        return switch (model) {
            case Book b -> "{\"id\":" + b.id()
                    + ",\"title\":" + Json.quote(b.title())
                    + ",\"author\":" + Json.quote(b.author())
                    + ",\"year\":" + b.year() + "}";
            case List<?> list -> list.stream()
                    .map(this::render)
                    .collect(Collectors.joining(",", "[", "]"));
            case ErrorMessage e -> "{\"error\":" + Json.quote(e.error()) + "}";
            default -> throw new IllegalArgumentException("JsonView can't show " + model.getClass());
        };
    }
}
