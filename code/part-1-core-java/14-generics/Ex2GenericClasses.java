// Exercise 2: a generic class Ex2Box<T> and a generic record Ex2Pair<A, B>.
// The type parameter is filled in where the type is used, and the diamond <>
// lets the compiler copy it from the left-hand side.
//
// Broken version (an extra line in main, reading a Box<String> as an Integer):
//     Integer n = word.get();
// javac says:
//     Ex2GenericClasses.java:44: error: incompatible types: String cannot be converted to Integer
//             Integer n = word.get();
//                                 ^
//     1 error
class Ex2Box<T> {
    private T value;

    Ex2Box(T value) {
        this.value = value;
    }

    T get() {
        return value;
    }

    void set(T value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return "Box(" + value + ")";
    }
}

record Ex2Pair<A, B>(A first, B second) {
    Ex2Pair<B, A> swap() {                        // the types swap places too
        return new Ex2Pair<>(second, first);
    }
}

public class Ex2GenericClasses {
    public static void main(String[] args) {
        Ex2Box<String> word = new Ex2Box<>("hello");      // diamond: <String> inferred
        Ex2Box<Integer> number = new Ex2Box<>(41);
        String w = word.get();                             // no cast needed
        number.set(number.get() + 1);                      // unboxing, then boxing
        System.out.println(word + " " + w.toUpperCase());
        System.out.println(number + " " + (number.get() * 2));

        Ex2Pair<String, Integer> entry = new Ex2Pair<>("apples", 3);
        Ex2Pair<Integer, String> swapped = entry.swap();
        System.out.println(entry + " -> first is a String: " + entry.first().length() + " letters");
        System.out.println(swapped + " -> first is an Integer: " + (swapped.first() + 10));

        Ex2Box<Ex2Pair<String, Double>> nested = new Ex2Box<>(new Ex2Pair<>("pi", 3.14159));
        System.out.println(nested + ", second = " + nested.get().second());
    }
}
