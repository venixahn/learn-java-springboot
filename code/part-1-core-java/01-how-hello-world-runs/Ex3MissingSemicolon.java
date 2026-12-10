// Exercise 3: the compiler error for a missing semicolon, and the fixed line.
//
// Broken version:
//     System.out.println("Hello, Java!")
// javac says:
//     Ex3MissingSemicolon.java:12: error: ';' expected
//             System.out.println("Hello, Java!")
//                                               ^
//     1 error
public class Ex3MissingSemicolon {
    public static void main(String[] args) {
        System.out.println("Hello, Java!");   // fixed: semicolon is back
    }
}
