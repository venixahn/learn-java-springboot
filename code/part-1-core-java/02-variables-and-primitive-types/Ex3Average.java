// Exercise 3: average of 5, 6 and 8 should be 6.333..., not 6.
public class Ex3Average {
    public static void main(String[] args) {
        int a = 5, b = 6, c = 8;

        int wrong = (a + b + c) / 3;            // int / int -> int: remainder thrown away
        double stillWrong = (a + b + c) / 3;    // division already happened as int, THEN widened
        double right = (a + b + c) / 3.0;       // int / double -> double
        double alsoRight = (double) (a + b + c) / 3; // cast BEFORE dividing

        System.out.println("(a + b + c) / 3          -> " + wrong);
        System.out.println("double = (a + b + c) / 3 -> " + stillWrong);
        System.out.println("(a + b + c) / 3.0        -> " + right);
        System.out.println("(double) (a + b + c) / 3 -> " + alsoRight);
    }
}
