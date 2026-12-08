// A small grade report built from small static methods.
// Each method does one job; main just calls them in order.
public class Methods {
    public static void main(String[] args) {
        printReport("Ada", 92, 88, 95);
        printReport("Linus", 71, 64, 58, 80);
        printReport("Grace");                       // no scores at all
        System.out.println("Best of all: " + Math.max(best(92, 88, 95), best(71, 64, 58, 80)));
    }

    // void: does something (prints) and gives nothing back
    static void printReport(String name, int... scores) {
        if (scores.length == 0) {
            System.out.println(name + ": no scores yet");
            return;                                  // early return: nothing else to do
        }
        double avg = average(scores);
        System.out.printf("%-6s avg %5.1f  best %3d  grade %s%n",
                name, avg, best(scores), letter(avg));
    }

    static int sum(int... nums) {
        int total = 0;
        for (int n : nums) {                         // for-each over the values (arrays: lesson 06)
            total += n;
        }
        return total;
    }

    static double average(int... nums) {
        return (double) sum(nums) / nums.length;     // a method calling another method
    }

    static int best(int... nums) {
        int max = Integer.MIN_VALUE;
        for (int n : nums) {
            max = Math.max(max, n);                  // a static method of another class
        }
        return max;
    }

    static String letter(double avg) {
        if (avg >= 90) return "A";                   // each return ends the method
        if (avg >= 80) return "B";
        if (avg >= 70) return "C";
        return "F";
    }
}
