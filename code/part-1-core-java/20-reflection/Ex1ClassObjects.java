// Exercise 1: Class objects. Three ways to get one, their names,
// and walking up to the superclass and interfaces.
import java.util.Arrays;

interface Ex1Greeter {
    String greet();
}

class Ex1Animal {
}

class Ex1Dog extends Ex1Animal implements Ex1Greeter, Comparable<Ex1Dog> {
    public String greet() { return "Woof"; }
    public int compareTo(Ex1Dog other) { return 0; }
}

public class Ex1ClassObjects {
    public static void main(String[] args) throws ClassNotFoundException {
        // 1. A class literal: the type is known when you write the code
        Class<Ex1Dog> byLiteral = Ex1Dog.class;

        // 2. getClass(): ask an object for its runtime class
        Ex1Animal pet = new Ex1Dog();
        Class<?> byObject = pet.getClass();

        // 3. Class.forName: the name is just a String, known only at run time
        Class<?> byName = Class.forName("Ex1Dog");

        System.out.println("byLiteral = " + byLiteral);
        System.out.println("same object? " + (byLiteral == byObject) + ", " + (byObject == byName));

        Class<?> list = Class.forName("java.util.ArrayList");   // fully-qualified name
        System.out.println("getName()        = " + list.getName());
        System.out.println("getSimpleName()  = " + list.getSimpleName());
        System.out.println("getPackageName() = " + list.getPackageName());

        try {
            Class.forName("ArrayList");                          // not fully qualified
        } catch (ClassNotFoundException e) {
            System.out.println("forName(\"ArrayList\") -> " + e);
        }

        System.out.println("Ex1Dog superclass    = " + byLiteral.getSuperclass());
        System.out.println("Ex1Animal superclass = " + Ex1Animal.class.getSuperclass());
        System.out.println("Object superclass    = " + Object.class.getSuperclass());
        System.out.println("Ex1Dog interfaces    = " + Arrays.toString(byLiteral.getInterfaces()));

        // Every type has a Class object, even primitives and arrays
        System.out.println("int.class        = " + int.class + ", isPrimitive " + int.class.isPrimitive());
        System.out.println("String[].class   = " + String[].class.getName() + " / " + String[].class.getSimpleName());
        System.out.println("isInterface      = " + Ex1Greeter.class.isInterface());

        // isInstance is instanceof with a Class object
        System.out.println("Ex1Greeter.class.isInstance(pet) = " + Ex1Greeter.class.isInstance(pet));
    }
}
