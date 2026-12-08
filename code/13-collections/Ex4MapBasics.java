// Exercise 4: the core Map methods on a HashMap, then the same entries in
// the three Map implementations to compare their iteration order.
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

public class Ex4MapBasics {
    public static void main(String[] args) {
        Map<String, Integer> stock = new HashMap<>();
        System.out.println("put(apple, 5)  -> " + stock.put("apple", 5));   // no old value: null
        System.out.println("put(apple, 7)  -> " + stock.put("apple", 7));   // replaces, returns 5
        stock.put("pear", 2);
        System.out.println("get(apple)     -> " + stock.get("apple"));
        System.out.println("get(kiwi)      -> " + stock.get("kiwi"));
        System.out.println("getOrDefault(kiwi, 0) -> " + stock.getOrDefault("kiwi", 0));
        System.out.println("containsKey(pear) -> " + stock.containsKey("pear")
                + ", containsValue(7) -> " + stock.containsValue(7));
        stock.merge("pear", 10, Integer::sum);      // key present: 2 + 10
        stock.merge("plum", 10, Integer::sum);      // key absent: just put 10
        System.out.println("after merge:   " + stock + "   (order unspecified)");
        System.out.println("remove(apple)  -> " + stock.remove("apple") + ", size " + stock.size());

        String[] fruits = {"pear", "banana", "apple", "cherry"};
        int[] prices = {120, 30, 80, 300};
        Map<String, Integer> hash = new HashMap<>();
        Map<String, Integer> linked = new LinkedHashMap<>();
        Map<String, Integer> tree = new TreeMap<>();
        for (int i = 0; i < fruits.length; i++) {
            hash.put(fruits[i], prices[i]);
            linked.put(fruits[i], prices[i]);
            tree.put(fruits[i], prices[i]);
        }
        System.out.println("HashMap:       " + hash + "   (order unspecified)");
        System.out.println("LinkedHashMap: " + linked + "   (insertion order)");
        System.out.println("TreeMap:       " + tree + "   (sorted by key)");

        int total = 0;
        for (Map.Entry<String, Integer> e : tree.entrySet()) {   // key and value together
            System.out.print(e.getKey() + " costs " + e.getValue() + "; ");
            total += e.getValue();
        }
        System.out.println();
        System.out.println("keySet " + tree.keySet() + ", values " + tree.values()
                + ", total " + total);
    }
}
