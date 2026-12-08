// Exercise 4: inside an instance method, `this` is the object the method was
// called on. this.name means "the field", which matters when a parameter has
// the same name.
class Pet {
    String name;
    int age;

    // A simple constructor (lesson 08): runs once, when `new` creates the object
    Pet(String name, int age) {
        this.name = name;
        this.age = age;
    }

    void renameBroken(String name) {
        name = name;          // both sides are the parameter: the field is untouched
    }

    void rename(String name) {
        this.name = name;     // field = parameter
    }

    void birthday() {
        age++;                // no clash, so `age` already means this.age
    }

    boolean isSameAs(Pet other) {
        return this == other;
    }
}

public class Ex4This {
    public static void main(String[] args) {
        Pet rex = new Pet("Rex", 3);
        Pet tom = new Pet("Tom", 5);
        System.out.println(rex.name + " " + rex.age + ", " + tom.name + " " + tom.age);

        rex.renameBroken("Max");
        System.out.println("after renameBroken(\"Max\"): " + rex.name);
        rex.rename("Max");
        System.out.println("after rename(\"Max\"):       " + rex.name);

        rex.birthday();
        System.out.println(rex.name + " is now " + rex.age + ", " + tom.name + " is still " + tom.age);

        Pet same = rex;
        System.out.println("rex.isSameAs(same) = " + rex.isSameAs(same));
        System.out.println("rex.isSameAs(tom)  = " + rex.isSameAs(tom));

        // Without a no-argument constructor, `new Pet()` no longer compiles:
        //     Pet nameless = new Pet();
        // (full error in the lesson notes; constructors are lesson 08)
    }
}
