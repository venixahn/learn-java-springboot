package com.example.mvc;

import com.example.mvc.model.Book;
import com.example.mvc.model.BookStore;
import com.example.mvc.view.CsvView;
import com.example.mvc.view.HtmlView;
import com.example.mvc.view.JsonView;
import com.example.mvc.view.View;
import com.example.mvc.model.ErrorMessage;

import java.util.List;

/** One model, three views. Each view escapes the text in its own format's way. */
public class ViewsDemo {

    public static void main(String[] args) {
        BookStore store = new BookStore();
        Book tricky = store.add("Generics <T> & \"You\"", "Lee, Ann", 2024);
        List<Book> model = List.of(store.findById(2).orElseThrow(), tricky);

        List<View> views = List.of(new JsonView(), new HtmlView(), new CsvView());
        for (View view : views) {
            System.out.println("== " + view.mediaType() + " (" + view.getClass().getSimpleName() + ")");
            System.out.println(view.render(model));
        }

        System.out.println("== the same error in each view");
        ErrorMessage error = new ErrorMessage("book 9 not found");
        for (View view : views) {
            System.out.println(view.render(error).strip());
        }
    }
}
