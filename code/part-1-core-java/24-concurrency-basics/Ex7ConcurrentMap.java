// Exercise 7: counting words from several threads into a HashMap (not
// thread-safe: the totals VARY and are usually too low) and into a
// ConcurrentHashMap with merge (always exact).
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Ex7ConcurrentMap {
    static final List<String> WORDS = List.of("red", "green", "blue", "red");

    // 4 tasks, each counting the 4 words 50_000 times.
    static void countInto(Map<String, Integer> counts) {
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            for (int t = 0; t < 4; t++) {
                pool.submit(() -> {
                    for (int i = 0; i < 50_000; i++) {
                        for (String w : WORDS) {
                            counts.merge(w, 1, Integer::sum);
                        }
                    }
                });
            }
        }
    }

    public static void main(String[] args) {
        Map<String, Integer> plain = new HashMap<>();
        countInto(plain);
        System.out.println("HashMap:           " + new TreeMap<>(plain));

        Map<String, Integer> safe = new ConcurrentHashMap<>();
        countInto(safe);
        System.out.println("ConcurrentHashMap: " + new TreeMap<>(safe));
        System.out.println("expected:          {blue=200000, green=200000, red=400000}");
    }
}
