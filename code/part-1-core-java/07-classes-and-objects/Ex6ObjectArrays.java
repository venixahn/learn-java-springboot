// Exercise 6: an array of objects is an array of references. The slots start
// as null, and copying the array copies the references, not the objects.
import java.util.Arrays;

class Item {
    String name;
    int qty;

    @Override                    // explained in lesson 09
    public String toString() {
        return name + " x" + qty;
    }
}

public class Ex6ObjectArrays {
    public static void main(String[] args) {
        Item[] cart = new Item[4];
        System.out.println("new Item[4]   -> " + Arrays.toString(cart));

        String[] names = {"apple", "bread", "milk"};
        int[] qtys = {3, 1, 2};
        for (int i = 0; i < names.length; i++) {
            cart[i] = new Item();          // the array has slots; new makes the objects
            cart[i].name = names[i];
            cart[i].qty = qtys[i];
        }
        System.out.println("filled 3      -> " + Arrays.toString(cart));

        int total = 0;
        for (Item it : cart) {
            if (it != null) {              // cart[3] is still null
                total += it.qty;
            }
        }
        System.out.println("total qty     -> " + total);

        Item[] copy = Arrays.copyOf(cart, cart.length);
        copy[0].qty = 10;                  // same Item object as cart[0]
        copy[1] = null;                    // only the copy's slot changes
        System.out.println("cart          -> " + Arrays.toString(cart));
        System.out.println("copy          -> " + Arrays.toString(copy));
        System.out.println("cart[0] == copy[0] -> " + (cart[0] == copy[0]));

        try {
            System.out.println(cart[3].name);
        } catch (NullPointerException e) {   // try/catch: lesson 12
            System.out.println("cart[3].name  -> " + e.getMessage());
        }
    }
}
