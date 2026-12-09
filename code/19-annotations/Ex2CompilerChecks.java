// Exercise 2: two annotations the compiler checks for you.
// @Override catches a method that was meant to override but doesn't;
// @FunctionalInterface catches an interface that stops being "one abstract method".
import java.util.List;

// No @Override: this equals takes an Ex2BadPoint, so it is an OVERLOAD.
// It compiles, and List.contains (which calls equals(Object)) never uses it.
class Ex2BadPoint {
    final int x, y;
    Ex2BadPoint(int x, int y) { this.x = x; this.y = y; }

    public boolean equals(Ex2BadPoint other) {
        return x == other.x && y == other.y;
    }
}

// With @Override the same mistake does not compile:
//
//     @Override
//     public boolean equals(Ex2Point other) { ... }
//
// Ex2CompilerChecks.java:30: error: method does not override or implement a method from a supertype
//     @Override
//     ^
// The fixed version takes an Object:
class Ex2Point {
    final int x, y;
    Ex2Point(int x, int y) { this.x = x; this.y = y; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Ex2Point p && x == p.x && y == p.y;
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }
}

// Exactly one abstract method, so lambdas can implement it. A default method
// doesn't count. Adding a second abstract method, e.g.
//
//     double rate();
//
// gives:
// Ex2CompilerChecks.java:54: error: Unexpected @FunctionalInterface annotation
// @FunctionalInterface
// ^
//   Ex2Discount is not a functional interface
//     multiple non-overriding abstract methods found in interface Ex2Discount
// (plus "incompatible types: Ex2Discount is not a functional interface" at the
// lambda in main, which would break even without the annotation).
@FunctionalInterface
interface Ex2Discount {
    int apply(int priceCents);

    default int applyTwice(int priceCents) {
        return apply(apply(priceCents));
    }
}

// Without the annotation, this is still a functional interface:
// the annotation only makes the compiler check the rule.
interface Ex2Rounder {
    int round(int cents);
}

public class Ex2CompilerChecks {
    public static void main(String[] args) {
        List<Ex2BadPoint> bad = List.of(new Ex2BadPoint(1, 2));
        System.out.println("bad.contains(equal point)  = " + bad.contains(new Ex2BadPoint(1, 2)));

        List<Ex2Point> good = List.of(new Ex2Point(1, 2));
        System.out.println("good.contains(equal point) = " + good.contains(new Ex2Point(1, 2)));

        Ex2Discount tenPercent = price -> price * 90 / 100;
        System.out.println("10% off 1000 = " + tenPercent.apply(1000)
                + ", twice = " + tenPercent.applyTwice(1000));

        Ex2Rounder toTens = cents -> cents / 10 * 10;
        System.out.println("round 1234 = " + toTens.round(1234));
    }
}
