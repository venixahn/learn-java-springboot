// Exercise 1: print the command-line arguments passed after the class name.
// Run it as: java -cp out Ex1Args hello world
public class Ex1Args {
    public static void main(String[] args) {
        System.out.println("You passed " + args.length + " args");
        for (int i = 0; i < args.length; i++) {
            System.out.println("args[" + i + "] = " + args[i]);
        }
    }
}
