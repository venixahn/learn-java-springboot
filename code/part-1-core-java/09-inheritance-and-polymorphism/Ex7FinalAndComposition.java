// Exercise 7: `final` stops overriding (on a method) or extending (on a class),
// a class has exactly one parent, and "has-a" (composition) is often a better
// fit than "is-a" (inheritance).
//
// Broken version A (override a final method), added at the end of Ex7Savings:
//     @Override
//     String bankName() { return "Other Bank"; }
// javac says:
//     Ex7FinalAndComposition.java:59: error: bankName() in Ex7Savings cannot override bankName() in Ex7Account
//         String bankName() { return "Other Bank"; }
//                ^
//       overridden method is final
//     1 error
//
// Broken version B (extend a final class), added at the end of the file:
//     class Ex7MyString extends String { }
// javac says:
//     Ex7FinalAndComposition.java:92: error: cannot inherit from final String
//     class Ex7MyString extends String { }
//                               ^
//     1 error
//
// Broken version C (two parents), added at the end of the file:
//     class Ex7Both extends Ex7Account, Ex7Engine { }
// javac says:
//     Ex7FinalAndComposition.java:92: error: '{' expected
//     class Ex7Both extends Ex7Account, Ex7Engine { }
//                                     ^
//     1 error
public class Ex7FinalAndComposition {
    public static void main(String[] args) {
        Ex7Account acc = new Ex7Savings();
        System.out.println(acc.bankName() + " / " + acc.type());

        // Composition: an Ex7Car HAS an Ex7Engine and forwards work to it
        Ex7Car car = new Ex7Car(new Ex7Engine(150));
        car.drive();
        System.out.println("horsepower: " + car.horsepower());
    }
}

class Ex7Account {
    final String bankName() {                // final: subclasses can't change this
        return "Java Bank";
    }

    String type() {
        return "account";
    }
}

class Ex7Savings extends Ex7Account {
    @Override
    String type() {                          // a normal method can still be overridden
        return "savings";
    }
}

class Ex7Engine {
    private final int hp;

    Ex7Engine(int hp) {
        this.hp = hp;
    }

    void start() {
        System.out.println("engine (" + hp + " hp) starts");
    }

    int getHp() {
        return hp;
    }
}

class Ex7Car {                               // a car is not an engine, so no `extends`
    private final Ex7Engine engine;          // has-a: the car owns an engine

    Ex7Car(Ex7Engine engine) {
        this.engine = engine;
    }

    void drive() {
        engine.start();                      // delegation: let the part do the work
        System.out.println("car drives");
    }

    int horsepower() {
        return engine.getHp();
    }
}
