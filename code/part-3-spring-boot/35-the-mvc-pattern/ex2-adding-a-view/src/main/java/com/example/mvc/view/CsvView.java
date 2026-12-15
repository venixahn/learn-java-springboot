package com.example.mvc.view;

import com.example.mvc.model.Book;
import com.example.mvc.model.ErrorMessage;

import java.util.List;

/** A third view, added without touching the model or any controller. */
public class CsvView implements View {

    @Override
    public String mediaType() {
        return "text/csv";
    }

    @Override
    public String render(Object model) {
        return switch (model) {
            case Book b -> "id,title,author,year\n" + row(b);
            case List<?> list -> {
                StringBuilder sb = new StringBuilder("id,title,author,year\n");
                list.forEach(o -> sb.append(row((Book) o)));
                yield sb.toString();
            }
            case ErrorMessage e -> "error\n" + cell(e.error()) + "\n";
            default -> throw new IllegalArgumentException("CsvView can't show " + model.getClass());
        };
    }

    private static String row(Book b) {
        return b.id() + "," + cell(b.title()) + "," + cell(b.author()) + "," + b.year() + "\n";
    }

    /** CSV's own escaping: a value with a comma, quote or newline goes in quotes, quotes doubled. */
    private static String cell(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
