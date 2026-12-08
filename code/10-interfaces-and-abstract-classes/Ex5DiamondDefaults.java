// Exercise 5: when a class inherits two default methods with the same
// signature from two interfaces, javac refuses to guess. The class must
// override the method; inside, it can pick one or both with X.super.m().
// A method inherited from a superCLASS beats any interface default.
//
// Broken version (Ex5Frog without its own move()):
//     class Ex5Frog implements Ex5Walker, Ex5Swimmer { }
// javac says:
//     Ex5DiamondDefaults.java:37: error: types Ex5Walker and Ex5Swimmer are incompatible;
//     class Ex5Frog implements Ex5Walker, Ex5Swimmer { }
//     ^
//       class Ex5Frog inherits unrelated defaults for move() from types Ex5Walker and Ex5Swimmer
//     1 error
public class Ex5DiamondDefaults {
    public static void main(String[] args) {
        Ex5Frog frog = new Ex5Frog();
        System.out.println("frog:  " + frog.move());

        Ex5Walker asWalker = frog;                    // the variable's type doesn't matter:
        Ex5Swimmer asSwimmer = frog;                  // the object's move() runs
        System.out.println("as Ex5Walker:  " + asWalker.move());
        System.out.println("as Ex5Swimmer: " + asSwimmer.move());

        System.out.println("duck:  " + new Ex5Duck().move());
        System.out.println("robot: " + new Ex5Robot().move());
    }
}

interface Ex5Walker {
    default String move() { return "walks"; }
}

interface Ex5Swimmer {
    default String move() { return "swims"; }
}

class Ex5Frog implements Ex5Walker, Ex5Swimmer {
    @Override
    public String move() {                            // the fix: resolve the conflict
        return Ex5Walker.super.move() + ", then " + Ex5Swimmer.super.move();
    }
}

class Ex5Duck implements Ex5Walker, Ex5Swimmer {
    @Override
    public String move() {
        return Ex5Swimmer.super.move();               // simply pick one
    }
}

class Ex5Machine {
    public String move() { return "rolls on wheels"; }
}

class Ex5Robot extends Ex5Machine implements Ex5Walker {
    // no conflict: the superclass method wins over the interface default
}
