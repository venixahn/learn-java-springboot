// Exercise 7: variable scope in blocks and loops.
//
// A variable exists from its declaration to the end of the { } block it was
// declared in. A for loop's variable belongs to the loop only.
//
// Broken version 1 (using the loop variable after the loop):
//     for (int i = 0; i < 3; i++) { ... }
//     System.out.println(i);
// javac says:
//     Ex7Scope.java:31: error: cannot find symbol
//             System.out.println("Last i: " + i);
//                                             ^
//       symbol:   variable i
//       location: class Ex7Scope
//     1 error
//
// Broken version 2 (redeclaring an outer variable inside a block):
//     int total = 0;
//     for (...) { int total = k; }
// javac says:
//     Ex7Scope.java:35: error: variable total is already defined in method main(String[])
//                 int total = k;
//                     ^
//     1 error
public class Ex7Scope {
    public static void main(String[] args) {
        int last = -1;                    // declared OUTSIDE the loop, so it survives it
        for (int i = 0; i < 3; i++) {
            last = i;
        }
        System.out.println("Last i: " + last);   // fixed: was println("Last i: " + i)

        int total = 0;
        for (int k = 1; k <= 4; k++) {
            total += k;                   // fixed: was int total = k;
        }
        System.out.println("Total: " + total);

        // Separate loops may reuse the same name: each i lives only in its own loop
        for (int i = 0; i < 2; i++) {
            System.out.println("first loop, i = " + i);
        }
        for (int i = 10; i < 12; i++) {
            System.out.println("second loop, i = " + i);
        }

        // A variable declared inside the body is created fresh on every pass
        for (int pass = 1; pass <= 3; pass++) {
            int counter = 0;
            counter++;
            System.out.println("pass " + pass + ": counter = " + counter);
        }

        // Blocks inside if work the same way
        int age = 20;
        if (age >= 18) {
            String status = "adult";
            System.out.println("Status: " + status);
        }
        // status no longer exists here
    }
}
