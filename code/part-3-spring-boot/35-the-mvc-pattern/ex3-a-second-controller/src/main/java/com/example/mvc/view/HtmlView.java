package com.example.mvc.view;

import com.example.mvc.model.Book;
import com.example.mvc.model.ErrorMessage;

import java.util.List;

/** The same model as an HTML page, for a browser. */
public class HtmlView implements View {

    @Override
    public String mediaType() {
        return "text/html";
    }

    @Override
    public String render(Object model) {
        return switch (model) {
            case Book b -> page(b.title(),
                    "<p>by " + escape(b.author()) + ", " + b.year() + "</p>\n"
                    + "<p><a href=\"/books\">all books</a></p>");
            case List<?> list -> page("Books", table(list));
            case ErrorMessage e -> page("Error", "<p>" + escape(e.error()) + "</p>");
            default -> throw new IllegalArgumentException("HtmlView can't show " + model.getClass());
        };
    }

    private static String table(List<?> books) {
        StringBuilder sb = new StringBuilder("<table>\n<tr><th>Title</th><th>Author</th><th>Year</th></tr>\n");
        for (Object o : books) {
            Book b = (Book) o;
            sb.append("<tr><td><a href=\"/books/").append(b.id()).append("\">")
              .append(escape(b.title())).append("</a></td><td>")
              .append(escape(b.author())).append("</td><td>")
              .append(b.year()).append("</td></tr>\n");
        }
        return sb.append("</table>").toString();
    }

    private static String page(String title, String body) {
        return "<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><title>" + escape(title)
                + "</title></head>\n<body>\n<h1>" + escape(title) + "</h1>\n" + body + "\n</body></html>\n";
    }

    /** Text into HTML: without this, a title containing < would be read as a tag. */
    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
