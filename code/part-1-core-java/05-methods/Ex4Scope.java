// Exercise 4: a local variable lives only inside the block { } that declares it.
//
// Broken version: replacing line 20 (the lastDoubled println) with
//     System.out.println("doubled = " + doubled);
// javac says:
//     Ex4Scope.java:20: error: cannot find symbol
//             System.out.println("doubled = " + doubled);
//                                               ^
//       symbol:   variable doubled
//       location: class Ex4Scope
//     1 error
public class Ex4Scope {
    public static void main(String[] args) {
        int count = 3;                       // main's count
        int lastDoubled = 0;                 // declared outside the loop so it survives it
        for (int i = 0; i < count; i++) {
            int doubled = i * 2;             // a new doubled each time round, gone after }
            lastDoubled = doubled;
        }
        System.out.println("lastDoubled = " + lastDoubled);

        System.out.println("triple(count) = " + triple(count));
        System.out.println("main's count is still " + count);
    }

    // This count is a different variable that just has the same name:
    // each method has its own local variables.
    static int triple(int value) {
        int count = value * 3;
        return count;
    }
}
