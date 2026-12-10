// Exercise 6: collections hold objects, so int values are boxed into Integer
// on the way in and unboxed on the way out. Comparing two Integer objects with
// == only "works" for small values, and unboxing a null throws.
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Ex6Autoboxing {
    public static void main(String[] args) {
        List<Integer> scores = new ArrayList<>();
        scores.add(90);                     // autoboxing: Integer.valueOf(90)
        scores.add(75);
        int sum = 0;
        for (int s : scores) {              // unboxing: each Integer to an int
            sum += s;
        }
        System.out.println("scores " + scores + ", sum " + sum);

        List<Integer> small = List.of(127, 127);
        List<Integer> big = List.of(128, 128);
        System.out.println("127 == 127 -> " + (small.get(0) == small.get(1)));
        System.out.println("128 == 128 -> " + (big.get(0) == big.get(1)));
        System.out.println("128 equals 128 -> " + big.get(0).equals(big.get(1)));
        System.out.println("128 intValue() == -> " + (big.get(0).intValue() == big.get(1).intValue()));

        Map<String, Integer> ages = new HashMap<>();
        ages.put("Ada", 36);
        int ada = ages.get("Ada");          // unboxing works: 36
        System.out.println("Ada is " + ada);
        try {
            int bob = ages.get("Bob");      // get returns null; unboxing null throws
            System.out.println("Bob is " + bob);
        } catch (NullPointerException e) {
            System.out.println(e.getMessage());
        }
    }
}
