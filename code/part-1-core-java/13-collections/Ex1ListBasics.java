// Exercise 1: an ArrayList grows as you add to it. This shows add, get, set,
// remove, contains, indexOf and two ways to loop, plus the remove(int) versus
// remove(Object) trap with a List<Integer>.
//
// Broken version (in main, adding the wrong type):
//     names.add(42);
// javac says:
//     Ex1ListBasics.java:19: error: incompatible types: int cannot be converted to String
//             names.add(42);
//                       ^
//     Note: Some messages have been simplified; recompile with -Xdiags:verbose to get full output
//     1 error
import java.util.ArrayList;
import java.util.List;

public class Ex1ListBasics {
    public static void main(String[] args) {
        List<String> names = new ArrayList<>();     // starts empty
        names.add("Ada");                           // fixed: a String, not 42
        names.add("Linus");
        names.add("Grace");
        names.add(1, "Alan");                       // insert at index 1, the rest shift right
        System.out.println(names + ", size " + names.size());
        System.out.println("get(2) = " + names.get(2));

        String old = names.set(0, "Barbara");       // replace; returns the old element
        System.out.println("set(0, ...) replaced " + old + " -> " + names);
        System.out.println("contains(\"Grace\") = " + names.contains("Grace")
                + ", indexOf(\"Grace\") = " + names.indexOf("Grace")
                + ", indexOf(\"Bjarne\") = " + names.indexOf("Bjarne"));

        names.remove("Alan");                       // remove(Object): by value
        names.remove(0);                            // remove(int): by index
        System.out.println("after two removes: " + names);

        for (String n : names) {                    // for-each, as with arrays
            System.out.print(n + " ");
        }
        System.out.println();
        for (int i = 0; i < names.size(); i++) {    // size(), not length
            System.out.print(i + ":" + names.get(i) + " ");
        }
        System.out.println();

        try {
            names.get(5);
        } catch (IndexOutOfBoundsException e) {
            System.out.println("get(5) -> " + e);
        }

        // The trap: with a List<Integer>, remove(3) means "remove index 3".
        List<Integer> numbers = new ArrayList<>(List.of(5, 10, 3, 20));
        numbers.remove(3);                          // removes the element at index 3: 20
        System.out.println("remove(3)                  -> " + numbers);
        numbers.remove(Integer.valueOf(3));         // removes the value 3
        System.out.println("remove(Integer.valueOf(3)) -> " + numbers);
    }
}
