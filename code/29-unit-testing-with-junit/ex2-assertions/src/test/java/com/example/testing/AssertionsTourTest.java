package com.example.testing;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

class AssertionsTourTest {

    @Test
    void equalsAndNotEquals() {
        assertEquals(50, TextTools.parsePercent("50%"));
        assertNotEquals(5, TextTools.parsePercent("50%"));
    }

    @Test
    void trueFalseAndNull() {
        assertTrue(TextTools.words("a b c").contains("b"));
        assertFalse(TextTools.words("a b c").isEmpty());
        assertNull(TextTools.firstWord("   "));
        assertNotNull(TextTools.firstWord(" hi "));
    }

    @Test
    void doublesNeedADelta() {
        // 0.1 + 0.2 is 0.30000000000000004, so exact comparison would fail
        assertEquals(0.3, 0.1 + 0.2, 1e-9);
        assertEquals(2.333, TextTools.average(1, 2, 4), 0.001);
    }

    @Test
    void listsAreComparedElementByElement() {
        assertIterableEquals(List.of("to", "be", "or"), TextTools.words("  to be   or "));
    }

    @Test
    void assertThrowsReturnsTheException() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> TextTools.parsePercent("50"));
        assertEquals("not a percentage: 50", e.getMessage());
    }

    @Test
    void assertAllChecksEverything() {
        List<String> w = TextTools.words("red green blue");
        assertAll("words",
                () -> assertEquals(3, w.size()),
                () -> assertEquals("red", w.get(0)),
                () -> assertEquals("blue", w.get(2)));
    }

    @Test
    void assertTimeoutLimitsTheTime() {
        int result = assertTimeout(Duration.ofMillis(500), () -> TextTools.parsePercent("75%"));
        assertEquals(75, result);
    }

    @Test
    void messageAsSupplierIsBuiltOnlyOnFailure() {
        String input = "12%";
        assertEquals(12, TextTools.parsePercent(input), () -> "parsing " + input);
    }

    // The failures below are on purpose, to show the messages.
    // They run only with: mvn test -Ddemo.failure=true

    @Test
    @EnabledIfSystemProperty(named = "demo.failure", matches = "true")
    void failingAssertAll() {
        List<String> w = TextTools.words("red green blue");
        assertAll("words",
                () -> assertEquals(2, w.size()),
                () -> assertEquals("red", w.get(0)),
                () -> assertEquals("yellow", w.get(2)));
    }

    @Test
    @EnabledIfSystemProperty(named = "demo.failure", matches = "true")
    void failingWithMessage() {
        String input = "7%";
        assertEquals(70, TextTools.parsePercent(input), () -> "parsing " + input);
    }

    @Test
    @EnabledIfSystemProperty(named = "demo.failure", matches = "true")
    void failingIterableEquals() {
        assertIterableEquals(List.of("to", "be"), TextTools.words("to bee"));
    }

    @Test
    @EnabledIfSystemProperty(named = "demo.failure", matches = "true")
    void failingDoubleWithoutDelta() {
        assertEquals(0.3, 0.1 + 0.2);
    }

    @Test
    @EnabledIfSystemProperty(named = "demo.failure", matches = "true")
    void failingAssertThrows() {
        assertThrows(IllegalArgumentException.class, () -> TextTools.parsePercent("50%"));
    }
}
