package com.example.di;

import com.example.di.container.Component;
import com.example.di.container.ToyContainer;

public class ContainerErrors {

    // --- 1. a dependency nobody provides
    public interface Printer { void print(String text); }

    @Component
    public static class ReportService {
        public ReportService(Printer printer) { }
    }

    // --- 2. two components fit the same interface
    public interface Notifier { void send(String message); }

    @Component
    public static class ConsoleNotifier implements Notifier {
        public void send(String message) { System.out.println("  [console] " + message); }
    }

    @Component
    public static class EmailNotifier implements Notifier {
        public void send(String message) { System.out.println("  [email] " + message); }
    }

    @Component
    public static class AlertService {
        private final Notifier notifier;
        public AlertService(Notifier notifier) { this.notifier = notifier; }
        public void alert(String text) { notifier.send(text); }
    }

    // --- 3. a cycle: each needs the other before it can exist
    @Component
    public static class Library {
        public Library(Librarian librarian) { }
    }

    @Component
    public static class Librarian {
        public Librarian(Library library) { }
    }

    // --- 4. which constructor should the container call?
    @Component
    public static class Shelf {
        public Shelf() { }
        public Shelf(String label) { }
    }

    public static void main(String[] args) {
        attempt("1) missing", ReportService.class, ReportService.class);
        attempt("2) ambiguous", AlertService.class,
                AlertService.class, ConsoleNotifier.class, EmailNotifier.class);
        attempt("3) cycle", Library.class, Library.class, Librarian.class);
        attempt("4) two constructors", Shelf.class, Shelf.class);

        System.out.println("5) ambiguity fixed by registering one notifier only");
        ToyContainer fixed = new ToyContainer(AlertService.class, EmailNotifier.class);
        fixed.getBean(AlertService.class).alert("the shelf is full");
    }

    private static void attempt(String title, Class<?> wanted, Class<?>... registered) {
        System.out.println(title);
        try {
            new ToyContainer(registered).getBean(wanted);
            System.out.println("  created " + wanted.getSimpleName());
        } catch (IllegalStateException e) {
            System.out.println("  throws IllegalStateException: " + e.getMessage());
        }
    }
}
