package com.example.testing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

class CalculatorTest {

    @Test
    void addsTwoNumbers() {
        Calculator calc = new Calculator();
        assertEquals(5, calc.add(2, 3));      // expected first, actual second
    }

    @Test
    void addsNegativeNumbers() {
        Calculator calc = new Calculator();
        assertEquals(-1, calc.add(2, -3));
    }

    @Test
    void divideRoundsTowardZero() {
        Calculator calc = new Calculator();
        assertEquals(-2, calc.divide(-7, 3));
    }

    // The two tests below are broken on purpose, to show what problems look like.
    // They run only with: mvn test -Ddemo.failure=true

    @Test
    @EnabledIfSystemProperty(named = "demo.failure", matches = "true")
    void wrongExpectationOnPurpose() {          // an assertion fails: a FAILURE
        assertEquals(6, new Calculator().add(2, 3));
    }

    @Test
    @EnabledIfSystemProperty(named = "demo.failure", matches = "true")
    void unexpectedExceptionOnPurpose() {       // the code throws: an ERROR
        assertEquals(0, new Calculator().divide(1, 0));
    }
}
