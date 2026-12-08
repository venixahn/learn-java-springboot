// Full example: word statistics with a List, a TreeSet, a HashMap, a
// Comparable record for sorting, and an EnumMap keyed by an enum.
import java.util.*;

enum WordSize {
    SHORT, MEDIUM, LONG;

    static WordSize of(String word) {
        if (word.length() <= 3) {
            return SHORT;
        }
        return word.length() <= 5 ? MEDIUM : LONG;
    }
}

record WordCount(String word, int count) implements Comparable<WordCount> {
    @Override
    public int compareTo(WordCount other) {     // natural order: most frequent first
        if (count != other.count) {
            return Integer.compare(other.count, count);
        }
        return word.compareTo(other.word);      // ties: alphabetical
    }
}

public class WordStatsDemo {
    public static void main(String[] args) {
        String text = "the quick brown fox jumps over the lazy dog "
                + "the fox sleeps and the dog barks at the fox";
        List<String> words = List.of(text.split(" "));
        System.out.println(words.size() + " words, first three " + words.subList(0, 3));

        Set<String> unique = new TreeSet<>(words);
        System.out.println(unique.size() + " distinct: " + unique);

        Map<String, Integer> counts = new HashMap<>();
        for (String w : words) {
            counts.merge(w, 1, Integer::sum);
        }
        System.out.println("counts (order unspecified): " + counts);

        List<WordCount> ranking = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            ranking.add(new WordCount(e.getKey(), e.getValue()));
        }
        Collections.sort(ranking);                              // uses compareTo
        System.out.println("top 3: " + ranking.subList(0, 3));

        ranking.sort(Comparator.comparing(WordCount::word));    // another order, same records
        System.out.println("first 3 alphabetically: " + ranking.subList(0, 3));

        Map<WordSize, List<String>> bySize = new EnumMap<>(WordSize.class);
        for (WordSize size : WordSize.values()) {
            bySize.put(size, new ArrayList<>());
        }
        for (String w : unique) {
            bySize.get(WordSize.of(w)).add(w);
        }
        for (Map.Entry<WordSize, List<String>> e : bySize.entrySet()) {
            System.out.println(e.getKey() + " " + e.getValue());
        }

        Set<WordSize> missing = EnumSet.allOf(WordSize.class);
        for (WordCount wc : ranking) {
            if (wc.count() > 1) {
                missing.remove(WordSize.of(wc.word()));
            }
        }
        System.out.println("sizes with no repeated word: " + missing);
    }
}
