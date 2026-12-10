// Full example: a sealed interface, three record implementations, an enum
// with a field, and switches that use record patterns with no default.
sealed interface Shape permits Circle, Square, Rectangle { }

record Circle(double radius) implements Shape {
    Circle {
        if (radius <= 0) {
            throw new IllegalArgumentException("radius must be > 0, was " + radius);
        }
    }
}

record Square(double side) implements Shape { }

record Rectangle(double width, double height) implements Shape {
    static Rectangle square(double side) {         // not a Square: a different type
        return new Rectangle(side, side);
    }
}

enum Color {
    RED("#ff0000"), GREEN("#00ff00"), BLUE("#0000ff");

    private final String hex;

    Color(String hex) {
        this.hex = hex;
    }

    String hex() {
        return hex;
    }
}

record ColoredShape(Shape shape, Color color) { }

public class ShapeDemo {
    static double area(Shape s) {
        return switch (s) {                        // exhaustive: no default needed
            case Circle(double r) -> Math.PI * r * r;
            case Square(double side) -> side * side;
            case Rectangle(double w, double h) -> w * h;
        };
    }

    static String kind(Shape s) {
        return switch (s) {
            case Circle c -> "round";
            case Square sq -> "four equal sides";
            case Rectangle(double w, double h) -> w == h ? "a square-shaped rectangle" : "four sides";
        };
    }

    public static void main(String[] args) {
        ColoredShape[] drawing = {
            new ColoredShape(new Circle(1.5), Color.RED),
            new ColoredShape(new Square(2), Color.BLUE),
            new ColoredShape(new Rectangle(3, 1.5), Color.RED),
            new ColoredShape(Rectangle.square(2), Color.GREEN)
        };

        double redArea = 0;
        for (ColoredShape cs : drawing) {
            double a = area(cs.shape());
            System.out.printf("%-34s %-6s %s  area %6.2f  (%s)%n",
                    cs.shape(), cs.color(), cs.color().hex(), a, kind(cs.shape()));
            if (cs.color() == Color.RED) {
                redArea += a;
            }
        }
        System.out.printf("total red area: %.2f%n", redArea);

        Shape s1 = new Square(2);
        Shape s2 = Rectangle.square(2);
        System.out.println("Square(2) equals Rectangle.square(2): " + s1.equals(s2)
                + ", same area: " + (area(s1) == area(s2)));
        System.out.println("Square(2) equals new Square(2.0): " + s1.equals(new Square(2.0)));

        try {
            new Circle(-1);
        } catch (IllegalArgumentException e) {
            System.out.println("new Circle(-1) -> " + e.getMessage());
        }
    }
}
