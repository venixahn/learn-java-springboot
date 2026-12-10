// Exercise 6: records describe themselves with getRecordComponents, while
// method parameter names survive only if javac was given -parameters.
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;

record Ex6Point(int x, int y, String label) {}

class Ex6Greeter {
    public String greet(String name, int times) { return ("Hi " + name + " ").repeat(times); }
}

public class Ex6RecordsAndParameters {
    public static void main(String[] args) throws ReflectiveOperationException {
        Ex6Point p = new Ex6Point(3, 4, "A");
        Class<?> type = p.getClass();
        System.out.println("isRecord() = " + type.isRecord() + ", superclass = " + type.getSuperclass().getName());

        // Components come back in declaration order (unlike getDeclaredFields)
        for (RecordComponent rc : type.getRecordComponents()) {
            Object value = rc.getAccessor().invoke(p);     // calls p.x(), p.y(), p.label()
            System.out.println("  " + rc.getType().getSimpleName() + " " + rc.getName() + " = " + value);
        }

        // Rebuild a record from its parts through the canonical constructor
        Constructor<?> canonical = type.getDeclaredConstructor(int.class, int.class, String.class);
        System.out.println("copy: " + canonical.newInstance(30, 40, "B"));
        System.out.println("isRecord of String: " + String.class.isRecord()
                + ", components: " + String.class.getRecordComponents());

        // Parameter names of an ordinary method
        Method greet = Ex6Greeter.class.getMethod("greet", String.class, int.class);
        for (Parameter param : greet.getParameters()) {
            System.out.println("greet param: " + param.getType().getSimpleName() + " " + param.getName()
                    + "  (name in class file? " + param.isNamePresent() + ")");
        }
        // The record's canonical constructor: javac records these names even without -parameters
        for (Parameter param : canonical.getParameters()) {
            System.out.print(param.getName() + " ");
        }
        System.out.println("<- record constructor params");
    }
}
