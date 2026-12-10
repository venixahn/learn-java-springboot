// Exercise 6: nested records, enums and interfaces are implicitly static, so
// they never hold an outer object. Since Java 16 an inner class may declare
// static members too, including a nested record.
import java.lang.reflect.Modifier;

class Ex6Order {
    private final String customer = "Ada";

    record Line(String item, int qty) {                 // implicitly static
        // String who() { return customer; }
        // error: non-static variable customer cannot be referenced from a static context
        //         String who() { return customer; }
        //                               ^
    }

    enum Status { NEW, PAID, SHIPPED }                  // implicitly static

    interface Discount {                                // implicitly static
        int apply(int cents);
    }

    class Note {                                        // inner, for comparison
        record Stamp(int day) {}                        // allowed since Java 16
        static int notesWritten = 0;                    // allowed since Java 16

        String text() {
            notesWritten++;
            return "note for " + customer;
        }
    }
}

public class Ex6ImplicitlyStatic {
    static void show(Class<?> type) {
        System.out.printf("%-20s static: %-5b member: %b%n",
                type.getSimpleName(), Modifier.isStatic(type.getModifiers()), type.isMemberClass());
    }

    public static void main(String[] args) {
        show(Ex6Order.Line.class);
        show(Ex6Order.Status.class);
        show(Ex6Order.Discount.class);
        show(Ex6Order.Note.class);
        show(Ex6Order.Note.Stamp.class);

        // None of these needs an Ex6Order object.
        Ex6Order.Line line = new Ex6Order.Line("tea", 2);
        Ex6Order.Status status = Ex6Order.Status.PAID;
        Ex6Order.Discount tenOff = cents -> cents - 1000;
        System.out.println(line + ", " + status + ", " + tenOff.apply(4500));

        // The inner class still does.
        Ex6Order order = new Ex6Order();
        System.out.println(order.new Note().text() + ", notes: " + Ex6Order.Note.notesWritten
                + ", " + new Ex6Order.Note.Stamp(8));
    }
}
