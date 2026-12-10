// Exercise 5: the DECLARED (compile-time) type decides which methods you may
// call; the RUNTIME type decides which version runs. Upcasting is automatic,
// downcasting needs an explicit cast and is checked when the program runs.
//
// Broken version:
//     Ex5Pet p = new Ex5Dog();
//     p.fetch();               // Ex5Pet has no fetch()
// javac says:
//     Ex5CastsAndInstanceof.java:21: error: cannot find symbol
//             p.fetch();
//              ^
//       symbol:   method fetch()
//       location: variable p of type Ex5Pet
//     1 error
public class Ex5CastsAndInstanceof {
    public static void main(String[] args) {
        Ex5Pet p = new Ex5Dog();                 // upcast: implicit, always safe
        System.out.println("p.name() -> " + p.name());          // runs Ex5Dog's override
        System.out.println("runtime class: " + p.getClass().getSimpleName());

        Ex5Dog d = (Ex5Dog) p;                   // downcast: we promise it's really an Ex5Dog
        d.fetch();

        Ex5Pet[] pets = {new Ex5Dog(), new Ex5Fish(), new Ex5Pet()};
        for (Ex5Pet pet : pets) {
            if (pet instanceof Ex5Dog dog) {     // test + cast + new variable in one step
                dog.fetch();
            } else if (pet instanceof Ex5Fish fish) {
                fish.swim();
            } else {
                System.out.println(pet.name() + " does nothing special");
            }
        }

        Ex5Pet nothing = null;
        System.out.println("null instanceof Ex5Pet -> " + (nothing instanceof Ex5Pet));

        Ex5Pet fishAsPet = new Ex5Fish();
        // try/catch lets the program keep going after the error (lesson 12)
        try {
            Ex5Dog wrong = (Ex5Dog) fishAsPet;   // compiles, but fails at runtime
            wrong.fetch();
        } catch (ClassCastException e) {
            System.out.println(e.getMessage());
        }
    }
}

class Ex5Pet {
    String name() {
        return "pet";
    }
}

class Ex5Dog extends Ex5Pet {
    @Override
    String name() {
        return "dog";
    }

    void fetch() {
        System.out.println("dog fetches the ball");
    }
}

class Ex5Fish extends Ex5Pet {
    @Override
    String name() {
        return "fish";
    }

    void swim() {
        System.out.println("fish swims");
    }
}
