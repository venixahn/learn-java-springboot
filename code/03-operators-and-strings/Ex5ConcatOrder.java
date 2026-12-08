// Exercise 5: + is evaluated left to right. It adds numbers until it meets
// a String; from then on, every + joins text.
public class Ex5ConcatOrder {
    public static void main(String[] args) {
        System.out.println(1 + 2 + "3");        // (1 + 2) + "3"   -> "33"
        System.out.println("1" + 2 + 3);        // ("1" + 2) + 3   -> "123"
        System.out.println("1" + (2 + 3));      // parentheses first -> "15"
        System.out.println(1 + 2 + "3" + 4 + 5);

        // char + char is number addition ('a' is 97, 'b' is 98)
        System.out.println('a' + 'b');
        System.out.println("" + 'a' + 'b');

        int apples = 2, pears = 3;
        System.out.println("Fruit: " + apples + pears);
        System.out.println("Fruit: " + (apples + pears));

        // Other operators bind tighter than +, so these need no parentheses
        System.out.println("Product: " + apples * pears);
        System.out.println("Half: " + pears / 2.0);
    }
}
