// Exercise 3: interfaces as "can-do" contracts. A class extends one class but
// can implement many interfaces, and unrelated classes can share an interface.
// Interface methods are implicitly public and abstract; interface fields are
// implicitly public static final (constants).
//
// Broken version 1 (in Ex3Duck, leaving out "public"):
//     @Override
//     void swim() { ... }
// javac says:
//     Ex3MultipleInterfaces.java:73: error: swim() in Ex3Duck cannot implement swim() in Ex3Swimmer
//         void swim() { System.out.println(name + " paddles"); }
//              ^
//       attempting to assign weaker access privileges; was public
//     1 error
//
// Broken version 2 (in main):
//     Ex3Flyer.MAX_ALTITUDE_M = 20_000;
// javac says:
//     Ex3MultipleInterfaces.java:41: error: cannot assign a value to static final variable MAX_ALTITUDE_M
//             Ex3Flyer.MAX_ALTITUDE_M = 20_000;
//                     ^
//     1 error
import java.util.ArrayList;
import java.util.List;

public class Ex3MultipleInterfaces {
    public static void main(String[] args) {
        Ex3Duck duck = new Ex3Duck("Donald");
        Ex3Swimmer[] pool = {duck, new Ex3Fish()};
        Ex3Flyer[] sky = {duck, new Ex3Plane()};

        System.out.println("-- swimmers --");
        for (Ex3Swimmer s : pool) {
            s.swim();
        }
        System.out.println("-- flyers --");
        for (Ex3Flyer f : sky) {
            f.fly();
        }

        System.out.println("max altitude: " + Ex3Flyer.MAX_ALTITUDE_M + " m");
        System.out.println("duck is a Swimmer: " + (duck instanceof Ex3Swimmer)
                + ", a Flyer: " + (duck instanceof Ex3Flyer)
                + ", a Bird: " + (duck instanceof Ex3Bird));

        // Programming to an interface: the variable's type is the List
        // interface, the object is one particular implementation (lesson 13).
        List<String> names = new ArrayList<>();
        names.add("Donald");
        names.add("Daisy");
        System.out.println(names + " is an " + names.getClass().getSimpleName());
    }
}

interface Ex3Swimmer {
    void swim();                                  // implicitly public abstract
}

interface Ex3Flyer {
    int MAX_ALTITUDE_M = 12_000;                  // implicitly public static final
    void fly();
}

class Ex3Bird {
    protected final String name;
    Ex3Bird(String name) { this.name = name; }
}

class Ex3Duck extends Ex3Bird implements Ex3Swimmer, Ex3Flyer {   // one class, two interfaces
    Ex3Duck(String name) { super(name); }

    @Override
    public void swim() { System.out.println(name + " paddles"); }

    @Override
    public void fly() { System.out.println(name + " flaps low over the pond"); }
}

class Ex3Fish implements Ex3Swimmer {
    @Override
    public void swim() { System.out.println("fish wiggles its tail"); }
}

class Ex3Plane implements Ex3Flyer {
    @Override
    public void fly() { System.out.println("plane cruises at " + MAX_ALTITUDE_M + " m"); }
}
