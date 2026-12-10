// Exercise 6: arrays you've been using all along: String[] args,
// the result of String.split, and varargs parameters.
// Run it as: java -cp out Ex6SplitVarargs red green blue
import java.util.Arrays;

public class Ex6SplitVarargs {
    public static void main(String[] args) {
        System.out.println("args = " + Arrays.toString(args) + " (length " + args.length + ")");

        String[] parts = "2026-12-08".split("-");
        System.out.println("split(\"-\")  -> " + Arrays.toString(parts) + ", year = " + Integer.parseInt(parts[0]));

        String[] words = "one  two   three".split(" +");   // " +" means one or more spaces
        System.out.println("split(\" +\") -> " + Arrays.toString(words) + " (length " + words.length + ")");

        String[] oneSpace = "one  two".split(" ");
        System.out.println("split(\" \")  -> " + Arrays.toString(oneSpace) + " (length " + oneSpace.length + ")");

        System.out.println("sum()           = " + sum());
        System.out.println("sum(5)          = " + sum(5));
        System.out.println("sum(1, 2, 3, 4) = " + sum(1, 2, 3, 4));
        System.out.println("sum(new int[] {10, 20}) = " + sum(new int[] {10, 20}));
        System.out.println("describe(\"a\", \"b\") -> " + describe("a", "b"));
        System.out.println("describe()         -> " + describe());

        System.out.println(String.join(" | ", parts));
    }

    // int... numbers is really an int[]: Java builds the array from the arguments
    static int sum(int... numbers) {
        int total = 0;
        for (int n : numbers) {
            total += n;
        }
        return total;
    }

    static String describe(String... words) {
        return "String[] of length " + words.length + ": " + Arrays.toString(words);
    }
}
