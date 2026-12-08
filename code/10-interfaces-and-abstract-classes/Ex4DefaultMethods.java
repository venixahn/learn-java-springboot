// Exercise 4: an interface can carry code. A default method has a body that
// implementing classes inherit (and may override); a static method belongs to
// the interface itself; a private method is a helper only the interface's own
// methods can call.
//
// Broken version (in main, calling the static method through an object):
//     System.out.println(en.formal("Ada"));
// javac says:
//     Ex4DefaultMethods.java:25: error: illegal static interface method call
//             System.out.println(en.formal("Ada"));
//                                         ^
//       the receiver expression should be replaced with the type qualifier 'Ex4Greeter'
//     1 error
public class Ex4DefaultMethods {
    public static void main(String[] args) {
        Ex4Greeter en = new Ex4English();
        Ex4Greeter fr = new Ex4French();
        Ex4Greeter pirate = new Ex4Pirate();

        for (Ex4Greeter g : new Ex4Greeter[] {en, fr, pirate}) {
            System.out.println(g.greet("Ada"));        // default method (or an override)
        }
        System.out.println(Ex4Greeter.formal("Ada")); // static method: called on the interface
        System.out.println(Ex4Greeter.formal(""));
    }
}

interface Ex4Greeter {
    String hello();                                // the one abstract method

    default String greet(String name) {            // inherited by every implementer
        return frame(hello() + ", " + name + "!");
    }

    static String formal(String name) {            // belongs to Ex4Greeter, not to objects
        return name.isEmpty() ? "Dear guest" : frame("Dear " + name);
    }

    private static String frame(String text) {     // helper, hidden from implementers and callers
        return "[ " + text + " ]";
    }
}

class Ex4English implements Ex4Greeter {
    @Override
    public String hello() { return "Hello"; }
}

class Ex4French implements Ex4Greeter {
    @Override
    public String hello() { return "Bonjour"; }
}

class Ex4Pirate implements Ex4Greeter {
    @Override
    public String hello() { return "Ahoy"; }

    @Override
    public String greet(String name) {             // replaces the default
        return "Ahoy, " + name + ", ye landlubber!";
    }
}
