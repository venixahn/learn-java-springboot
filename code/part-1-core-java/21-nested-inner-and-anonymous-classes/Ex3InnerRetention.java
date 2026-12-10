// Exercise 3: the memory-retention pitfall. An inner object holds a hidden
// reference to its outer object, so a small inner object can keep a big
// outer object reachable. A static nested class has no such reference.
// Since JDK 18, javac leaves the hidden field out of an inner class that never
// uses the outer object (Label below), but creating one still needs an outer.
import java.lang.reflect.Field;

class Ex3Report {
    private final int[] data = new int[1_000_000];      // about 4 MB
    private final String title;

    Ex3Report(String title) {
        this.title = title;
    }

    class InnerSummary {                                // inner: holds Ex3Report.this
        String text() {
            return title + " (" + data.length + " values)";
        }
    }

    class Label {                                       // inner, but never uses Ex3Report.this
        String text() {
            return "report";
        }
    }

    static class NestedSummary {                        // static: holds only what it needs
        private final String text;

        NestedSummary(String title, int count) {
            this.text = title + " (" + count + " values)";
        }

        String text() {
            return text;
        }
    }

    InnerSummary innerSummary() {
        return new InnerSummary();
    }

    NestedSummary nestedSummary() {
        return new NestedSummary(title, data.length);
    }

    @Override
    public String toString() {
        return "Ex3Report[" + title + "]";
    }
}

public class Ex3InnerRetention {
    static void showFields(Class<?> type) {
        System.out.println(type.getSimpleName() + " fields:");
        for (Field f : type.getDeclaredFields()) {
            System.out.println("  " + f.getType().getSimpleName() + " " + f.getName()
                    + (f.isSynthetic() ? "   <- added by javac" : ""));
        }
    }

    public static void main(String[] args) throws ReflectiveOperationException {
        showFields(Ex3Report.InnerSummary.class);
        showFields(Ex3Report.Label.class);
        showFields(Ex3Report.NestedSummary.class);

        // Only the summaries are kept; the reports are never stored in a variable.
        Ex3Report.InnerSummary inner = new Ex3Report("Q1").innerSummary();
        Ex3Report.NestedSummary nested = new Ex3Report("Q2").nestedSummary();
        System.out.println(inner.text() + " / " + nested.text());

        // Reading the hidden field shows the whole report is still reachable.
        Field hidden = Ex3Report.InnerSummary.class.getDeclaredField("this$0");
        hidden.setAccessible(true);
        System.out.println("inner summary still holds: " + hidden.get(inner));
    }
}
