// Exercise 1: new arrays are filled with default values, and indexes run
// from 0 to length - 1. Anything outside that range fails at runtime.
import java.util.Arrays;

public class Ex1DefaultsAndBounds {
    public static void main(String[] args) {
        System.out.println("int[3]     -> " + Arrays.toString(new int[3]));
        System.out.println("double[3]  -> " + Arrays.toString(new double[3]));
        System.out.println("boolean[3] -> " + Arrays.toString(new boolean[3]));
        System.out.println("String[3]  -> " + Arrays.toString(new String[3]));
        char[] letters = new char[1];
        System.out.println("char[1]    -> " + (int) letters[0] + " as a number (the invisible char '\\u0000')");

        int[] empty = new int[0];
        System.out.println("new int[0].length = " + empty.length);

        int[] nums = {10, 20, 30};
        System.out.println("nums.length = " + nums.length + ", last = nums[" + (nums.length - 1) + "] = " + nums[nums.length - 1]);

        // try/catch lets the program keep going after the error (lesson 12)
        try {
            System.out.println(nums[3]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("nums[3]  -> " + e);
        }
        try {
            System.out.println(nums[-1]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("nums[-1] -> " + e);
        }
        try {
            int[] bad = new int[-1];
        } catch (NegativeArraySizeException e) {
            System.out.println("new int[-1] -> " + e);
        }
    }
}
