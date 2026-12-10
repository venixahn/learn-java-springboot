package com.example.testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class GradesTest {

    // one argument per run
    @ParameterizedTest
    @ValueSource(ints = {2000, 2024, 1996})
    void leapYears(int year) {
        assertTrue(Grades.isLeapYear(year));
    }

    @ParameterizedTest
    @ValueSource(ints = {1900, 2023, 2100})
    void notLeapYears(int year) {
        assertFalse(Grades.isLeapYear(year));
    }

    // several arguments per run, one CSV line each; the edges of every band
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "100, A",
            "90,  A",
            "89,  B",
            "80,  B",
            "79,  C",
            "70,  C",
            "69,  F",
            "0,   F"
    })
    void letterForScore(int score, char expected) {
        assertEquals(expected, Grades.letter(score));
    }

    // arguments built by a static method in the same class
    @ParameterizedTest
    @MethodSource("outOfRange")
    void rejectsOutOfRange(int score, String message) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Grades.letter(score));
        assertEquals(message, e.getMessage());
    }

    static Stream<Arguments> outOfRange() {
        return Stream.of(
                Arguments.of(-1, "score out of range: -1"),
                Arguments.of(101, "score out of range: 101"),
                Arguments.of(Integer.MIN_VALUE, "score out of range: " + Integer.MIN_VALUE));
    }
}
