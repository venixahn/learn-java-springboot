// Exercise 1: "extends" makes an is-a relationship. The child inherits the
// parent's non-private fields and methods; private fields exist inside the child object
// but can only be reached through the parent's non-private methods.
public class Ex1ExtendsBasics {
    public static void main(String[] args) {
        Ex1Dog rex = new Ex1Dog("Rex");
        rex.eat();                       // inherited from Ex1Animal
        rex.bark();                      // defined in Ex1Dog
        System.out.println("name via getter: " + rex.getName());
        System.out.println("legs (protected field): " + rex.legs);
        rex.describe();

        // Every Ex1Dog is an Ex1Animal, and every class is an Object
        System.out.println("rex instanceof Ex1Dog    -> " + (rex instanceof Ex1Dog));
        System.out.println("rex instanceof Ex1Animal -> " + (rex instanceof Ex1Animal));
        System.out.println("rex instanceof Object    -> " + (rex instanceof Object));
        System.out.println("parent class: " + Ex1Dog.class.getSuperclass().getSimpleName());
        System.out.println("grandparent:  " + Ex1Animal.class.getSuperclass().getName());

        // A plain Ex1Animal is not an Ex1Dog: it has no bark()
        Ex1Animal generic = new Ex1Animal("Blob");
        System.out.println("generic instanceof Ex1Dog -> " + (generic instanceof Ex1Dog));
    }
}

class Ex1Animal {
    private String name;          // not inherited: exists in every Ex1Dog, but Ex1Dog can't name it
    protected int legs = 4;       // visible to subclasses (and the same package)

    Ex1Animal(String name) {
        this.name = name;
    }

    String getName() {
        return name;
    }

    void eat() {
        System.out.println(name + " eats");
    }
}

class Ex1Dog extends Ex1Animal {
    Ex1Dog(String name) {
        super(name);
    }

    void bark() {
        System.out.println(getName() + " barks");   // `name` directly would not compile
    }

    void describe() {
        // System.out.println(name);  ->  error: name has private access in Ex1Animal
        System.out.println(getName() + " has " + legs + " legs");
    }
}
