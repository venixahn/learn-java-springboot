// Exercise 4: every method call pushes a frame onto the thread's stack.
// Recursion without a base case keeps pushing until the stack is full.
//   java -cp out Ex4StackDepth            catches the error and prints the depth
//   java -Xss256k -cp out Ex4StackDepth   a smaller stack: fewer frames fit
//   java -cp out Ex4StackDepth crash      lets the error escape (stack trace)
public class Ex4StackDepth {
    static int depth = 0;

    static void down(int n) {        // each call adds a frame holding n
        depth++;
        down(n + 1);                 // no base case
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("crash")) {
            down(0);                 // throws StackOverflowError
        }
        try {
            down(0);
        } catch (StackOverflowError e) {
            System.out.println("caught " + e.getClass().getName());
            System.out.println("frames before the stack was full: about " + depth);
        }
        // The frames of down() were popped when the error left them, so the
        // stack is back to just main's frame and calls work again.
        System.out.println("after the catch: " + Math.max(3, 7));
    }
}
