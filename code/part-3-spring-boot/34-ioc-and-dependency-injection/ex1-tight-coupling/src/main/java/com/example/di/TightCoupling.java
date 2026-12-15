package com.example.di;

public class TightCoupling {
    public static void main(String[] args) {
        System.out.println("1) two parts of the app each create a BookService:");
        BookService forAdmin = new BookService();
        BookService forReaders = new BookService();

        System.out.println("2) the admin side adds a book:");
        forAdmin.addBook("Refactoring", "Martin Fowler", 2018);

        System.out.println("3) what each side sees:");
        System.out.println("  admin sees   " + forAdmin.listBooks().size() + " books");
        System.out.println("  readers see  " + forReaders.listBooks().size() + " books");

        System.out.println("4) a 'quick check' of addBook, as a test would do it:");
        Book b = new BookService().addBook("Test Title", "Nobody", 2000);
        System.out.println("  check passed: " + b.title().equals("Test Title")
                + ", but a real email went out on the way");
    }
}
