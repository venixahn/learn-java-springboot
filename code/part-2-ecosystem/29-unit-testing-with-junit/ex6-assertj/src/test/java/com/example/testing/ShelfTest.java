package com.example.testing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

class ShelfTest {

    private Shelf shelf;

    @BeforeEach
    void fillShelf() {
        shelf = new Shelf();
        shelf.add(new Book("Persuasion", "Austen", 1817));
        shelf.add(new Book("Emma", "Austen", 1815));
        shelf.add(new Book("Dracula", "Stoker", 1897));
    }

    @Test
    void titlesByAuthorOldestFirst() {
        List<String> titles = shelf.titlesBy("Austen");

        assertThat(titles)
                .hasSize(2)
                .containsExactly("Emma", "Persuasion")
                .doesNotContain("Dracula");
    }

    @Test
    void stringsAndNumbersReadLikeSentences() {
        assertThat("Persuasion").startsWith("Pers").endsWith("ion").hasSize(10);
        assertThat(1817).isBetween(1800, 1899);
    }

    @Test
    void rejectsFutureYears() {
        assertThatThrownBy(() -> shelf.add(new Book("Later", "Nobody", 2999)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("year in the future: 2999");
    }

    // Wrong on purpose, to show AssertJ's failure message.
    // Runs only with: mvn test -Ddemo.failure=true
    @Test
    @EnabledIfSystemProperty(named = "demo.failure", matches = "true")
    void wrongOrderOnPurpose() {
        assertThat(shelf.titlesBy("Austen")).containsExactly("Persuasion", "Emma");
    }
}
