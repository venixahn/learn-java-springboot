// Exercise 6: every class extends Object and inherits toString(), equals() and
// hashCode(). The defaults are based on identity ("same object?"). A value-like
// class overrides all three, and equal objects must have equal hash codes.
import java.util.Objects;

public class Ex6EqualsHashCode {
    public static void main(String[] args) {
        Ex6Plain a = new Ex6Plain(1, 2);
        Ex6Plain b = new Ex6Plain(1, 2);
        System.out.println("default toString: " + a);
        System.out.println("default equals:   " + a.equals(b) + " (same as a == b)");

        Ex6Point p = new Ex6Point(1, 2);
        Ex6Point q = new Ex6Point(1, 2);
        Ex6Point r = new Ex6Point(2, 1);
        System.out.println("toString: " + p);
        System.out.println("p == q      -> " + (p == q));
        System.out.println("p.equals(q) -> " + p.equals(q));
        System.out.println("p.equals(r) -> " + p.equals(r));
        System.out.println("p.equals(null)    -> " + p.equals(null));
        System.out.println("p.equals(\"(1, 2)\") -> " + p.equals("(1, 2)"));
        System.out.println("hash p, q: " + p.hashCode() + ", " + q.hashCode());

        // equals() overridden but hashCode() forgotten: equal objects, different hashes
        Ex6HalfPoint h1 = new Ex6HalfPoint(1, 2);
        Ex6HalfPoint h2 = new Ex6HalfPoint(1, 2);
        System.out.println("half equals: " + h1.equals(h2)
                + ", same hash: " + (h1.hashCode() == h2.hashCode()));

        // A parent-type variable still uses the overrides (dynamic dispatch)
        Object o = p;
        System.out.println("via Object ref: " + o + ", equals q: " + o.equals(q));
    }
}

class Ex6Plain {
    private final int x;
    private final int y;

    Ex6Plain(int x, int y) {
        this.x = x;
        this.y = y;
    }
}

final class Ex6Point {                       // final: no subclass can break equals()
    private final int x;
    private final int y;

    Ex6Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }

    @Override
    public boolean equals(Object o) {        // the parameter must be Object, or it's an overload
        if (this == o) {
            return true;                     // same object: certainly equal
        }
        if (!(o instanceof Ex6Point other)) {
            return false;                    // null or a different type
        }
        return x == other.x && y == other.y;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);           // uses the same fields as equals()
    }
}

class Ex6HalfPoint {
    private final int x;
    private final int y;

    Ex6HalfPoint(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Ex6HalfPoint other && x == other.x && y == other.y;
    }
    // no hashCode(): inherits Object's identity-based one
}
