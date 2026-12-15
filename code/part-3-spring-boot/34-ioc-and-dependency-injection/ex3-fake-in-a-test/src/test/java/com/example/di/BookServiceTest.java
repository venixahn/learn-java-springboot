package com.example.di;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookServiceTest {

    private FakeBookRepository repository;
    private RecordingNotifier notifier;
    private BookService service;

    @BeforeEach
    void setUp() {
        repository = new FakeBookRepository();
        notifier = new RecordingNotifier();
        service = new BookService(repository, notifier);   // the test does the wiring
    }

    @Test
    void addBookStoresTheBook() {
        Book saved = service.addBook("Effective Java", "Joshua Bloch", 2018);

        assertEquals(1L, saved.id());
        assertEquals(List.of(saved), repository.findAll());
    }

    @Test
    void addBookSendsExactlyOneNotification() {
        service.addBook("Clean Code", "Robert C. Martin", 2008);

        assertEquals(List.of("added #1 Clean Code"), notifier.messages);
    }

    @Test
    void findBookIsEmptyForAnUnknownId() {
        assertTrue(service.findBook(99).isEmpty());
        assertTrue(notifier.messages.isEmpty());
    }

    @Test
    void aLambdaWorksAsAFakeToo() {
        List<String> sent = new ArrayList<>();
        BookService withLambda = new BookService(new FakeBookRepository(), sent::add);

        withLambda.addBook("Head First Design Patterns", "Eric Freeman", 2004);

        assertEquals(List.of("added #1 Head First Design Patterns"), sent);
    }
}
