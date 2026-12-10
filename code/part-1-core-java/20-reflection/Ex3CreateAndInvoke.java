// Exercise 3: creating an object and calling methods when the class and
// method names are only Strings, plus the exceptions that can come back.
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

class Ex3Calculator {
    private int total;

    public Ex3Calculator() {
        System.out.println("  (Ex3Calculator constructor runs)");
    }

    public void add(int n) { total += n; }
    public int total() { return total; }
    public static String version() { return "1.0"; }

    public int divideTotalBy(int n) {
        return total / n;                       // n == 0 throws ArithmeticException
    }
}

public class Ex3CreateAndInvoke {
    public static void main(String[] args) throws ReflectiveOperationException {
        String className = "Ex3Calculator";     // imagine this came from a config file

        Class<?> type = Class.forName(className);
        Object calc = type.getDeclaredConstructor().newInstance();
        System.out.println("created: " + calc.getClass().getSimpleName());

        // Look a method up by name and parameter types, then invoke it on an object
        Method add = type.getMethod("add", int.class);
        add.invoke(calc, 40);                   // same as calc.add(40)
        add.invoke(calc, 2);
        Object result = type.getMethod("total").invoke(calc);
        System.out.println("total() returned " + result + " (a " + result.getClass().getSimpleName() + ")");

        // Static method: the target object is ignored, so pass null
        System.out.println("version() = " + type.getMethod("version").invoke(null));

        // Things that go wrong are all ReflectiveOperationException subclasses
        try {
            type.getMethod("subtract", int.class);
        } catch (NoSuchMethodException e) {
            System.out.println("getMethod(\"subtract\") -> " + e);
        }
        try {
            Class.forName("Ex3Calcualtor");
        } catch (ClassNotFoundException e) {
            System.out.println("forName(typo) -> " + e);
        }
        try {
            add.invoke(calc, "forty");
        } catch (IllegalArgumentException e) {
            System.out.println("invoke with a String -> " + e);
        }

        // An exception thrown INSIDE the method arrives wrapped
        Method divide = type.getMethod("divideTotalBy", int.class);
        System.out.println("divideTotalBy(6) = " + divide.invoke(calc, 6));
        try {
            divide.invoke(calc, 0);
        } catch (InvocationTargetException e) {
            System.out.println("caught:   " + e);
            System.out.println("getCause: " + e.getCause());
        }

        System.out.println("the ReflectiveOperationException family:");
        for (Class<?> c : new Class<?>[] { ClassNotFoundException.class, NoSuchMethodException.class,
                NoSuchFieldException.class, IllegalAccessException.class,
                InstantiationException.class, InvocationTargetException.class }) {
            System.out.println("  " + c.getSimpleName() + " extends " + c.getSuperclass().getSimpleName());
        }
    }
}
