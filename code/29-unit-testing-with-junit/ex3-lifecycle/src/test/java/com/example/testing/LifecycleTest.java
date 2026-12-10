package com.example.testing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

// Name order makes the printed order repeatable; JUnit's default order is
// deterministic but deliberately not obvious.
@TestMethodOrder(MethodOrderer.MethodName.class)
class LifecycleTest {

    private static int instancesCreated = 0;

    private final int instanceNumber;
    private Counter counter;              // fresh for every test

    LifecycleTest() {
        instanceNumber = ++instancesCreated;
        System.out.println("  constructor -> instance #" + instanceNumber);
    }

    @BeforeAll
    static void beforeAll() {             // static: runs before any instance exists
        System.out.println("@BeforeAll   (once, static)");
    }

    @BeforeEach
    void setUp() {
        counter = new Counter();
        System.out.println("  @BeforeEach  on instance #" + instanceNumber);
    }

    @Test
    void firstTest() {
        counter.increment();
        System.out.println("    @Test firstTest:  counter = " + counter.value());
        assertEquals(1, counter.value());
    }

    @Test
    void secondTest() {
        counter.increment();
        counter.increment();
        System.out.println("    @Test secondTest: counter = " + counter.value());
        assertEquals(2, counter.value());   // not 3: firstTest's counter is gone
    }

    @AfterEach
    void tearDown() {
        System.out.println("  @AfterEach   on instance #" + instanceNumber);
    }

    @AfterAll
    static void afterAll() {
        System.out.println("@AfterAll    (once, static), instances created: " + instancesCreated);
    }
}
