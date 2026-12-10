// Exercise 4: a finally block runs however the try block ends: normally,
// with a caught exception, with an exception that keeps travelling up,
// and even with a return.
public class Ex4Finally {
    static void attempt(String label, int divisor) {
        System.out.println(label + ":");
        try {
            System.out.println("  try: 10 / " + divisor + " = " + (10 / divisor));
        } catch (ArithmeticException e) {
            System.out.println("  catch: " + e.getMessage());
        } finally {
            System.out.println("  finally");
        }
    }

    static void noCatchHere() {
        try {
            System.out.println("  try: about to fail");
            Integer.parseInt("oops");
        } finally {
            System.out.println("  finally (the exception keeps going up)");
        }
    }

    static String withReturn() {
        try {
            System.out.println("  try: return \"from try\"");
            return "from try";
        } finally {
            System.out.println("  finally runs before the method really returns");
        }
    }

    static int returnValueIsFixed() {
        int x = 1;
        try {
            return x;                    // the value 1 is decided here...
        } finally {
            x = 99;                      // ...so this doesn't change the result
        }
    }

    public static void main(String[] args) {
        attempt("normal", 2);
        attempt("caught", 0);

        System.out.println("not caught in the method:");
        try {
            noCatchHere();
        } catch (NumberFormatException e) {
            System.out.println("  main caught: " + e.getMessage());
        }

        System.out.println("with return:");
        System.out.println("  got: " + withReturn());
        System.out.println("returnValueIsFixed() = " + returnValueIsFixed());
    }
}
