// Exercise 1: static nested classes. No outer instance is needed to create one,
// they can use the outer class's private static members, and Map.Entry is the
// best-known example in the JDK.
import java.util.Map;
import java.util.TreeMap;

class Ex1Geometry {
    private static int pointsCreated = 0;               // private static of the outer class
    private String label = "geometry";                  // an instance field

    static class Point {                                // static nested class
        final int x;
        final int y;

        Point(int x, int y) {
            this.x = x;
            this.y = y;
            pointsCreated++;                            // allowed: private static member
        }

        // String where() { return label; }
        // error: non-static variable label cannot be referenced from a static context
        //         String where() { return label; }
        //                                 ^

        double distanceTo(Point other) {
            int dx = x - other.x;
            int dy = y - other.y;
            return Math.sqrt(dx * dx + dy * dy);
        }

        @Override
        public String toString() {
            return "(" + x + ", " + y + ")";
        }
    }

    private static class Counter {                      // private: a hidden helper type
        static String report() {
            return pointsCreated + " points created";
        }
    }

    static String stats() {
        return Counter.report();
    }
}

public class Ex1StaticNested {
    public static void main(String[] args) {
        // No Ex1Geometry object anywhere: the nested class stands on its own.
        Ex1Geometry.Point a = new Ex1Geometry.Point(0, 0);
        Ex1Geometry.Point b = new Ex1Geometry.Point(3, 4);
        System.out.println(a + " to " + b + " = " + a.distanceTo(b));
        System.out.println(Ex1Geometry.stats());
        System.out.println("class name: " + Ex1Geometry.Point.class.getName());

        // Ex1Geometry.Counter.report();
        // error: Counter has private access in Ex1Geometry
        //         Ex1Geometry.Counter.report();
        //                    ^

        // Map.Entry is a static nested interface of Map.
        Map<String, Integer> stock = new TreeMap<>();
        stock.put("pens", 12);
        stock.put("cups", 3);
        for (Map.Entry<String, Integer> e : stock.entrySet()) {
            System.out.println(e.getKey() + " -> " + e.getValue());
        }
        Map.Entry<String, Integer> single = Map.entry("ink", 7);
        System.out.println("Map.entry: " + single + ", type " + Map.Entry.class.getName());
    }
}
