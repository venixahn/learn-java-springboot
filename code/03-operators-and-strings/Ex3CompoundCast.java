// Exercise 3: compound assignment (+=, -=, ...) hides a cast.
//
// Broken version:
//     byte b = 10;
//     b = b + 1;
// javac says:
//     Ex3CompoundCast.java:17: error: incompatible types: possible lossy conversion from int to byte
//             b = b + 1;
//                   ^
//     1 error
//
// b + 1 is an int (lesson 02: arithmetic promotes to int), and an int doesn't
// fit in a byte without a cast. b += 1 means b = (byte) (b + 1), so it compiles.
public class Ex3CompoundCast {
    public static void main(String[] args) {
        byte b = 10;
        b = (byte) (b + 1);   // fixed: explicit cast
        b += 1;               // same thing, cast included automatically
        System.out.println("b = " + b);

        // The hidden cast can also hide overflow
        byte max = 127;
        max += 1;
        System.out.println("127 += 1 as a byte -> " + max);

        // ...and silently drop decimals
        int total = 10;
        total += 2.9;         // total = (int) (10 + 2.9)
        System.out.println("10 += 2.9 as an int -> " + total);
    }
}
