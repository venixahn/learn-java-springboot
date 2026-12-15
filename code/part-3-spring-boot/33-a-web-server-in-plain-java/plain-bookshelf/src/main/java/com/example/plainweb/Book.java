package com.example.plainweb;

/** One book on the shelf. */
public record Book(long id, String title, String author, int year) {

    /** Builds the JSON text by hand: every field, every quote, every comma. */
    public String toJson() {
        return "{\"id\":" + id
                + ",\"title\":" + Json.quote(title)
                + ",\"author\":" + Json.quote(author)
                + ",\"year\":" + year + "}";
    }
}
