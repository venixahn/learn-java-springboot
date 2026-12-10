// Exercise 5: return ends the method immediately.
//
// Guard clauses return early for the special cases, so the main logic
// isn't buried inside nested ifs. Every path of a non-void method must return.
// Broken version (without the final return 0):
//     static int sign(int n) {
//         if (n > 0) {
//             return 1;
//         } else if (n < 0) {
//             return -1;
//         }
//     }
// javac says:
//     Ex5EarlyReturn.java:34: error: missing return statement
//         }
//         ^
//     1 error
public class Ex5EarlyReturn {
    public static void main(String[] args) {
        System.out.println("sign(-8) = " + sign(-8) + ", sign(0) = " + sign(0) + ", sign(42) = " + sign(42));
        System.out.println(ticketPrice(-1));
        System.out.println(ticketPrice(4));
        System.out.println(ticketPrice(30));
        System.out.println(ticketPrice(70));
        countTo(10);
    }

    static int sign(int n) {
        if (n > 0) {
            return 1;
        } else if (n < 0) {
            return -1;
        }
        return 0;                                    // fixed: the last path returns too
    }

    static String ticketPrice(int age) {
        if (age < 0) {
            return "age " + age + ": invalid";       // guard clause
        }
        if (age < 6) {
            return "age " + age + ": free";
        }
        int price = age >= 65 ? 6 : 12;
        return "age " + age + ": $" + price;
    }

    // return; in a void method just stops it (here: in the middle of a loop)
    static void countTo(int limit) {
        for (int i = 1; i <= limit; i++) {
            if (i * i > 20) {
                System.out.println("stopped at " + i + " because " + i + "*" + i + " > 20");
                return;
            }
            System.out.print(i + " ");
        }
        System.out.println("never printed: the loop always stops early");
    }
}
