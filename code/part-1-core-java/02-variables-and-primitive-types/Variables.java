public class Variables {
    public static void main(String[] args) {
        final double TAX_RATE = 0.08;

        String item = "Keyboard";
        int quantity = 3;
        long priceInCents = 4_999;          // $49.99, money stored as cents
        boolean inStock = true;
        char grade = 'A';

        long subtotal = priceInCents * quantity;
        long tax = Math.round(subtotal * TAX_RATE);
        long total = subtotal + tax;

        System.out.println("Item:     " + item + " (grade " + grade + ")");
        System.out.println("In stock: " + inStock);
        System.out.println("Subtotal: " + String.format("%d.%02d", subtotal / 100, subtotal % 100));
        System.out.println("Total:    " + total / 100.0);
    }
}
