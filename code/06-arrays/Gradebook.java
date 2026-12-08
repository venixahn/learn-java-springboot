import java.util.Arrays;

public class Gradebook {
    public static void main(String[] args) {
        String[] names = "Ada,Linus,Grace".split(",");
        int[][] grades = {
            {90, 85, 77},       // Ada
            {60, 70, 80},       // Linus
            {95, 100, 98}       // Grace
        };

        System.out.println("Raw: " + Arrays.deepToString(grades));

        for (int row = 0; row < grades.length; row++) {
            int[] g = grades[row];
            int[] sorted = Arrays.copyOf(g, g.length);   // sort a copy, keep the original order
            Arrays.sort(sorted);
            System.out.printf("%-6s %s avg %.1f, best %d%n",
                    names[row], Arrays.toString(g), average(g), sorted[sorted.length - 1]);
        }

        bonus(grades[1], 5);    // the method changes Linus's row in place
        System.out.println("Linus after bonus: " + Arrays.toString(grades[1]));

        System.out.println("Overall avg: " + String.format("%.2f", average(flatten(grades))));
    }

    static double average(int... values) {   // varargs: values is an int[]
        int sum = 0;
        for (int v : values) {
            sum += v;
        }
        return (double) sum / values.length;
    }

    static void bonus(int[] row, int points) {
        for (int i = 0; i < row.length; i++) {
            row[i] = Math.min(100, row[i] + points);
        }
    }

    static int[] flatten(int[][] grid) {
        int count = 0;
        for (int[] row : grid) {
            count += row.length;
        }
        int[] flat = new int[count];
        int next = 0;
        for (int[] row : grid) {
            for (int v : row) {
                flat[next++] = v;
            }
        }
        return flat;
    }
}
