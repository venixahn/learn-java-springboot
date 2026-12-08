// Exercise 2: the same words added to three kinds of Set. All three drop the
// duplicates; they differ only in the order they give back.
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Ex2SetKinds {
    public static void main(String[] args) {
        List<String> input = List.of("pear", "apple", "fig", "apple", "banana", "pear", "cherry");
        System.out.println("input:         " + input);

        Set<String> hash = new HashSet<>(input);          // copy all elements in
        Set<String> linked = new LinkedHashSet<>(input);
        Set<String> tree = new TreeSet<>(input);

        System.out.println("HashSet:       " + hash + "   (order unspecified)");
        System.out.println("LinkedHashSet: " + linked + "   (insertion order)");
        System.out.println("TreeSet:       " + tree + "   (sorted)");

        System.out.println("add(\"kiwi\") -> " + tree.add("kiwi"));
        System.out.println("add(\"fig\")  -> " + tree.add("fig") + " (already there)");
        System.out.println("contains(\"apple\") -> " + hash.contains("apple")
                + ", size " + tree.size());
    }
}
