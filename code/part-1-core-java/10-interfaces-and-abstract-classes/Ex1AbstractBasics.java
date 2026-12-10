// Exercise 1: an abstract class can have fields, a constructor and normal
// methods, but it can't be instantiated. A subclass must implement every
// abstract method, or be declared abstract itself.
//
// Broken version 1 (in main):
//     Ex1Animal x = new Ex1Animal("generic");
// javac says:
//     Ex1AbstractBasics.java:24: error: Ex1Animal is abstract; cannot be instantiated
//             Ex1Animal x = new Ex1Animal("generic");
//                           ^
//     1 error
//
// Broken version 2 (Ex1Fish without its sound() method):
//     class Ex1Fish extends Ex1Animal {
//         Ex1Fish(String name) { super(name); }
//     }
// javac says:
//     Ex1AbstractBasics.java:60: error: Ex1Fish is not abstract and does not override abstract method sound() in Ex1Animal
//     class Ex1Fish extends Ex1Animal {
//     ^
//     1 error
public class Ex1AbstractBasics {
    public static void main(String[] args) {
        Ex1Animal[] animals = {new Ex1Dog("Rex"), new Ex1Fish("Nemo"), new Ex1Puppy("Bit")};
        for (Ex1Animal a : animals) {
            System.out.println(a.introduce());
        }
        System.out.println("animals created: " + Ex1Animal.getCount());

        Ex1Pet bird = new Ex1Parrot("Tweety", "Granny");
        System.out.println(bird.introduce() + ", owned by " + bird.owner());
    }
}

abstract class Ex1Animal {
    private static int count = 0;
    private final String name;                       // state

    Ex1Animal(String name) {                         // constructor, called via super(...)
        this.name = name;
        count++;
    }

    abstract String sound();                         // no body: subclasses decide

    String introduce() {                             // a normal method using the abstract one
        return name + " says " + sound();
    }

    static int getCount() { return count; }
}

class Ex1Dog extends Ex1Animal {
    Ex1Dog(String name) { super(name); }

    @Override
    String sound() { return "woof"; }
}

class Ex1Fish extends Ex1Animal {
    Ex1Fish(String name) { super(name); }

    @Override
    String sound() { return "..."; }                 // the fix: implement it
}

class Ex1Puppy extends Ex1Dog {                      // inherits Ex1Dog's sound()
    Ex1Puppy(String name) { super(name); }

    @Override
    String sound() { return "yip (" + super.sound() + ")"; }
}

abstract class Ex1Pet extends Ex1Animal {            // still abstract: allowed to leave sound() open
    Ex1Pet(String name) { super(name); }

    abstract String owner();                         // and to add more abstract methods
}

class Ex1Parrot extends Ex1Pet {                     // concrete: implements both
    private final String owner;

    Ex1Parrot(String name, String owner) {
        super(name);
        this.owner = owner;
    }

    @Override
    String sound() { return "tweet"; }

    @Override
    String owner() { return owner; }
}
