package com.example.testing;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.NoSuchElementException;

public class Playlist {

    private final Deque<String> songs = new ArrayDeque<>();

    public void add(String song) {
        songs.addLast(song);
    }

    /** Removes and returns the next song. */
    public String next() {
        if (songs.isEmpty()) {
            throw new NoSuchElementException("playlist is empty");
        }
        return songs.removeFirst();
    }

    public int size() {
        return songs.size();
    }

    public boolean isEmpty() {
        return songs.isEmpty();
    }
}
