// Exercise 2: a lambda has no type of its own. It takes the type of its
// target: the variable, parameter or return type it is assigned to, which
// must be a functional interface.
//
// Broken version 1 (in main, a lambda assigned to Object without a cast):
//     Object o = x -> x + "?";
// javac says:
//     Ex2TargetType.java:41: error: incompatible types: Object is not a functional interface
//             Object o = x -> x + "?";
//                        ^
//     1 error
//
// Broken version 2 (in main, a target with two abstract methods):
//     Ex2Shape s = () -> 1.0;
// javac says:
//     Ex2TargetType.java:36: error: incompatible types: Ex2Shape is not a functional interface
//             Ex2Shape s = () -> 1.0;
//                          ^
//         multiple non-overriding abstract methods found in interface Ex2Shape
//     1 error
//
// Broken version 3 (in main, var gives no target at all):
//     var f = x -> x * 2;
// javac says:
//     Ex2TargetType.java:36: error: cannot infer type for local variable f
//             var f = x -> x * 2;
//                 ^
//       (lambda expression needs an explicit target-type)
//     1 error
public class Ex2TargetType {
    public static void main(String[] args) {
        // One lambda text, two targets, two different types:
        Ex2IntOp doubler = x -> x * 2;
        Ex2TextOp shout = x -> x + "!";
        System.out.println(doubler.apply(21) + " " + shout.apply("hi"));

        // The target can be a method parameter: run(...) expects an Ex2IntOp.
        System.out.println(run(x -> x - 1, 10));

        // Object is not a functional interface; a cast gives the lambda a target.
        Object o = (Ex2TextOp) x -> x + "?";
        System.out.println(o instanceof Ex2TextOp);
        System.out.println(((Ex2TextOp) o).apply("really"));
    }

    static int run(Ex2IntOp op, int value) {
        return op.apply(value);
    }
}

@FunctionalInterface
interface Ex2IntOp {
    int apply(int x);
}

@FunctionalInterface
interface Ex2TextOp {
    String apply(String x);
}

interface Ex2Shape {                                // two abstract methods:
    double area();                                  // NOT a functional interface
    double perimeter();
}
