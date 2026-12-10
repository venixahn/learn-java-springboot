// Exercise 1: what javac produces, and what the JIT does with it.
// `javap -c -cp out Ex1Bytecode` shows the bytecode of square() and sumOfSquares().
// Run with -XX:+PrintCompilation to watch the JIT compile the hot methods:
//   java -XX:+PrintCompilation -cp out Ex1Bytecode | grep -E "Ex1Bytecode|result"
public class Ex1Bytecode {
    static int square(int x) {
        return x * x;
    }

    static long sumOfSquares(int n) {
        long total = 0;
        for (int i = 1; i <= n; i++) {
            total += square(i);
        }
        return total;
    }

    public static void main(String[] args) {
        long result = 0;
        for (int round = 0; round < 2_000; round++) {   // call it often: it becomes "hot"
            result = sumOfSquares(1_000);
        }
        System.out.println("result: " + result);
    }
}
