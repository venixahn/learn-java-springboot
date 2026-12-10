// Exercise 5: break, continue, and labeled break.
//
// break    leaves the innermost loop (or switch) immediately.
// continue skips the rest of this pass and starts the next one.
// break label leaves the loop with that label, even from inside a nested loop.
public class Ex5BreakContinue {
    public static void main(String[] args) {
        System.out.print("continue skips multiples of 3: ");
        for (int i = 1; i <= 10; i++) {
            if (i % 3 == 0) {
                continue;
            }
            System.out.print(i + " ");
        }
        System.out.println();

        System.out.print("break at the first number from 22 whose square ends in 6: ");
        int n = 22;
        while (true) {                 // infinite loop: break is the only way out
            if (n * n % 10 == 6) {
                break;
            }
            n++;
        }
        System.out.println(n + " (" + n * n + ")");

        // Plain break only leaves the INNER loop: the outer loop keeps going
        System.out.println("plain break:");
        for (int row = 1; row <= 3; row++) {
            for (int col = 1; col <= 3; col++) {
                if (col == 2) {
                    break;
                }
                System.out.println("  row " + row + ", col " + col);
            }
        }

        // Labeled break leaves BOTH loops
        System.out.println("labeled break:");
        grid:
        for (int row = 1; row <= 3; row++) {
            for (int col = 1; col <= 3; col++) {
                if (col == 2) {
                    break grid;
                }
                System.out.println("  row " + row + ", col " + col);
            }
        }

        // Labeled continue jumps to the next pass of the OUTER loop
        System.out.println("labeled continue:");
        rows:
        for (int row = 1; row <= 3; row++) {
            System.out.print("  row " + row + ": ");
            for (int col = 1; col <= 3; col++) {
                if (col > row) {
                    System.out.println();
                    continue rows;     // skips the "(full)" line below
                }
                System.out.print("*");
            }
            System.out.println(" (full)");
        }
    }
}
