// Exercise 5: a lambda may use local variables from the enclosing method,
// but only if they are final or effectively final (never reassigned).
// Fields are different: a lambda reaches them through `this`, and `this`
// means the enclosing object, unlike in an anonymous class.
//
// Broken version 1 (in main, reassigning a captured local):
//     Supplier<String> hello = () -> greeting + ", world";
//     greeting = "Hi";
// javac says:
//     Ex5Capturing.java:32: error: local variables referenced from a lambda expression must be final or effectively final
//             Supplier<String> hello = () -> greeting + ", world";
//                                            ^
//     1 error
//
// Broken version 2 (in main, capturing the classic for counter):
//     tasks.add(() -> "number " + i);
// javac says:
//     Ex5Capturing.java:47: error: local variables referenced from a lambda expression must be final or effectively final
//                 tasks.add(() -> "number " + i);
//                                             ^
//     1 error
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class Ex5Capturing {
    private final String name = "the Ex5Capturing object";
    private int clicks = 0;                      // a field: may change, even from a lambda

    public static void main(String[] args) {
        String greeting = "Hello";               // never reassigned: effectively final
        Supplier<String> hello = () -> greeting + ", world";
        System.out.println(hello.get());

        // The lambda keeps the value after the method's local is gone.
        Supplier<String> later = makeLater();
        System.out.println(later.get());

        // A for-each variable is a new variable each round, so it can be captured.
        List<Supplier<String>> tasks = new ArrayList<>();
        for (String w : List.of("a", "b", "c")) {
            tasks.add(() -> "task " + w);
        }
        // A classic for counter changes (i++), so copy it into a fresh local first.
        for (int i = 0; i < 2; i++) {
            int copy = i;
            tasks.add(() -> "number " + copy);
        }
        List<String> results = new ArrayList<>();
        for (Supplier<String> t : tasks) {
            results.add(t.get());
        }
        System.out.println(String.join(", ", results));

        new Ex5Capturing().compareThis();
    }

    static Supplier<String> makeLater() {
        int code = 7;
        return () -> "code " + code + " outlived makeLater()";
    }

    void compareThis() {
        Runnable lambda = () -> {
            clicks++;                                   // fine: a field, via this
            System.out.println("lambda    this = " + this);
        };
        Runnable anonymous = new Runnable() {
            @Override
            public void run() {
                System.out.println("anonymous this = " + this);
            }

            @Override
            public String toString() {
                return "the anonymous Runnable";
            }
        };
        lambda.run();
        lambda.run();
        anonymous.run();
        System.out.println("clicks = " + clicks);
    }

    @Override
    public String toString() {
        return name;
    }
}
