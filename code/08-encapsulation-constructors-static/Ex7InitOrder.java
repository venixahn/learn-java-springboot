// Exercise 7: the order things run in. When the class is first used, its
// static parts run once (top to bottom). Then, for every "new":
// fields get defaults, field initializers run, then the constructor body.
class Robot {
    static int built = log("static field initializer", 0);

    static {
        log("static initializer block", 0);
    }

    String name = "unnamed";
    int battery = log("field initializer: battery", 100);

    Robot(String name) {
        log("constructor body starts, this.name is " + this.name, 0);
        this.name = name;
        built++;
        log("constructor body ends, name is " + this.name + ", battery " + battery, 0);
    }

    static int log(String step, int value) {
        System.out.println("  " + step);
        return value;
    }
}

public class Ex7InitOrder {
    public static void main(String[] args) {
        System.out.println("main starts");
        System.out.println("first new Robot:");
        Robot r1 = new Robot("R2");
        System.out.println("second new Robot:");
        Robot r2 = new Robot("C3");
        System.out.println("built = " + Robot.built + " (" + r1.name + ", " + r2.name + ")");
    }
}
