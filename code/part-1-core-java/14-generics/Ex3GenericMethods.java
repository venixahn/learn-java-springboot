// Exercise 3: generic methods declare their own type parameter before the
// return type: static <T> T firstOrDefault(List<T> list, T fallback).
// The compiler infers T from the arguments at each call.
//
// Broken version (an extra line in main, a String fallback for a
// List<Integer>; T can't be Integer and String at once):
//     Object bad = firstOrDefault(scores, "none");
// javac says:
//     Ex3GenericMethods.java:52: error: method firstOrDefault in class Ex3GenericMethods cannot be applied to given types;
//             Object bad = firstOrDefault(scores, "none");
//                          ^
//       required: List<T>,T
//       found:    List<Integer>,String
//       reason: inference variable T has incompatible bounds
//         equality constraints: Integer
//         lower bounds: String
//       where T is a type-variable:
//         T extends Object declared in method <T>firstOrDefault(List<T>,T)
//     1 error
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Ex3GenericMethods {
    static <T> T firstOrDefault(List<T> list, T fallback) {
        return list.isEmpty() ? fallback : list.get(0);
    }

    static <T> T lastOf(List<T> list) {
        return list.get(list.size() - 1);
    }

    static <K, V> Map<V, K> invert(Map<K, V> map) {    // two type parameters
        Map<V, K> result = new TreeMap<>();
        for (Map.Entry<K, V> e : map.entrySet()) {
            result.put(e.getValue(), e.getKey());
        }
        return result;
    }

    public static void main(String[] args) {
        List<String> names = List.of("Ada", "Grace", "Linus");
        List<Integer> scores = List.of();

        String n = firstOrDefault(names, "nobody");        // T inferred as String
        Integer s = firstOrDefault(scores, 0);             // T inferred as Integer
        System.out.println("first name: " + n + ", first score: " + s);
        System.out.println("last name: " + lastOf(names));

        String explicit = Ex3GenericMethods.<String>firstOrDefault(names, "?");
        System.out.println("with explicit <String>: " + explicit);

        Map<String, Integer> codes = new TreeMap<>();
        codes.put("one", 1);
        codes.put("two", 2);
        codes.put("three", 3);
        Map<Integer, String> byNumber = invert(codes);     // K = String, V = Integer
        System.out.println(codes + " inverted: " + byNumber);
    }
}
