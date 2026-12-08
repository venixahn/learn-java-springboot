// Exercise 4: `int x = 10L;` does not compile. Fix it with a cast.
//
// Broken version:
//     int x = 10L;
// javac says:
//     error: incompatible types: possible lossy conversion from long to int
public class Ex4NarrowingCast {
    public static void main(String[] args) {
        int x = (int) 10L;   // fixed: explicit narrowing cast
        System.out.println("x = " + x);

        // The cast is "safe" only when the value fits. Here it doesn't:
        long tooBig = 5_000_000_000L;
        int truncated = (int) tooBig;
        System.out.println("(int) 5_000_000_000L = " + truncated + "  <- data lost!");

        // Math.toIntExact refuses instead of silently losing data
        try {
            Math.toIntExact(tooBig);
        } catch (ArithmeticException e) {
            System.out.println("Math.toIntExact      -> " + e);
        }
    }
}
