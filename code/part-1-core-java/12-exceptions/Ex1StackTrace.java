// Exercise 1: an exception unwinds the call stack. Each method that doesn't
// catch it ends at once (its "ends" line never prints), until a catch is found.
// printStackTrace(System.out) prints the same trace the JVM prints for an
// uncaught exception (to System.out here, so it stays in order with println).
public class Ex1StackTrace {
    static int parseAge(String text) {
        System.out.println("    parseAge starts");
        int age = Integer.parseInt(text);
        System.out.println("    parseAge ends");
        return age;
    }

    static int ageNextYear(String text) {
        System.out.println("  ageNextYear starts");
        int next = parseAge(text) + 1;
        System.out.println("  ageNextYear ends");
        return next;
    }

    public static void main(String[] args) {
        System.out.println("main: \"41\"");
        System.out.println("main got " + ageNextYear("41"));

        System.out.println("main: \"forty\"");
        try {
            System.out.println("main got " + ageNextYear("forty"));
        } catch (NumberFormatException e) {
            System.out.println("main caught: " + e.getMessage());
            e.printStackTrace(System.out);
        }
        System.out.println("main continues");
    }
}
