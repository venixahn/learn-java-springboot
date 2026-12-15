package com.example.di;

import com.example.di.bookshelf.BookRepository;
import com.example.di.bookshelf.BookService;
import com.example.di.bookshelf.ConsoleNotifier;
import com.example.di.bookshelf.EmailNotifier;
import com.example.di.bookshelf.InMemoryBookRepository;
import com.example.di.container.ToyContainer;

public class BookshelfApp {
    public static void main(String[] args) {
        // 1. Hand the container the candidate classes. It keeps the @Component ones.
        ToyContainer container = new ToyContainer(
                BookService.class, InMemoryBookRepository.class,
                ConsoleNotifier.class, EmailNotifier.class);

        // 2. Ask for the object we want. The container builds what it needs first.
        System.out.println("--- getBean(BookService)");
        BookService service = container.getBean(BookService.class);

        // 3. Use it. Nothing in this file called new on a repository or notifier.
        System.out.println("--- using the service");
        service.listBooks().forEach(b -> System.out.println("  " + b));
        service.addBook("Refactoring", "Martin Fowler", 2018);
        System.out.println("  find 4: " + service.findBook(4).orElseThrow().title());

        // 4. One instance of each component: asking again gives the same objects.
        System.out.println("--- asking again");
        BookService again = container.getBean(BookService.class);
        BookRepository repository = container.getBean(BookRepository.class);
        System.out.println("  same BookService?  " + (again == service));
        System.out.println("  books in the repository the service uses: " + repository.findAll().size());
    }
}
