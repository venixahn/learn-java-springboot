// Exercise 7: a sealed interface (or class) lists exactly which types may
// implement (or extend) it. Each permitted type must itself say how it
// continues: final (no subtypes), sealed (its own permits list), or
// non-sealed (open again to anyone).
//
// Broken version 1 (a class that isn't in the permits list, added at the end):
//     final class Ex7Crypto implements Ex7Payment { ... }
// javac says:
//     Ex7Sealed.java:99: error: class is not allowed to extend sealed class: Ex7Payment (as it is not listed in its 'permits' clause)
//     final class Ex7Crypto implements Ex7Payment {
//           ^
//     1 error
//
// Broken version 2 (Ex7Cash without final, sealed or non-sealed):
//     class Ex7Cash implements Ex7Payment { ... }
// javac says:
//     Ex7Sealed.java:71: error: sealed, non-sealed or final modifiers expected
//     class Ex7Cash implements Ex7Payment {
//     ^
//     1 error
public class Ex7Sealed {
    public static void main(String[] args) {
        Ex7Payment[] payments = {
            new Ex7Card("1234-5678", 5000),
            new Ex7Cash(2000),
            new Ex7Voucher(1500),
            new Ex7GiftVoucher(1000, "Happy birthday")
        };
        for (Ex7Payment p : payments) {
            System.out.printf("%-38s fee %3d cents%n", p.describe(), fee(p));
        }
    }

    // Every Ex7Payment is one of the three permitted types, and no one else can
    // add a fourth. Lesson 11's pattern-matching switch uses this to check that
    // every case is handled.
    static int fee(Ex7Payment p) {
        if (p instanceof Ex7Card c) {
            return c.cents() / 100;                     // 1 percent
        } else if (p instanceof Ex7Cash) {
            return 0;
        } else {
            return 25;                                  // must be an Ex7Voucher
        }
    }
}

sealed interface Ex7Payment permits Ex7Card, Ex7Cash, Ex7Voucher {
    int cents();

    default String describe() {
        return getClass().getSimpleName() + " " + cents() / 100 + "." + String.format("%02d", cents() % 100);
    }
}

final class Ex7Card implements Ex7Payment {             // final: the line stops here
    private final String number;
    private final int cents;

    Ex7Card(String number, int cents) {
        this.number = number;
        this.cents = cents;
    }

    @Override public int cents() { return cents; }

    @Override
    public String describe() { return Ex7Payment.super.describe() + " (card " + number + ")"; }
}

final class Ex7Cash implements Ex7Payment {
    private final int cents;

    Ex7Cash(int cents) { this.cents = cents; }

    @Override public int cents() { return cents; }
}

non-sealed class Ex7Voucher implements Ex7Payment {     // non-sealed: anyone may extend it
    private final int cents;

    Ex7Voucher(int cents) { this.cents = cents; }

    @Override public int cents() { return cents; }
}

class Ex7GiftVoucher extends Ex7Voucher {               // allowed, because Ex7Voucher is non-sealed
    private final String message;

    Ex7GiftVoucher(int cents, String message) {
        super(cents);
        this.message = message;
    }

    @Override
    public String describe() { return super.describe() + " \"" + message + "\""; }
}
