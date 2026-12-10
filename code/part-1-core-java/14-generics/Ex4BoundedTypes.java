// Exercise 4: bounded type parameters. <T extends Comparable<T>> lets max()
// call compareTo on its elements; <T extends Number> lets total() and the
// class Ex4Stats call doubleValue().
//
// Broken version 1 (an extra line in main, max of non-Comparable records):
//     Ex4Point far = max(points);
// javac says:
//     Ex4BoundedTypes.java:98: error: method max in class Ex4BoundedTypes cannot be applied to given types;
//             Ex4Point far = max(points);
//                            ^
//       required: List<T>
//       found:    List<Ex4Point>
//       reason: inference variable T has incompatible bounds
//         equality constraints: Ex4Point
//         upper bounds: Comparable<T>
//       where T is a type-variable:
//         T extends Comparable<T> declared in method <T>max(List<T>)
//     1 error
//
// Broken version 2 (an extra line in main, a type argument outside the bound):
//     Ex4Stats<String> words = new Ex4Stats<>(List.of("a", "b"));
// javac says:
//     Ex4BoundedTypes.java:98: error: type argument String is not within bounds of type-variable T
//             Ex4Stats<String> words = new Ex4Stats<>(List.of("a", "b"));
//                      ^
//       where T is a type-variable:
//         T extends Number declared in class Ex4Stats
//     Ex4BoundedTypes.java:98: error: cannot infer type arguments for Ex4Stats<>
//             Ex4Stats<String> words = new Ex4Stats<>(List.of("a", "b"));
//                                      ^
//       reason: inference variable E has incompatible bounds
//         upper bounds: Number,Object
//         lower bounds: String
//       where E is a type-variable:
//         E extends Object declared in method <E>of(E,E)
//     2 errors
import java.util.List;

record Ex4Point(int x, int y) { }                       // not Comparable

record Ex4Version(int major, int minor) implements Comparable<Ex4Version> {
    @Override
    public int compareTo(Ex4Version other) {
        if (major != other.major) {
            return Integer.compare(major, other.major);
        }
        return Integer.compare(minor, other.minor);
    }
}

class Ex4Stats<T extends Number> {                      // a bound on a class
    private final List<T> values;

    Ex4Stats(List<T> values) {
        this.values = values;
    }

    double average() {
        double sum = 0;
        for (T v : values) {
            sum += v.doubleValue();                     // allowed: T is a Number
        }
        return sum / values.size();
    }
}

public class Ex4BoundedTypes {
    static <T extends Comparable<T>> T max(List<T> items) {
        T best = items.get(0);
        for (T item : items) {
            if (item.compareTo(best) > 0) {             // allowed: T is Comparable
                best = item;
            }
        }
        return best;
    }

    static <T extends Number> double total(List<T> numbers) {
        double sum = 0;
        for (T n : numbers) {
            sum += n.doubleValue();
        }
        return sum;
    }

    public static void main(String[] args) {
        System.out.println("max of ints:     " + max(List.of(3, 17, 8)));
        System.out.println("max of strings:  " + max(List.of("pear", "apple", "zucchini", "fig")));
        System.out.println("max of versions: " + max(List.of(
                new Ex4Version(1, 9), new Ex4Version(2, 0), new Ex4Version(1, 12))));

        System.out.println("total of ints:    " + total(List.of(1, 2, 3)));
        System.out.println("total of doubles: " + total(List.of(0.5, 0.25)));
        System.out.println("average:          " + new Ex4Stats<>(List.of(2, 3, 7)).average());

        List<Ex4Point> points = List.of(new Ex4Point(1, 2), new Ex4Point(3, 4));
        System.out.println("points (no max): " + points);
    }
}
