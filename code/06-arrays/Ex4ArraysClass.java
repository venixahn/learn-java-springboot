// Exercise 4: printing an array directly vs. the java.util.Arrays helpers.
import java.util.Arrays;

public class Ex4ArraysClass {
    public static void main(String[] args) {
        int[] nums = {42, 7, 19, 3, 25};

        System.out.println("println(nums)    -> " + nums);
        System.out.println("Arrays.toString  -> " + Arrays.toString(nums));

        // binarySearch needs a sorted array; on unsorted data the result is meaningless
        System.out.println("binarySearch 42 (unsorted) -> " + Arrays.binarySearch(nums, 42));

        Arrays.sort(nums);                                  // sorts in place
        System.out.println("after sort       -> " + Arrays.toString(nums));
        System.out.println("binarySearch 42  -> " + Arrays.binarySearch(nums, 42));
        System.out.println("binarySearch 19  -> " + Arrays.binarySearch(nums, 19));
        System.out.println("binarySearch 20  -> " + Arrays.binarySearch(nums, 20));

        int[] bigger = Arrays.copyOf(nums, 7);              // extra slots get 0
        int[] smaller = Arrays.copyOf(nums, 2);             // cut off
        int[] middle = Arrays.copyOfRange(nums, 1, 4);      // index 1 up to, not including, 4
        System.out.println("copyOf(nums, 7)  -> " + Arrays.toString(bigger));
        System.out.println("copyOf(nums, 2)  -> " + Arrays.toString(smaller));
        System.out.println("copyOfRange 1..4 -> " + Arrays.toString(middle));

        char[] line = new char[10];
        Arrays.fill(line, '-');
        System.out.println("fill with '-'    -> " + new String(line));

        String[] words = {"pear", "Apple", "banana", "apple"};
        Arrays.sort(words);                                 // uppercase sorts before lowercase
        System.out.println("sorted words     -> " + Arrays.toString(words));

        System.out.println("equals           -> " + Arrays.equals(new int[] {1, 2}, new int[] {1, 2}));
    }
}
