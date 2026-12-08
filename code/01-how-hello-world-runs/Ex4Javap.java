// Exercise 4: disassemble this class with `javap -c -cp out Ex4Javap`
// and find your strings (and the number) in the bytecode.
public class Ex4Javap {
    public static void main(String[] args) {
        System.out.println("Bytecode is fun!");
        int sum = 2 + 3;   // javac does this math at compile time
        System.out.println(sum);
    }
}
