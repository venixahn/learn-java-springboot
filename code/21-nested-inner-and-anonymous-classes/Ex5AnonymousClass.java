// Exercise 5: anonymous classes. One expression declares a class and creates
// an object of it (a new one each time the expression runs). It can implement an interface, or extend a class and pass
// arguments to that class's constructor. Unlike a lambda it can have state,
// several methods, and its own 'this'.
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

abstract class Ex5Shape {
    private final String name;

    Ex5Shape(String name) {                             // the anonymous class calls this
        this.name = name;
    }

    abstract double area();

    String describe() {
        return name + " with area " + area();
    }
}

interface Ex5Listener {                                 // two abstract methods: no lambda
    void onStart(String job);
    void onFinish(String job);
}

public class Ex5AnonymousClass {
    private final String name = "the Ex5AnonymousClass object";

    void compareThis() {
        Runnable lambda = () -> System.out.println("lambda:    this = " + this);
        Runnable anonymous = new Runnable() {
            @Override
            public void run() {
                System.out.println("anonymous: this = " + this);
                System.out.println("anonymous: Ex5AnonymousClass.this = " + Ex5AnonymousClass.this);
            }

            @Override
            public String toString() {
                return "the anonymous Runnable";
            }
        };
        lambda.run();
        anonymous.run();
    }

    @Override
    public String toString() {
        return name;
    }

    public static void main(String[] args) {
        // 1. Implementing an interface (Comparator has one abstract method,
        //    so a lambda would do here too).
        Comparator<String> byLength = new Comparator<>() {
            @Override
            public int compare(String a, String b) {
                return Integer.compare(a.length(), b.length());
            }
        };
        List<String> words = new ArrayList<>(List.of("banana", "fig", "cherry", "kiwi"));
        words.sort(byLength);
        System.out.println("sorted by length: " + words);

        // 2. Extending an abstract class, with a constructor argument.
        double side = 3;
        Ex5Shape square = new Ex5Shape("square") {
            @Override
            double area() {
                return side * side;                     // captured: effectively final
            }
        };
        System.out.println(square.describe());

        // 3. Two methods plus state: a lambda can't do this.
        Ex5Listener logger = new Ex5Listener() {
            private int running = 0;

            @Override
            public void onStart(String job) {
                running++;
                System.out.println("start  " + job + " (running: " + running + ")");
            }

            @Override
            public void onFinish(String job) {
                running--;
                System.out.println("finish " + job + " (running: " + running + ")");
            }
        };
        logger.onStart("backup");
        logger.onStart("report");
        logger.onFinish("backup");

        // Neither of the last two can be a lambda:
        // Ex5Listener bad = job -> {};
        // error: incompatible types: Ex5Listener is not a functional interface
        //         Ex5Listener bad = job -> {};
        //                           ^
        //     multiple non-overriding abstract methods found in interface Ex5Listener
        // Ex5Shape bad2 = () -> 1.0;
        // error: incompatible types: Ex5Shape is not a functional interface
        //         Ex5Shape bad2 = () -> 1.0;
        //                         ^

        // 4. 'this' differs between a lambda and an anonymous class.
        new Ex5AnonymousClass().compareThis();

        // Each anonymous class gets a numbered name, in source order.
        System.out.println(byLength.getClass().getName() + ", " + square.getClass().getName()
                + ", " + logger.getClass().getName());
        System.out.println("isAnonymousClass: " + square.getClass().isAnonymousClass()
                + ", superclass: " + square.getClass().getSuperclass().getName());
    }
}
