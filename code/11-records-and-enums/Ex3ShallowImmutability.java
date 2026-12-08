// Exercise 3: record fields are final, but final only freezes the reference.
// A List component can still change through someone else's reference to the
// same list. A compact constructor with List.copyOf fixes that.
import java.util.ArrayList;
import java.util.List;

record Ex3LeakyPlaylist(String name, List<String> songs) { }

record Ex3Playlist(String name, List<String> songs) {
    Ex3Playlist {
        songs = List.copyOf(songs);     // an unmodifiable copy (lists: lesson 13)
    }
}

public class Ex3ShallowImmutability {
    public static void main(String[] args) {
        List<String> input = new ArrayList<>();
        input.add("Intro");
        input.add("Theme");

        Ex3LeakyPlaylist leaky = new Ex3LeakyPlaylist("leaky", input);
        Ex3Playlist safe = new Ex3Playlist("safe", input);

        input.add("Bonus");                       // the caller changes its own list...
        leaky.songs().add("Hidden track");        // ...and writes through the accessor

        System.out.println(leaky);
        System.out.println(safe);

        try {
            safe.songs().add("Hidden track");
        } catch (UnsupportedOperationException e) {
            System.out.println("safe.songs().add(...) -> " + e);
        }
    }
}
