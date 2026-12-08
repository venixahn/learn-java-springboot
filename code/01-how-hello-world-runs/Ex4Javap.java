// Exercise 4: a class to disassemble with `javap -c -cp out Ex4Javap`.
// The string and the pre-computed number 5 both show up in the bytecode.
public class Ex4Javap {
    public static void main(String[] args) {
        System.out.println("Bytecode is fun!");
        int sum = 2 + 3;   // javac does this math at compile time
        System.out.println(sum);
    }
}
