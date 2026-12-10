// Exercise 6: enum constants can carry data. The enum declares fields and a
// constructor, and each constant passes its values in parentheses. A constant
// can also have its own body that overrides a method (constant-specific behaviour).
//
// Broken version 1 (in label(), the case for QUARTER removed):
//     return switch (c) {
//         case PENNY -> "small change";
//         case NICKEL, DIME -> "pocket change";
//     };
// javac says:
//     Ex6EnumFields.java:60: error: the switch expression does not cover all possible input values
//             return switch (c) {
//                    ^
//     1 error
//
// Broken version 2 (in main, creating a new constant):
//     Ex6Coin biggest = new Ex6Coin(50);
// javac says:
//     Ex6EnumFields.java:74: error: enum classes may not be instantiated
//             Ex6Coin biggest = new Ex6Coin(50);
//                               ^
//     1 error
enum Ex6Coin {
    PENNY(1), NICKEL(5), DIME(10), QUARTER(25);    // each calls the constructor

    private final int cents;

    Ex6Coin(int cents) {                           // always private; never called with new
        this.cents = cents;
    }

    int cents() {
        return cents;
    }
}

enum Ex6Op {
    PLUS("+") {
        int apply(int a, int b) { return a + b; }
    },
    TIMES("*") {
        int apply(int a, int b) { return a * b; }
    };

    private final String symbol;

    Ex6Op(String symbol) {
        this.symbol = symbol;
    }

    abstract int apply(int a, int b);              // every constant must implement it

    String symbol() {
        return symbol;
    }
}

public class Ex6EnumFields {
    static String label(Ex6Coin c) {
        return switch (c) {
            case PENNY -> "small change";
            case NICKEL, DIME -> "pocket change";
            case QUARTER -> "laundry money";       // fixed: every constant is covered
        };
    }

    public static void main(String[] args) {
        int total = 0;
        for (Ex6Coin c : Ex6Coin.values()) {
            System.out.println(c + " = " + c.cents() + " cents, " + label(c));
            total += c.cents();
        }
        System.out.println("one of each: " + total + " cents");
        Ex6Coin biggest = Ex6Coin.QUARTER;        // fixed: use an existing constant
        System.out.println("biggest: " + biggest + " (" + biggest.ordinal() + ")");

        for (Ex6Op op : Ex6Op.values()) {
            System.out.println("6 " + op.symbol() + " 7 = " + op.apply(6, 7));
        }
    }
}
