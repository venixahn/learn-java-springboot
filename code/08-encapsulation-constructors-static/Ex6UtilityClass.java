// Exercise 6: a utility class holds only static methods and static final
// constants, like java.lang.Math. A private constructor stops anyone from
// creating pointless instances of it.
//
// Broken version (as the first line of main):
//     TextTools tools = new TextTools();
// javac says:
//     Ex6UtilityClass.java:42: error: TextTools() has private access in TextTools
//             TextTools tools = new TextTools();
//                               ^
//     1 error
final class TextTools {
    static final String ELLIPSIS = "...";
    static final int DEFAULT_WIDTH = 10;

    private TextTools() { }      // no instances

    static String shorten(String s, int width) {
        if (s.length() <= width) {
            return s;
        }
        return s.substring(0, width - ELLIPSIS.length()) + ELLIPSIS;
    }

    static String shorten(String s) {
        return shorten(s, DEFAULT_WIDTH);
    }

    static boolean isPalindrome(String s) {
        String clean = s.replace(" ", "").toLowerCase();
        for (int i = 0; i < clean.length() / 2; i++) {
            if (clean.charAt(i) != clean.charAt(clean.length() - 1 - i)) {
                return false;
            }
        }
        return true;
    }
}

public class Ex6UtilityClass {
    public static void main(String[] args) {
        System.out.println(TextTools.shorten("Encapsulation"));
        System.out.println(TextTools.shorten("Encapsulation", 20));
        System.out.println(TextTools.isPalindrome("Never odd or even"));
        System.out.println(TextTools.isPalindrome("Java"));

        // java.lang.Math works the same way: constants and static methods
        System.out.println("Math.PI = " + Math.PI);
        System.out.println("Math.max(3, 9) = " + Math.max(3, 9));
        System.out.println("Math.sqrt(2) = " + Math.sqrt(2));
        System.out.println("Integer.MAX_VALUE = " + Integer.MAX_VALUE);
    }
}
