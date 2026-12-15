package com.example.mvc.view;

/** Turns a model into text of one media type. Knows nothing about HTTP or routing. */
public interface View {

    /** The media type this view produces, e.g. "application/json". */
    String mediaType();

    /** The model as text: a Book, a List of books, or an ErrorMessage. */
    String render(Object model);
}
