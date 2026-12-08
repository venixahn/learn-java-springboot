// A custom checked exception: it extends Exception (not RuntimeException).
public class OutOfStockException extends Exception {
    OutOfStockException(String item, int requested, int available) {
        super("only " + available + " " + item + " left, asked " + requested);
    }
}
