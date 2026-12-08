// Exercise 2: constructors are not inherited. Every constructor first runs a
// parent constructor, either one you call with super(...) or the implicit
// super() that javac inserts. So objects are built from the top (Object) down.
//
// Broken version (Ex2Vehicle has no no-arg constructor):
//     Ex2Car(String model) {
//         this.model = model;        // javac inserts super() here, which doesn't exist
//     }
// javac says:
//     Ex2ConstructorChain.java:44: error: constructor Ex2Vehicle in class Ex2Vehicle cannot be applied to given types;
//         Ex2Car(String model) {
//                              ^
//       required: int
//       found:    no arguments
//       reason: actual and formal argument lists differ in length
//     1 error
public class Ex2ConstructorChain {
    public static void main(String[] args) {
        System.out.println("-- new Ex2SportsCar(\"Zed\") --");
        Ex2SportsCar car = new Ex2SportsCar("Zed");
        System.out.println("built: " + car.describe());

        System.out.println("-- new Ex2Child() --");
        new Ex2Child();
    }
}

class Ex2Vehicle {
    private final int wheels;

    Ex2Vehicle(int wheels) {               // the only constructor: there's no Ex2Vehicle()
        System.out.println("1. Ex2Vehicle(" + wheels + ")");
        this.wheels = wheels;
    }

    int getWheels() {
        return wheels;
    }
}

class Ex2Car extends Ex2Vehicle {
    private final String model;

    Ex2Car(String model) {
        System.out.println("0. Ex2Car prologue");   // Java 25: code that doesn't use `this` may run before super(...)
        super(4);                          // fixed: call the parent constructor explicitly
        System.out.println("2. Ex2Car(" + model + ")");
        this.model = model;
    }

    String describe() {
        return model + " on " + getWheels() + " wheels";
    }
}

class Ex2SportsCar extends Ex2Car {
    Ex2SportsCar(String model) {
        super(model);
        System.out.println("3. Ex2SportsCar(" + model + ")");
    }
}

class Ex2Base {
    Ex2Base() {
        System.out.println("Ex2Base() runs first");
    }
}

class Ex2Child extends Ex2Base {
    Ex2Child() {
        // no super() written: javac inserts super(); here
        System.out.println("Ex2Child() runs second");
    }
}
