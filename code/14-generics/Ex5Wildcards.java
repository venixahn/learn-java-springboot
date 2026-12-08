// Exercise 5: wildcards. A List<Integer> is not a List<Number>, but it is a
// List<? extends Number> (safe to read Numbers from) and a
// List<? super Integer> (safe to write Integers into). PECS: Producer
// Extends, Consumer Super.
//
// Broken version 1 (an extra line in main, treating List<Integer> as List<Number>):
//     List<Number> asNumbers = ints;
// javac says:
//     Ex5Wildcards.java:60: error: incompatible types: List<Integer> cannot be converted to List<Number>
//             List<Number> asNumbers = ints;
//                                      ^
//     1 error
//
// Broken version 2 (an extra line in sum(), adding to a ? extends list):
//     nums.add(1);
// javac says:
//     Ex5Wildcards.java:39: error: incompatible types: int cannot be converted to CAP#1
//             nums.add(1);
//                      ^
//       where CAP#1 is a fresh type-variable:
//         CAP#1 extends Number from capture of ? extends Number
//     1 error
//
// Broken version 3 (an extra line in addCounting(), reading an Integer from a ? super list):
//     Integer first = out.get(0);
// javac says:
//     Ex5Wildcards.java:46: error: incompatible types: CAP#1 cannot be converted to Integer
//             Integer first = out.get(0);
//                                    ^
//       where CAP#1 is a fresh type-variable:
//         CAP#1 extends Object super: Integer from capture of ? super Integer
//     1 error
import java.util.ArrayList;
import java.util.List;

public class Ex5Wildcards {
    static double sum(List<? extends Number> nums) {       // a producer: we only read
        double total = 0;
        for (Number n : nums) {
            total += n.doubleValue();
        }
        return total;
    }

    static void addCounting(List<? super Integer> out, int count) {   // a consumer: we only write
        for (int i = 1; i <= count; i++) {
            out.add(i);
        }
    }

    static <T> void copy(List<? extends T> src, List<? super T> dst) {
        for (T item : src) {
            dst.add(item);
        }
    }

    public static void main(String[] args) {
        List<Integer> ints = List.of(1, 2, 3);
        List<Double> doubles = List.of(1.5, 2.5);
        System.out.println("sum(ints) = " + sum(ints));
        System.out.println("sum(doubles) = " + sum(doubles));

        List<Number> numbers = new ArrayList<>();
        List<Object> objects = new ArrayList<>();
        addCounting(numbers, 3);
        addCounting(objects, 2);
        objects.add("not a number");                         // fine: it's a List<Object>
        System.out.println("numbers = " + numbers + ", objects = " + objects);

        Object firstObject = objects.get(0);                 // a ? super Integer parameter would give only this: Object
        System.out.println("read back as Object: " + firstObject);

        copy(doubles, numbers);                              // T = Double here
        System.out.println("after copy: " + numbers + ", sum = " + sum(numbers));
    }
}
