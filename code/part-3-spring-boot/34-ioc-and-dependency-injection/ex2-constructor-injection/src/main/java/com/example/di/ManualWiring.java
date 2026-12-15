package com.example.di;

/**
 * The "composition root": the one place that creates objects and plugs them together.
 * BookService itself never mentions a concrete class.
 */
public class ManualWiring {
    public static void main(String[] args) {
        System.out.println("1) one shared repository, two services:");
        BookRepository shared = new InMemoryBookRepository();
        Notifier console = new ConsoleNotifier();
        BookService forAdmin = new BookService(shared, console);
        BookService forReaders = new BookService(shared, console);
        forAdmin.addBook("Refactoring", "Martin Fowler", 2018);
        System.out.println("  admin sees   " + forAdmin.listBooks().size() + " books");
        System.out.println("  readers see  " + forReaders.listBooks().size() + " books");

        System.out.println("2) same BookService code, different notifier:");
        BookService withEmail = new BookService(shared, new EmailNotifier());
        withEmail.addBook("The Pragmatic Programmer", "Andrew Hunt", 2019);

        System.out.println("3) Notifier has one method, so a lambda is a notifier too:");
        BookService withLambda = new BookService(shared, msg -> System.out.println("[lambda] " + msg.toUpperCase()));
        withLambda.addBook("Domain-Driven Design", "Eric Evans", 2003);

        System.out.println("4) all three services wrote to the same repository:");
        System.out.println("  total books now: " + shared.findAll().size());
    }
}
