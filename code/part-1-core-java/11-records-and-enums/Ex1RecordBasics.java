// Exercise 1: a one-line record gets private final fields, a canonical
// constructor, accessors named after the components, and value-based
// equals(), hashCode() and toString(). A plain class gets none of that.
//
// Broken version 1 (in main, writing a field):
//     p.x = 5;
// javac says:
//     Ex1RecordBasics.java:43: error: x has private access in Ex1Point
//             p.x = 5;
//              ^
//     1 error
//
// Broken version 2 (in main, a getter-style name):
//     int first = p.getX();
// javac says:
//     Ex1RecordBasics.java:41: error: cannot find symbol
//             int first = p.getX();
//                          ^
//       symbol:   method getX()
//       location: variable p of type Ex1Point
//     1 error
record Ex1Point(int x, int y) { }

class Ex1PlainPoint {                       // a class with the same two fields
    private final int x;
    private final int y;

    Ex1PlainPoint(int x, int y) {
        this.x = x;
        this.y = y;
    }
}

public class Ex1RecordBasics {
    public static void main(String[] args) {
        Ex1Point p = new Ex1Point(3, 4);    // the canonical constructor
        Ex1Point q = new Ex1Point(3, 4);
        Ex1Point r = new Ex1Point(4, 3);

        System.out.println("p          = " + p);
        int first = p.x();                  // fixed: the accessor is x(), not getX()
        System.out.println("p.x() + p.y() = " + (first + p.y()));
        System.out.println("moved = " + new Ex1Point(5, p.y()) + ", p still " + p);   // fixed: no setter
        System.out.println("p == q      -> " + (p == q));
        System.out.println("p.equals(q) -> " + p.equals(q));
        System.out.println("p.equals(r) -> " + p.equals(r));
        System.out.println("same hash   -> " + (p.hashCode() == q.hashCode()));

        Ex1PlainPoint a = new Ex1PlainPoint(3, 4);
        Ex1PlainPoint b = new Ex1PlainPoint(3, 4);
        System.out.println("plain a.equals(b) -> " + a.equals(b));
        System.out.println("plain toString starts with: "
                + a.toString().substring(0, a.toString().indexOf('@') + 1));
    }
}
