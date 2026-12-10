package com.example.testing;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PriceCalculatorTest {

    @Test
    void tenPercentOff() {
        // With -PbreakTest the build sets breakTest=true and this expectation is wrong on purpose.
        long expected = Boolean.getBoolean("breakTest") ? 1000 : 900;
        assertEquals(expected, PriceCalculator.discounted(1000, 10));
    }

    @Test
    void rejectsMoreThanHundredPercent() {
        assertThrows(IllegalArgumentException.class, () -> PriceCalculator.discounted(1000, 150));
    }

    @Test
    @Disabled("shows up as SKIPPED")
    void notWrittenYet() {
    }
}
