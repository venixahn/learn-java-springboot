// Exercise 6: a functional interface has exactly ONE abstract method.
// @FunctionalInterface asks javac to check that. Default and static methods
// don't count. Here it is implemented by a named class, by an anonymous
// class and, as a preview, by a one-line lambda (lambdas are lesson 15).
//
// Broken version (a second abstract method in Ex6Check):
//     @FunctionalInterface
//     interface Ex6Check {
//         boolean test(int n);
//         String label();
//         ...
// javac says:
//     Ex6FunctionalInterface.java:52: error: Unexpected @FunctionalInterface annotation
//     @FunctionalInterface
//     ^
//       Ex6Check is not a functional interface
//         multiple non-overriding abstract methods found in interface Ex6Check
//     ...plus one error each for the lambda and the two classes that lack
//     label(): "4 errors" in total.
public class Ex6FunctionalInterface {
    public static void main(String[] args) {
        int[] numbers = {2, 8, 15, 22, 42, 7};

        Ex6Check even = new Ex6IsEven();                 // a named class
        Ex6Check big = new Ex6Check() {                  // an anonymous class: declared and
            @Override                                    // instantiated in one expression
            public boolean test(int n) {
                return n > 10;
            }
        };
        Ex6Check small = n -> n < 10;                    // preview: a lambda (lesson 15)

        System.out.println("even:  " + count(numbers, even));
        System.out.println("big:   " + count(numbers, big));
        System.out.println("small: " + count(numbers, small));
        System.out.println(big.describe(15) + ", " + big.describe(7));
        System.out.println("anonymous class name: " + big.getClass().getName());
    }

    // This method only knows the contract, not who implements it.
    static int count(int[] values, Ex6Check check) {
        int hits = 0;
        for (int v : values) {
            if (check.test(v)) {
                hits++;
            }
        }
        return hits;
    }
}

@FunctionalInterface
interface Ex6Check {
    boolean test(int n);                                 // the single abstract method

    default String describe(int n) {                     // defaults are allowed
        return n + (test(n) ? " passes" : " fails");
    }
}

class Ex6IsEven implements Ex6Check {
    @Override
    public boolean test(int n) { return n % 2 == 0; }
}
