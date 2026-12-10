// Full example: a small fixed-size playlist collection.
// - Playlist.Track    : a nested record (implicitly static), a helper type
// - Playlist.Builder  : a static nested class that builds an immutable Playlist
// - TrackIterator     : a private inner class that walks this playlist's array
// - reversed()        : an anonymous Iterable whose iterator is a local class
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

class Playlist implements Iterable<Playlist.Track> {
    private static final int MAX_TRACKS = 5;            // private static: Builder reads it

    record Track(String title, int seconds) {
        String length() {
            return minutes(seconds);
        }

        static String minutes(int seconds) {
            return "%d:%02d".formatted(seconds / 60, seconds % 60);
        }
    }

    private final String name;
    private final Track[] tracks;                        // private: TrackIterator reads it

    private Playlist(Builder b) {                        // only the Builder can call this
        this.name = b.name;
        this.tracks = b.tracks.toArray(new Track[0]);
    }

    static Builder builder(String name) {
        return new Builder(name);
    }

    // Static nested: needs no Playlist, because it exists *before* the Playlist.
    static class Builder {
        private final String name;
        private final List<Track> tracks = new ArrayList<>();

        private Builder(String name) {
            this.name = name;
        }

        Builder add(String title, int seconds) {
            if (tracks.size() == MAX_TRACKS) {
                throw new IllegalStateException("a playlist holds at most " + MAX_TRACKS + " tracks");
            }
            tracks.add(new Track(title, seconds));
            return this;                                 // returning this allows chaining
        }

        Playlist build() {
            return new Playlist(this);                   // calls the private constructor
        }
    }

    String name() {
        return name;
    }

    int totalSeconds() {
        int sum = 0;
        for (Track t : this) {                           // uses iterator() below
            sum += t.seconds();
        }
        return sum;
    }

    @Override
    public Iterator<Track> iterator() {
        return new TrackIterator();                      // inner: bound to this Playlist
    }

    // Inner (non-static): each iterator belongs to one Playlist and reads its tracks.
    private class TrackIterator implements Iterator<Track> {
        private int next = 0;

        @Override
        public boolean hasNext() {
            return next < tracks.length;                 // Playlist.this.tracks
        }

        @Override
        public Track next() {
            if (!hasNext()) {
                throw new NoSuchElementException("no track after #" + next + " in " + name);
            }
            return tracks[next++];
        }
    }

    // Anonymous Iterable whose iterator() returns an instance of a local class.
    Iterable<Track> reversed() {
        return new Iterable<>() {
            @Override
            public Iterator<Track> iterator() {
                class Backwards implements Iterator<Track> {
                    private int next = tracks.length - 1;

                    public boolean hasNext() { return next >= 0; }
                    public Track next() { return tracks[next--]; }
                }
                return new Backwards();
            }
        };
    }
}

public class PlaylistDemo {
    public static void main(String[] args) {
        Playlist road = Playlist.builder("Road trip")
                .add("Overture", 95)
                .add("Highway", 241)
                .add("Night drive", 312)
                .build();

        System.out.println(road.name() + ":");
        int number = 1;
        for (Playlist.Track t : road) {
            System.out.printf("  %d. %-12s %s%n", number++, t.title(), t.length());
        }
        System.out.println("total: " + Playlist.Track.minutes(road.totalSeconds()));

        System.out.print("reversed:");
        for (Playlist.Track t : road.reversed()) {
            System.out.print(" " + t.title());
        }
        System.out.println();

        // Two iterators over the same playlist move independently.
        Iterator<Playlist.Track> a = road.iterator();
        Iterator<Playlist.Track> b = road.iterator();
        a.next();
        a.next();
        System.out.println("a is at " + a.next().title() + ", b is at " + b.next().title());
        try {
            a.next();
        } catch (NoSuchElementException e) {
            System.out.println("NoSuchElementException: " + e.getMessage());
        }

        try {
            Playlist.Builder big = Playlist.builder("Too long");
            for (int i = 1; i <= 6; i++) {
                big.add("Song " + i, 180);
            }
        } catch (IllegalStateException e) {
            System.out.println("IllegalStateException: " + e.getMessage());
        }

        System.out.println("iterator class: " + a.getClass().getName());
        System.out.println("builder class:  " + Playlist.Builder.class.getName());
    }
}
