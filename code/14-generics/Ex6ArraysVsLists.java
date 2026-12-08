// Exercise 6: arrays are covariant (a String[] IS an Object[]), so a wrong
// store compiles and fails at run time with ArrayStoreException. Generic
// lists are invariant, so the same mistake is a compile error.
//
// Broken version (an extra line in main, the list version of the array trick):
//     List<Object> objectList = stringList;
// javac says:
//     Ex6ArraysVsLists.java:28: error: incompatible types: List<String> cannot be converted to List<Object>
//             List<Object> objectList = stringList;
//                                       ^
//     1 error
import java.util.ArrayList;
import java.util.List;

public class Ex6ArraysVsLists {
    public static void main(String[] args) {
        String[] strings = {"a", "b"};
        Object[] objects = strings;              // compiles: arrays are covariant
        objects[0] = "c";                        // fine: it's a String
        System.out.println("strings[0] = " + strings[0]);
        try {
            objects[1] = 42;                     // compiles, but the array is a String[]
        } catch (ArrayStoreException e) {
            System.out.println("objects[1] = 42 -> " + e);
        }

        List<String> stringList = new ArrayList<>(List.of("a", "b"));
        List<?> anyList = stringList;            // allowed: a list of "some type"
        System.out.println("anyList.get(0) = " + anyList.get(0) + ", size " + anyList.size());
        List<? extends Object> readOnly = stringList;
        Object first = readOnly.get(0);
        System.out.println("read through ? extends Object: " + first);
    }
}
