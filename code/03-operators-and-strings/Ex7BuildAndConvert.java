// Exercise 7: StringBuilder, String.format and String <-> number conversions.
public class Ex7BuildAndConvert {
    public static void main(String[] args) {
        // StringBuilder is a mutable buffer: append() changes it in place.
        // The for loop runs its body once for each i = 1, 2, 3, 4, 5 (loops: lesson 04).
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sb.append(i * i).append(", ");
        }
        sb.setLength(sb.length() - 2);    // drop the trailing ", "
        System.out.println("Squares: " + sb);
        System.out.println("Reversed: " + new StringBuilder("stressed").reverse());

        // String -> number
        String input = "42";
        System.out.println("\"42\" + 1                  = " + (input + 1));
        System.out.println("Integer.parseInt(\"42\") + 1 = " + (Integer.parseInt(input) + 1));
        System.out.println("Double.parseDouble(\"2.5\") * 2 = " + Double.parseDouble("2.5") * 2);

        // number -> String
        String s = String.valueOf(3.14);
        System.out.println("String.valueOf(3.14).length() = " + s.length());

        // Bad input is rejected at runtime
        try {
            Integer.parseInt("4 2");
        } catch (NumberFormatException e) {
            System.out.println("parseInt(\"4 2\") -> " + e);
        }

        // Formatting: %s text, %d whole number, %.2f two decimals, %n newline
        System.out.printf("%-6s|%5d|%8.2f|%n", "Ada", 7, Math.PI);
        System.out.println("%-6s|%5d|%8.2f|".formatted("Linus", 1234, Math.sqrt(2)));
        System.out.println("Math.pow(2, 10) = " + Math.pow(2, 10) + ", Math.round(2.5) = " + Math.round(2.5));
    }
}
