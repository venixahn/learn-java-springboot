// A tiny warehouse: a fixed list of items and how many of each are in stock.
// Bad arguments are programming mistakes -> unchecked IllegalArgumentException.
// Not enough stock is a normal business situation the caller must handle
// -> the checked OutOfStockException, declared with "throws".
public class Warehouse {
    private final String[] items = {"apple", "pear", "lemon"};
    private final int[] stock = {10, 4, 0};

    public void take(String item, int qty) throws OutOfStockException {
        if (qty <= 0) {                                  // fail fast on bad input
            throw new IllegalArgumentException("quantity must be positive, was " + qty);
        }
        int i = indexOf(item);
        if (stock[i] < qty) {
            throw new OutOfStockException(item, qty, stock[i]);
        }
        stock[i] -= qty;                                 // only reached if all checks passed
    }

    public int inStock(String item) {
        return stock[indexOf(item)];
    }

    private int indexOf(String item) {
        for (int i = 0; i < items.length; i++) {
            if (items[i].equals(item)) {
                return i;
            }
        }
        throw new IllegalArgumentException("unknown item: " + item);
    }
}
