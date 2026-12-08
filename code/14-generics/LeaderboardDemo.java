// Full example: one generic class, Leaderboard<T extends Comparable<T>>,
// reused for game scores and for plain strings, plus a generic record
// Ranked<T>, a generic method and two wildcard methods.
import java.util.ArrayList;
import java.util.List;

record Score(String player, int points) implements Comparable<Score> {
    @Override
    public int compareTo(Score other) {
        return Integer.compare(points, other.points);   // more points = bigger
    }
}

record Ranked<T>(int rank, T item) { }

class Leaderboard<T extends Comparable<T>> {
    private final List<T> entries = new ArrayList<>();

    void add(T entry) {
        entries.add(entry);
    }

    T best() {
        T best = entries.get(0);
        for (T e : entries) {
            if (e.compareTo(best) > 0) {
                best = e;
            }
        }
        return best;
    }

    List<Ranked<T>> ranking() {                         // biggest first
        List<T> left = new ArrayList<>(entries);
        List<Ranked<T>> result = new ArrayList<>();
        while (!left.isEmpty()) {
            T top = left.get(0);
            for (T e : left) {
                if (e.compareTo(top) > 0) {
                    top = e;
                }
            }
            left.remove(top);
            result.add(new Ranked<>(result.size() + 1, top));
        }
        return result;
    }
}

public class LeaderboardDemo {
    static <T> void printAll(String title, List<T> items) {
        System.out.println(title);
        for (T item : items) {
            System.out.println("  " + item);
        }
    }

    static double average(List<? extends Number> values) {       // reads Numbers
        double sum = 0;
        for (Number v : values) {
            sum += v.doubleValue();
        }
        return values.isEmpty() ? 0 : sum / values.size();
    }

    static void collectPoints(List<Score> scores, List<? super Integer> out) {   // writes Integers
        for (Score s : scores) {
            out.add(s.points());
        }
    }

    public static void main(String[] args) {
        Leaderboard<Score> game = new Leaderboard<>();
        game.add(new Score("ada", 120));
        game.add(new Score("linus", 95));
        game.add(new Score("grace", 150));
        game.add(new Score("alan", 110));

        System.out.println("best: " + game.best());
        List<Ranked<Score>> ranked = game.ranking();
        printAll("ranking:", ranked);
        Score winner = ranked.get(0).item();                    // no cast needed
        System.out.println("winner's name in capitals: " + winner.player().toUpperCase());

        Leaderboard<String> words = new Leaderboard<>();         // same class, other T
        words.add("pear");
        words.add("apple");
        words.add("zucchini");
        printAll("words, last alphabetically first:", words.ranking());

        List<Number> points = new ArrayList<>();
        collectPoints(List.of(new Score("ada", 120), new Score("grace", 150)), points);
        points.add(2.5);                                        // a List<Number> takes a Double too
        System.out.println("points: " + points + ", average " + average(points));
        System.out.println("average of List<Integer>: " + average(List.of(1, 2, 4)));
    }
}
