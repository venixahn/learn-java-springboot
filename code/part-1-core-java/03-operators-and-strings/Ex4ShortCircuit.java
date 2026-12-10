// Exercise 4: && and || short-circuit; & and | always evaluate both sides.
//
// With &&, if the left side is false the right side is skipped,
// because the answer is already false.
public class Ex4ShortCircuit {
    public static void main(String[] args) {
        int count = 0;
        int total = 50;

        // count != 0 is false, so total / count is never evaluated
        boolean safe = count != 0 && total / count > 10;
        System.out.println("&&  -> " + safe);

        // & evaluates both sides, so the division by zero happens
        try {
            boolean unsafe = count != 0 & total / count > 10;
            System.out.println("&   -> " + unsafe);
        } catch (ArithmeticException e) {
            System.out.println("&   -> " + e);
        }

        // || skips the right side when the left side is already true
        int calls = 0;
        boolean result = true || ++calls > 0;
        System.out.println("||  -> " + result + ", right side ran " + calls + " time(s)");

        boolean result2 = true | ++calls > 0;
        System.out.println("|   -> " + result2 + ", right side ran " + calls + " time(s)");

        // ^ is exclusive or: true when exactly one side is true
        System.out.println("true ^ false -> " + (true ^ false));
        System.out.println("true ^ true  -> " + (true ^ true));
    }
}
