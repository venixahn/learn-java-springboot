// Exercise 4: the four loop kinds side by side.
//
// while and for check the condition BEFORE each pass.
// do-while checks it AFTER, so its body always runs at least once.
public class Ex4LoopKinds {
    public static void main(String[] args) {
        System.out.print("while:        ");
        int i = 1;
        while (i <= 5) {
            System.out.print(i + " ");
            i++;
        }
        System.out.println();

        System.out.print("do-while:     ");
        int j = 1;
        do {
            System.out.print(j + " ");
            j++;
        } while (j <= 5);
        System.out.println();

        System.out.print("for:          ");
        for (int k = 1; k <= 5; k++) {
            System.out.print(k + " ");
        }
        System.out.println();

        // enhanced for: visits each element in order (arrays are lesson 06)
        System.out.print("enhanced for: ");
        int[] numbers = {1, 2, 3, 4, 5};
        for (int n : numbers) {
            System.out.print(n + " ");
        }
        System.out.println();

        // When the condition is false from the start:
        int start = 10;
        int runs = 0;
        while (start <= 5) {         // 10 <= 5 is false right away
            runs++;
        }
        System.out.println("while with a false condition ran " + runs + " time(s)");

        runs = 0;
        do {
            runs++;
        } while (start <= 5);
        System.out.println("do-while with a false condition ran " + runs + " time(s)");

        // for counting down, with a step of 2
        System.out.print("countdown by 2: ");
        for (int k = 10; k > 0; k -= 2) {
            System.out.print(k + " ");
        }
        System.out.println();
    }
}
