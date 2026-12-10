package com.example.testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@DisplayName("A playlist")
class PlaylistTest {

    private Playlist playlist;

    @BeforeEach
    void createPlaylist() {
        playlist = new Playlist();
    }

    @Test
    @DisplayName("is empty when created")
    void emptyWhenCreated() {
        assertTrue(playlist.isEmpty());
    }

    @Nested
    @DisplayName("when empty")
    class WhenEmpty {

        @Test
        @DisplayName("throws on next()")
        void nextThrows() {
            assertThrows(NoSuchElementException.class, () -> playlist.next());
        }
    }

    @Nested
    @DisplayName("after adding two songs")
    class AfterAddingTwo {

        @BeforeEach
        void addTwo() {                    // runs after the outer @BeforeEach
            playlist.add("Intro");
            playlist.add("Outro");
        }

        @Test
        @DisplayName("has size 2")
        void hasSizeTwo() {
            assertEquals(2, playlist.size());
        }

        @Test
        @Tag("slow")
        @DisplayName("plays them in order")
        void playsInOrder() {
            assertEquals("Intro", playlist.next());
            assertEquals("Outro", playlist.next());
            assertTrue(playlist.isEmpty());
        }
    }

    @Test
    @Disabled("shuffle is not written yet")
    void shuffles() {
    }
}
