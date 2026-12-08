// Exercise 1: the dangling-else trap.
//
// An else always belongs to the NEAREST if that doesn't have an else yet,
// no matter how the code is indented. Braces make the intent explicit.
public class Ex1DanglingElse {
    public static void main(String[] args) {
        int temperature = 5;
        boolean raining = false;

        System.out.println("Without braces:");
        if (temperature > 20)
            if (raining)
                System.out.println("  warm rain");
        else                                       // looks like it pairs with the first if...
            System.out.println("  it's cold");    // ...but it pairs with if (raining)
        System.out.println("  (end of unbraced if)");

        System.out.println("With braces:");
        if (temperature > 20) {
            if (raining) {
                System.out.println("  warm rain");
            }
        } else {
            System.out.println("  it's cold");
        }

        // Without braces, only ONE statement belongs to the if
        int bonus = 0;
        int score = 40;
        if (score > 90)
            System.out.println("  great score!");
            bonus = 100;                           // always runs: not part of the if
        System.out.println("Bonus for score 40: " + bonus);
    }
}
