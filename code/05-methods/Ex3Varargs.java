// Exercise 3: varargs (Type... name) accepts any number of arguments.
//
// Inside the method the parameter is an array (lesson 06): .length tells
// how many values came in. A varargs parameter must come last:
//     static int sum(int... nums, int bonus)
// javac says:
//     Ex3Varargs.java:25: error: varargs parameter must be the last parameter
//         static int sum(int... nums, int bonus) {
//                               ^
//     1 error
public class Ex3Varargs {
    public static void main(String[] args) {
        System.out.println("sum()           = " + sum());
        System.out.println("sum(4)          = " + sum(4));
        System.out.println("sum(1, 2, 3, 4) = " + sum(1, 2, 3, 4));

        System.out.println(join(", ", "red", "green", "blue"));
        System.out.println(join(" -> ", "start", "end"));
        System.out.println("[" + join("+") + "]");   // zero parts: empty text

        // printf and formatted are varargs methods too
        System.out.println("%s has %d parts".formatted("join", 3));
    }

    static int sum(int... nums) {
        int total = 0;
        for (int n : nums) {
            total += n;
        }
        return total;
    }

    // Fixed parameters first, varargs last
    static String join(String separator, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append(separator);
            }
            sb.append(parts[i]);
        }
        return sb.toString();
    }
}
