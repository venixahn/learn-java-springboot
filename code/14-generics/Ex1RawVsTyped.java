// Exercise 1: a raw List (the pre-Java-5 style) accepts anything, so a wrong
// element is only found at run time, by a cast. List<String> finds it at
// compile time instead.
//
// Broken version (in main, an Integer added to the typed list):
//     typed.add(42);
// javac says:
//     Ex1RawVsTyped.java:33: error: incompatible types: int cannot be converted to String
//             typed.add(42);
//                       ^
//     1 error
import java.util.ArrayList;
import java.util.List;

public class Ex1RawVsTyped {
    public static void main(String[] args) {
        List raw = new ArrayList();               // raw type: no <...> at all
        raw.add("Ada");
        raw.add(42);                              // compiles: anything goes in
        System.out.println("raw list: " + raw);

        String first = (String) raw.get(0);       // every read needs a cast
        System.out.println("first: " + first);
        try {
            String second = (String) raw.get(1);  // the 42 is found only here
            System.out.println("second: " + second);
        } catch (ClassCastException e) {
            System.out.println("cast of element 1 -> " + e);
        }

        List<String> typed = new ArrayList<>();
        typed.add("Ada");
        typed.add("Grace");
        String name = typed.get(1);               // no cast: the compiler knows
        System.out.println("typed list: " + typed + ", get(1) = " + name);
        System.out.println("length of get(1): " + typed.get(1).length());
    }
}
