// Exercise 4: an immutable class. All fields are private and final, there are
// no setters, "changing" methods return a NEW object, and an array field is
// copied on the way in and on the way out (defensive copies).
//
// Broken version (inside Money.plus):
//     this.cents = this.cents + other.cents;
// javac says:
//     Ex4Immutable.java:27: error: cannot assign a value to final variable cents
//             this.cents = this.cents + other.cents;
//                 ^
//     1 error
import java.util.Arrays;

final class Money {                       // final class: can't be extended (lesson 09)
    private final long cents;
    private final String currency;

    Money(long cents, String currency) {
        this.cents = cents;
        this.currency = currency;
    }

    Money plus(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("currency mismatch: " + currency + " vs " + other.currency);
        }
        return new Money(this.cents + other.cents, currency);   // fixed: a new object
    }

    @Override
    public String toString() {
        return String.format("%d.%02d %s", cents / 100, cents % 100, currency);
    }
}

final class LapTimes {
    private final int[] seconds;

    LapTimes(int[] seconds) {
        this.seconds = Arrays.copyOf(seconds, seconds.length);   // copy in
    }

    int[] getSeconds() {
        return Arrays.copyOf(seconds, seconds.length);           // copy out
    }

    @Override
    public String toString() {
        return Arrays.toString(seconds);
    }
}

class LeakyLapTimes {                     // same idea WITHOUT the copies
    private final int[] seconds;

    LeakyLapTimes(int[] seconds) {
        this.seconds = seconds;           // stores the caller's array itself
    }

    int[] getSeconds() {
        return seconds;                   // hands out the inner array
    }

    @Override
    public String toString() {
        return Arrays.toString(seconds);
    }
}

public class Ex4Immutable {
    public static void main(String[] args) {
        Money price = new Money(1999, "EUR");
        Money tax = new Money(380, "EUR");
        Money total = price.plus(tax);
        System.out.println("price " + price + " + tax " + tax + " = " + total);
        System.out.println("price unchanged: " + price);

        int[] input = {62, 58, 60};
        LapTimes safe = new LapTimes(input);
        LeakyLapTimes leaky = new LeakyLapTimes(input);
        input[0] = 999;                     // the caller changes its own array
        safe.getSeconds()[1] = 999;         // and a returned array
        leaky.getSeconds()[1] = 999;
        System.out.println("safe:  " + safe);
        System.out.println("leaky: " + leaky);
    }
}
