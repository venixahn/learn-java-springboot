// Exercise 5: printing an object calls its toString(). The default prints
// ClassName@hash; overriding it prints something useful. The default
// equals() is the same as ==: "is it the same object?"
class PlainPoint {
    int x;
    int y;
}

class Point {
    int x;
    int y;

    @Override                    // explained in lesson 09
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}

public class Ex5ToStringEquals {
    public static void main(String[] args) {
        PlainPoint plain = new PlainPoint();
        plain.x = 1;
        plain.y = 2;
        System.out.println("plain           -> " + plain);
        System.out.println("hashCode in hex -> " + Integer.toHexString(plain.hashCode()));

        Point p = new Point();
        p.x = 1;
        p.y = 2;
        System.out.println("p               -> " + p);
        System.out.println("p.toString()    -> " + p.toString());
        String label = "at " + p;     // + with a String calls toString() too
        System.out.println("label           -> " + label);

        Point q = new Point();
        q.x = 1;
        q.y = 2;
        Point r = p;
        System.out.println("p == q          -> " + (p == q));
        System.out.println("p.equals(q)     -> " + p.equals(q));
        System.out.println("p == r          -> " + (p == r));
        System.out.println("p.equals(r)     -> " + p.equals(r));
        System.out.println("sameSpot(p, q)  -> " + sameSpot(p, q));

        String s = new String("hi");
        String t = new String("hi");
        System.out.println("String: s == t -> " + (s == t) + ", s.equals(t) -> " + s.equals(t));
    }

    // Comparing the contents by hand (a proper equals() is lessons 09 and 11)
    static boolean sameSpot(Point a, Point b) {
        return a.x == b.x && a.y == b.y;
    }
}
