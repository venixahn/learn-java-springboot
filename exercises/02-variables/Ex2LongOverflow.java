// Exercise 2: what is Long.MAX_VALUE + 1?
public class Ex2LongOverflow {
    public static void main(String[] args) {
        long max = Long.MAX_VALUE;
        System.out.println("Long.MAX_VALUE     = " + max);
        System.out.println("Long.MAX_VALUE + 1 = " + (max + 1));          // wraps to MIN_VALUE
        System.out.println("Long.MIN_VALUE     = " + Long.MIN_VALUE);

        // The safe way: Math.addExact throws instead of silently wrapping
        try {
            Math.addExact(max, 1L);
        } catch (ArithmeticException e) {
            System.out.println("Math.addExact      -> " + e);
        }
    }
}
