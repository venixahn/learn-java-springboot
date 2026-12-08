// Exercise 6: a char is just a 16-bit number (a UTF-16 code unit).
public class Ex6CharsAreNumbers {
    public static void main(String[] args) {
        char[] chars = {'A', 'a', '0', ' ', '中', '€'};
        for (char c : chars) {
            System.out.println("'" + c + "' = " + (int) c + "  (hex 0x" + Integer.toHexString(c) + ")");
        }

        // And back again: number -> char
        System.out.println((char) 20013);   // 中
        System.out.println((char) ('A' + 2)); // C
    }
}
