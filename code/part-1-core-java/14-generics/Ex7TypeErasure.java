// Exercise 7: type erasure. Type arguments are checked by the compiler and
// then erased: at run time a List<String> and a List<Integer> are both just
// an ArrayList. So the JVM can't create a T, test for List<String>, or hold
// primitives as type arguments.
//
// Broken version 1 (in Ex7Factory, creating a T):
//     return new T();
// javac says:
//     Ex7TypeErasure.java:46: error: unexpected type
//             return new T();
//                        ^
//       required: class
//       found:    type parameter T
//       where T is a type-variable:
//         T extends Object declared in class Ex7Factory
//     1 error
//
// Broken version 2 (an extra line in describe(), testing a type argument):
//     if (o instanceof List<String>) { return "a list of strings"; }
// javac says:
//     Ex7TypeErasure.java:52: error: Object cannot be safely cast to List<String>
//             if (o instanceof List<String>) { return "a list of strings"; }
//                 ^
//     1 error
//
// Broken version 3 (an extra line in main, a primitive type argument):
//     List<int> counts = new ArrayList<>();
// javac says:
//     Ex7TypeErasure.java:65: error: unexpected type
//             List<int> counts = new ArrayList<>();
//                  ^
//       required: reference
//       found:    int
//     1 error
import java.util.ArrayList;
import java.util.List;

class Ex7Factory<T> {
    private final T prototype;

    Ex7Factory(T prototype) {                  // the caller supplies the T
        this.prototype = prototype;
    }

    T make() {
        return prototype;
    }
}

public class Ex7TypeErasure {
    static String describe(Object o) {
        if (o instanceof List<?> list) {       // List<?> is allowed: "a list of something"
            return "a list of " + list.size() + " elements";
        }
        return "not a list";
    }

    public static void main(String[] args) {
        List<String> words = new ArrayList<>(List.of("x", "y"));
        List<Integer> numbers = new ArrayList<>(List.of(1, 2, 3));
        System.out.println("same class at run time: " + (words.getClass() == numbers.getClass()));
        System.out.println("class name: " + words.getClass().getName());
        System.out.println(describe(words) + " / " + describe(numbers) + " / " + describe("hi"));

        List<Integer> counts = new ArrayList<>();   // Integer, not int
        counts.add(5);                              // autoboxing: int 5 -> Integer
        int c = counts.get(0);                      // unboxing: Integer -> int
        System.out.println("counts = " + counts + ", c + 1 = " + (c + 1));

        Ex7Factory<String> f = new Ex7Factory<>("template");
        System.out.println("factory makes: " + f.make());
    }
}
