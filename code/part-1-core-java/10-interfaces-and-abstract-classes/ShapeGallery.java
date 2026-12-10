// Full example for lesson 10: an interface, an abstract class, and concrete
// classes that combine them.
//
//   Measurable (interface)   <- implemented by Shape and by the unrelated Plot
//   Resizable  (interface)   <- implemented by Circle and Rectangle only
//   Shape      (abstract)    <- has state, a constructor, and a template method
public class ShapeGallery {
    public static void main(String[] args) {
        Shape[] shapes = {
            new Circle(1.0),
            new Rectangle(3, 4),
            new Triangle(3, 4, 5)
        };
        for (Shape s : shapes) {
            System.out.println(s.describe());          // template method in Shape
        }

        // Program to the interface: this array accepts anything Measurable,
        // including a Plot, which is not a Shape at all.
        Measurable[] things = {shapes[0], shapes[1], new Plot("garden", 120)};
        System.out.printf("total area: %.2f%n", Measurable.totalArea(things));
        for (Measurable m : things) {
            System.out.println(m.sizeLabel());         // default method
        }

        // Only some shapes can be resized.
        for (Shape s : shapes) {
            if (s instanceof Resizable r) {
                r.resize(2);
                System.out.println("resized: " + s.describe());
            } else {
                System.out.println("not resizable: " + s.getName());
            }
        }
        System.out.println("shapes created: " + Shape.created());
    }
}

interface Measurable {
    double area();                                     // abstract: no body

    default String sizeLabel() {                       // default: has a body
        return String.format("%s is %s", this, category(area()));
    }

    static double totalArea(Measurable[] items) {      // static: Measurable.totalArea(...)
        double sum = 0;
        for (Measurable m : items) {
            sum += m.area();
        }
        return sum;
    }

    private static String category(double area) {      // private: a helper for the defaults
        return area < 10 ? "small" : area < 100 ? "medium" : "large";
    }
}

interface Resizable {
    void resize(double factor);
}

abstract class Shape implements Measurable {
    private static int count = 0;
    private final String name;

    protected Shape(String name) {                     // abstract classes have constructors
        this.name = name;
        count++;
    }

    public String getName() { return name; }

    public abstract double perimeter();                // every concrete shape must say how
    // area() comes from Measurable and is still abstract here

    // The template method: the steps are fixed here, the numbers come from subclasses.
    public final String describe() {
        return String.format("%-9s area %6.2f, perimeter %5.2f", name, area(), perimeter());
    }

    public static int created() { return count; }

    @Override
    public String toString() { return name; }
}

class Circle extends Shape implements Resizable {
    private double radius;

    Circle(double radius) {
        super("circle");
        this.radius = radius;
    }

    @Override public double area() { return Math.PI * radius * radius; }
    @Override public double perimeter() { return 2 * Math.PI * radius; }
    @Override public void resize(double factor) { radius *= factor; }
}

class Rectangle extends Shape implements Resizable {
    private double width, height;

    Rectangle(double width, double height) {
        super("rectangle");
        this.width = width;
        this.height = height;
    }

    @Override public double area() { return width * height; }
    @Override public double perimeter() { return 2 * (width + height); }
    @Override public void resize(double factor) { width *= factor; height *= factor; }
}

class Triangle extends Shape {                         // not Resizable
    private final double a, b, c;

    Triangle(double a, double b, double c) {
        super("triangle");
        this.a = a;
        this.b = b;
        this.c = c;
    }

    @Override
    public double area() {                             // Heron's formula
        double s = (a + b + c) / 2;
        return Math.sqrt(s * (s - a) * (s - b) * (s - c));
    }

    @Override public double perimeter() { return a + b + c; }
}

class Plot implements Measurable {                     // a piece of land, not a Shape
    private final String label;
    private final double squareMeters;

    Plot(String label, double squareMeters) {
        this.label = label;
        this.squareMeters = squareMeters;
    }

    @Override public double area() { return squareMeters; }

    @Override
    public String toString() { return "plot " + label; }
}
