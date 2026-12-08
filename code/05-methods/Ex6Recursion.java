// Exercise 6: recursion needs a base case, and every call uses stack space.
//
// Without a base case the calls never stop, and the stack runs out:
//     static int countDown(int n) {
//         return countDown(n - 1);
//     }
// throws java.lang.StackOverflowError
//
// (Here the error is caught only to keep the program going; catching
// is covered in lesson 12, and normally you don't catch StackOverflowError.)
public class Ex6Recursion {
    static int fibCalls = 0;   // a counter shared by all calls (static fields: lesson 08)
    static int depth = 0;

    public static void main(String[] args) {
        System.out.println("factorial(5)  = " + factorial(5));
        System.out.println("factorial(20) = " + factorial(20));
        System.out.println("factorial(21) = " + factorial(21) + "  (overflowed long)");

        fibCalls = 0;
        System.out.println("fib(20) = " + fib(20) + " took " + fibCalls + " calls");
        fibCalls = 0;
        System.out.println("fib(30) = " + fib(30) + " took " + fibCalls + " calls");
        System.out.println("fibLoop(30) = " + fibLoop(30) + " with one loop");

        try {
            countDown(3);
        } catch (StackOverflowError e) {
            System.out.println("countDown(3) -> " + e);
            System.out.println("more than 1,000 calls deep? " + (depth > 1_000));
        }
    }

    static long factorial(int n) {
        if (n <= 1) {
            return 1;                                // base case
        }
        return n * factorial(n - 1);                 // recursive case
    }

    static int fib(int n) {
        fibCalls++;
        if (n < 2) {
            return n;
        }
        return fib(n - 1) + fib(n - 2);              // two calls each time: the count explodes
    }

    static int fibLoop(int n) {
        int a = 0, b = 1;
        for (int i = 0; i < n; i++) {
            int next = a + b;
            a = b;
            b = next;
        }
        return a;
    }

    static int countDown(int n) {
        depth++;
        return countDown(n - 1);                     // no base case
    }
}
