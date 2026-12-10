// Processes order lines like "apple 3" against a Warehouse.
// Shows: throw/throws, a custom checked exception, several catch blocks,
// multi-catch, try-with-resources, and wrapping with a cause.

// A resource: something that must be closed when we're done with it.
class ShiftLog implements AutoCloseable {
    ShiftLog() {
        System.out.println("[log opened]");
    }

    void write(String line) {
        System.out.println("  " + line);
    }

    @Override
    public void close() {                                // no "throws": closing can't fail here
        System.out.println("[log closed]");
    }
}

// A custom unchecked exception that carries the original exception as its cause.
class OrderRejectedException extends RuntimeException {
    OrderRejectedException(String message, Throwable cause) {
        super(message, cause);
    }
}

public class OrderDemo {
    static void process(Warehouse w, String line) throws OutOfStockException {
        String[] parts = line.split(" ");
        String item = parts[0];
        int qty = Integer.parseInt(parts[1]);            // ArrayIndexOutOfBounds or NumberFormatException
        w.take(item, qty);                               // may throw OutOfStockException
    }

    // Strict mode: running out of stock becomes an unchecked OrderRejectedException, with the cause kept.
    static void processStrict(Warehouse w, String line) {
        try {
            process(w, line);
        } catch (OutOfStockException e) {
            throw new OrderRejectedException("order '" + line + "' rejected", e);
        }
    }

    public static void main(String[] args) {
        Warehouse w = new Warehouse();
        String[] orders = {"apple 3", "pear two", "plum 1", "lemon 1", "apple -2", "pear", "apple 5"};
        int done = 0;
        int failed = 0;

        try (ShiftLog log = new ShiftLog()) {
            for (String line : orders) {
                try {
                    process(w, line);
                    log.write("OK       " + line);
                    done++;
                } catch (OutOfStockException e) {
                    log.write("NO STOCK " + line + " -> " + e.getMessage());
                    failed++;
                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    log.write("BAD LINE " + line + " -> " + e.getClass().getSimpleName());
                    failed++;
                } catch (IllegalArgumentException e) {
                    log.write("REFUSED  " + line + " -> " + e.getMessage());
                    failed++;
                }
            }
        }

        System.out.println("done " + done + ", failed " + failed
                + ", apples left " + w.inStock("apple"));

        try {
            processStrict(w, "apple 50");
        } catch (OrderRejectedException e) {
            System.out.println(e.getMessage());
            System.out.println("  cause: " + e.getCause());
        }
    }
}
