// Exercise 1: the same behaviour written three ways (anonymous class,
// full lambda, short lambda), then the other lambda syntax forms:
// no parameters, two parameters, declared types, var, and a block body.
public class Ex1AnonymousToLambda {
    public static void main(String[] args) {
        // Step 1: an anonymous class (lesson 10)
        Ex1Check step1 = new Ex1Check() {
            @Override
            public boolean test(int n) {
                return n > 10;
            }
        };
        // Step 2: keep only the parameter list and the body
        Ex1Check step2 = (int n) -> {
            return n > 10;
        };
        // Step 3: drop the type, the parentheses, the braces and the return
        Ex1Check step3 = n -> n > 10;

        for (int n : new int[] {5, 42}) {
            System.out.println(n + ": " + step1.test(n) + " " + step2.test(n) + " " + step3.test(n));
        }

        Ex1Greeter hello = () -> "hello";                         // no parameters: ()
        Ex1Adder plus = (a, b) -> a + b;                          // two parameters: (a, b)
        Ex1Adder typed = (int a, int b) -> a + b;                 // declared types: all or none
        Ex1Adder withVar = (var a, var b) -> a + b;               // var: all or none too
        Ex1Adder maxOf = (a, b) -> {                              // block body: needs return
            if (a > b) {
                return a;
            }
            return b;
        };

        System.out.println(hello.greet());
        System.out.println(plus.add(2, 3) + " " + typed.add(2, 3) + " "
                + withVar.add(2, 3) + " " + maxOf.add(2, 3));
        System.out.println("anonymous class: " + step1.getClass().getName());
        String lambdaClass = step3.getClass().getName();         // made at run time
        System.out.println("lambda class:    "
                + lambdaClass.substring(0, lambdaClass.indexOf("$$Lambda") + 8) + "...");
    }
}

@FunctionalInterface
interface Ex1Check {
    boolean test(int n);
}

@FunctionalInterface
interface Ex1Greeter {
    String greet();
}

@FunctionalInterface
interface Ex1Adder {
    int add(int a, int b);
}
