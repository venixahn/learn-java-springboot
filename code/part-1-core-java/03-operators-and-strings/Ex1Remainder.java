// Exercise 1: the remainder operator %, including negative operands.
//
// The sign of a % b always follows the LEFT operand (a).
// Math.floorMod gives a result with the sign of the RIGHT operand instead.
public class Ex1Remainder {
    public static void main(String[] args) {
        System.out.println(" 7 %  3 = " + (7 % 3));
        System.out.println("-7 %  3 = " + (-7 % 3));
        System.out.println(" 7 % -3 = " + (7 % -3));
        System.out.println("-7 % -3 = " + (-7 % -3));
        System.out.println("Math.floorMod(-7, 3) = " + Math.floorMod(-7, 3));

        // Odd/even check: "n % 2 == 1" misses negative odd numbers
        int n = -3;
        System.out.println("-3 % 2 == 1 -> " + (n % 2 == 1) + "   (wrong for negatives)");
        System.out.println("-3 % 2 != 0 -> " + (n % 2 != 0) + "    (works for any sign)");

        // % 10 peels off the last digit, / 10 drops it
        int number = 4_096;
        System.out.println("4096 % 10 = " + number % 10 + ", 4096 / 10 = " + number / 10);

        // % also works on doubles
        System.out.println("5.5 % 2 = " + 5.5 % 2);
    }
}
