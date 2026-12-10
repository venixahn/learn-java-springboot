// Exercise 2: prefix (++x) vs postfix (x++).
//
// Both add 1 to x. The difference is the VALUE of the expression:
//   x++ evaluates to the OLD value, ++x evaluates to the NEW value.
public class Ex2IncrementPuzzle {
    public static void main(String[] args) {
        int a = 5;
        int b = a++;          // b gets 5, then a becomes 6
        System.out.println("b = a++  -> b = " + b + ", a = " + a);

        int c = 5;
        int d = ++c;          // c becomes 6, then d gets 6
        System.out.println("d = ++c  -> d = " + d + ", c = " + c);

        // Left to right: x++ yields 3 (x is now 4), ++x makes x 5 and yields 5
        int x = 3;
        int y = x++ + ++x;
        System.out.println("x++ + ++x -> y = " + y + ", x = " + x);

        // The classic trap: i++ yields 5, then that 5 is assigned back to i
        int i = 5;
        i = i++;
        System.out.println("i = i++  -> i = " + i);

        // On its own line, i++ and ++i do the same thing
        int j = 5;
        j++;
        ++j;
        System.out.println("j++; ++j; -> j = " + j);
    }
}
