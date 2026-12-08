// Exercise 2: the enhanced for gives you a COPY of each element in a loop
// variable, so assigning to that variable doesn't change the array.
// To change elements (or to know the position), use the classic for.
import java.util.Arrays;

public class Ex2ForVsForEach {
    public static void main(String[] args) {
        int[] nums = {1, 2, 3, 4};

        for (int n : nums) {
            n = n * 10;               // only changes the local variable n
        }
        System.out.println("after enhanced for: " + Arrays.toString(nums));

        for (int i = 0; i < nums.length; i++) {
            nums[i] = nums[i] * 10;   // writes into the array itself
        }
        System.out.println("after classic for:  " + Arrays.toString(nums));

        // Needing the index: find the position of the largest value
        int[] temps = {12, 18, 25, 21, 9};
        int maxIndex = 0;
        for (int i = 1; i < temps.length; i++) {
            if (temps[i] > temps[maxIndex]) {
                maxIndex = i;
            }
        }
        System.out.println("max " + temps[maxIndex] + " at index " + maxIndex);

        // Walking backwards also needs the index
        StringBuilder sb = new StringBuilder();
        for (int i = temps.length - 1; i >= 0; i--) {
            sb.append(temps[i]).append(' ');
        }
        System.out.println("reversed: " + sb.toString().strip());

        // Just reading every value: the enhanced for is the cleanest
        int sum = 0;
        for (int t : temps) {
            sum += t;
        }
        System.out.println("sum = " + sum);
    }
}
