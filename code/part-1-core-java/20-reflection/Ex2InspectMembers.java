// Exercise 2: listing fields, methods and constructors, and decoding
// their modifiers. Lists are sorted by name: the JDK returns members
// in no particular order.
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Comparator;

class Ex2Shape {
    public String color = "red";
    protected int layer;
    private boolean visible;
}

class Ex2Circle extends Ex2Shape {
    public static final double PI_ISH = 3.14;
    public double radius;
    private String label;
    int id;

    public Ex2Circle() { }
    private Ex2Circle(double radius, String label) { this.radius = radius; this.label = label; }

    public double area() { return PI_ISH * radius * radius; }
    public void scale(double factor) { radius *= factor; }
    private String describe(String prefix, int digits) { return prefix + label; }
    static Ex2Circle unit() { return new Ex2Circle(1, "unit"); }
}

public class Ex2InspectMembers {
    public static void main(String[] args) {
        Class<?> c = Ex2Circle.class;

        System.out.println("getFields() - public, including inherited:");
        Field[] pub = c.getFields();
        Arrays.sort(pub, Comparator.comparing(Field::getName));
        for (Field f : pub) {
            System.out.println("  " + f.getName() + " from " + f.getDeclaringClass().getSimpleName());
        }

        System.out.println("getDeclaredFields() - every field declared in Ex2Circle itself:");
        Field[] all = c.getDeclaredFields();
        Arrays.sort(all, Comparator.comparing(Field::getName));
        for (Field f : all) {
            int m = f.getModifiers();
            System.out.printf("  %-7s %-7s mods=%-20s public? %-5s static? %s%n",
                    f.getType().getSimpleName(), f.getName(), "\"" + Modifier.toString(m) + "\"",
                    Modifier.isPublic(m), Modifier.isStatic(m));
        }

        System.out.println("getDeclaredMethods():");
        Method[] methods = c.getDeclaredMethods();
        Arrays.sort(methods, Comparator.comparing(Method::getName));
        for (Method m : methods) {
            System.out.println("  " + Modifier.toString(m.getModifiers()) + " "
                    + m.getReturnType().getSimpleName() + " " + m.getName()
                    + " params=" + Arrays.toString(m.getParameterTypes())
                    + " count=" + m.getParameterCount());
        }

        System.out.println("getMethods() count (public, incl. Object's): " + c.getMethods().length);

        System.out.println("getDeclaredConstructors():");
        Constructor<?>[] ctors = c.getDeclaredConstructors();
        Arrays.sort(ctors, Comparator.comparingInt(Constructor::getParameterCount));
        for (Constructor<?> k : ctors) {
            System.out.println("  " + k);
        }

        // toString of a Method shows the full signature
        Method area = methods[0];
        System.out.println("toString: " + area);
    }
}
