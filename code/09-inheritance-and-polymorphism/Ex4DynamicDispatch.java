// Exercise 4: one array of the parent type can hold any mix of subtypes.
// Calling an overridden method runs the version from the object's actual
// class (dynamic dispatch). Fields are NOT dispatched this way.
public class Ex4DynamicDispatch {
    public static void main(String[] args) {
        Ex4Shape[] shapes = {
            new Ex4Circle(1),
            new Ex4Rect(2, 3),
            new Ex4Square(2),
            new Ex4Shape()
        };
        double total = 0;
        for (Ex4Shape s : shapes) {
            System.out.printf("%-7s area %6.2f%n", s.name(), s.area());
            total += s.area();
        }
        System.out.printf("total area %.2f%n", total);

        // Ex4Square doesn't override area(), so it inherits Ex4Rect's version
        Ex4Shape sq = new Ex4Square(3);
        System.out.println("square of 3: " + sq.area() + " (from Ex4Rect.area)");

        // Fields are picked by the DECLARED type, not by the object
        Ex4Shape declaredShape = new Ex4Circle(1);
        Ex4Circle declaredCircle = (Ex4Circle) declaredShape;
        System.out.println("field via Ex4Shape ref:  " + declaredShape.label);
        System.out.println("field via Ex4Circle ref: " + declaredCircle.label);
    }
}

class Ex4Shape {
    String label = "shape-field";

    String name() {
        return "shape";
    }

    double area() {
        return 0;
    }
}

class Ex4Circle extends Ex4Shape {
    String label = "circle-field";     // hides the parent's field (a second field), doesn't override it
    private final double r;

    Ex4Circle(double r) {
        this.r = r;
    }

    @Override
    String name() {
        return "circle";
    }

    @Override
    double area() {
        return Math.PI * r * r;
    }
}

class Ex4Rect extends Ex4Shape {
    private final double w;
    private final double h;

    Ex4Rect(double w, double h) {
        this.w = w;
        this.h = h;
    }

    @Override
    String name() {
        return "rect";
    }

    @Override
    double area() {
        return w * h;
    }
}

class Ex4Square extends Ex4Rect {
    Ex4Square(double side) {
        super(side, side);
    }

    @Override
    String name() {
        return "square";
    }
}
