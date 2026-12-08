// Exercise 3: overriding = same signature in a subclass, chosen at RUNTIME by
// the object's class. Overloading = same name, different parameters, chosen at
// COMPILE TIME by the declared types of the arguments. @Override asks javac to
// check that a method really overrides something.
//
// Broken version (typo in the method name):
//     @Override
//     String sond() {          // typo for sound()
// javac says:
//     Ex3OverrideVsOverload.java:52: error: method does not override or implement a method from a supertype
//         @Override
//         ^
//     1 error
public class Ex3OverrideVsOverload {
    public static void main(String[] args) {
        Ex3Animal plain = new Ex3Animal();
        Ex3Animal cat = new Ex3Cat();          // declared Ex3Animal, really an Ex3Cat

        System.out.println("plain.speak() -> " + plain.speak());
        System.out.println("cat.speak()   -> " + cat.speak());   // the Ex3Cat override runs

        // Overloads: the compiler picks by the DECLARED type of the argument
        System.out.println("greet(plain) -> " + greet(plain));
        System.out.println("greet(cat)   -> " + greet(cat));               // still the Ex3Animal overload
        System.out.println("greet(new Ex3Cat()) -> " + greet(new Ex3Cat()));

        // Overloads inside one class
        Ex3Cat tom = new Ex3Cat();
        System.out.println(tom.speak(3));
    }

    static String greet(Ex3Animal a) {
        return "hello, animal";
    }

    static String greet(Ex3Cat c) {
        return "hello, cat";
    }
}

class Ex3Animal {
    String sound() {
        return "...";
    }

    String speak() {
        return "The animal says " + sound();
    }
}

class Ex3Cat extends Ex3Animal {
    @Override
    String sound() {                           // overrides: same name, same parameters
        return "meow";
    }

    @Override
    String speak() {
        return super.speak() + "!";            // runs the parent version, then adds to it
    }

    String speak(int times) {                  // overloads speak(): different parameters
        return "meow ".repeat(times).trim();
    }
}
