// Exercise 2: the template-method pattern. The abstract class fixes the ORDER
// of the steps in a final method; subclasses fill in the steps that differ.
// One step is abstract (must be filled in), one is a "hook" with an empty
// default body (may be filled in).
//
// Broken version (in Ex2Coffee, trying to change the recipe itself):
//     @Override
//     void prepare() { brew(); }
// javac says:
//     Ex2TemplateMethod.java:71: error: prepare() in Ex2Coffee cannot override prepare() in Ex2Beverage
//         void prepare() { brew(); }
//              ^
//       overridden method is final
//     1 error
public class Ex2TemplateMethod {
    public static void main(String[] args) {
        Ex2Beverage[] order = {new Ex2Tea(), new Ex2Coffee(true), new Ex2Coffee(false)};
        for (Ex2Beverage b : order) {
            System.out.println(b.getName() + ":");
            b.prepare();
        }
    }
}

abstract class Ex2Beverage {
    private final String name;

    Ex2Beverage(String name) { this.name = name; }

    String getName() { return name; }

    // The template method: final, so no subclass can change the order.
    final void prepare() {
        step("boil water");
        brew();
        step("pour into cup");
        addExtras();
    }

    abstract void brew();              // required step

    void addExtras() { }               // optional hook: does nothing unless overridden

    protected void step(String text) {
        System.out.println("  " + text);
    }
}

class Ex2Tea extends Ex2Beverage {
    Ex2Tea() { super("tea"); }

    @Override
    void brew() { step("steep the tea bag for 3 minutes"); }

    @Override
    void addExtras() { step("add lemon"); }
}

class Ex2Coffee extends Ex2Beverage {
    private final boolean milk;

    Ex2Coffee(boolean milk) {
        super(milk ? "coffee with milk" : "black coffee");
        this.milk = milk;
    }

    @Override
    void brew() { step("drip water through the ground coffee"); }

    @Override
    void addExtras() {
        if (milk) {
            step("add milk");
        }
    }
}
