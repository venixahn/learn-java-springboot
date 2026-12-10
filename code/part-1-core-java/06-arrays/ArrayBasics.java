import java.util.Arrays;

public class ArrayBasics {
    public static void main(String[] args) {
        // Three ways to get an array
        int[] scores = new int[5];               // 5 slots, all 0
        String[] days = {"Mon", "Tue", "Wed"};   // initializer: length 3
        double[] prices = new double[] {1.5, 2.25, 0.99};

        scores[0] = 90;
        scores[1] = 72;
        scores[4] = 85;

        System.out.println("scores length: " + scores.length);
        System.out.println("scores:        " + Arrays.toString(scores));
        System.out.println("first day:     " + days[0]);
        System.out.println("last day:      " + days[days.length - 1]);

        // Classic for: you have the index
        for (int i = 0; i < prices.length; i++) {
            System.out.println("prices[" + i + "] = " + prices[i]);
        }

        // Enhanced for: just the values
        double total = 0;
        for (double p : prices) {
            total += p;
        }
        System.out.println("total:         " + total);

        // Arrays are objects: b is a second reference to the SAME array
        int[] a = {1, 2, 3};
        int[] b = a;
        b[0] = 99;
        System.out.println("a after b[0] = 99: " + Arrays.toString(a));

        int[] c = Arrays.copyOf(a, a.length);   // a real copy
        System.out.println("a == b: " + (a == b) + ", a == c: " + (a == c)
                + ", Arrays.equals(a, c): " + Arrays.equals(a, c));
        c[0] = -1;
        System.out.println("a after c[0] = -1: " + Arrays.toString(a));
    }
}
