// Exercise 7: private access works both ways between an outer class and its
// nested classes. Since Java 11 they form a "nest": the JVM itself lets
// nestmates use each other's private members, so javac no longer has to
// generate hidden access$000-style synthetic accessor methods.
import java.util.Arrays;

public class Ex7Nestmates {
    private int secret = 42;

    private static String whisper() {
        return "outer's private static method";
    }

    class Inner {
        private String innerSecret = "inner's private field";

        String readOuter() {
            return "inner reads outer: " + secret + ", " + whisper();
        }
    }

    static class Nested {
        private int hidden = 7;

        private String peek() {
            return "nested's private method";
        }
    }

    String readNested() {
        Inner in = new Inner();
        Nested n = new Nested();
        return "outer reads nested: " + in.innerSecret + ", " + n.hidden + ", " + n.peek();
    }

    public static void main(String[] args) {
        Ex7Nestmates outer = new Ex7Nestmates();
        System.out.println(outer.new Inner().readOuter());
        System.out.println(outer.readNested());

        Runnable anon = new Runnable() {
            @Override
            public void run() {
                System.out.println("anonymous reads outer: " + outer.secret);
            }
        };
        anon.run();

        System.out.println("nest host of Inner:  " + Inner.class.getNestHost().getName());
        System.out.println("nest host of anon:   " + anon.getClass().getNestHost().getName());
        System.out.println("nestmates? " + Nested.class.isNestmateOf(Inner.class)
                + ", with String? " + Nested.class.isNestmateOf(String.class));
        System.out.println("nest members:");
        Arrays.stream(Ex7Nestmates.class.getNestMembers())
                .map(Class::getName)
                .sorted()
                .forEach(name -> System.out.println("  " + name));
    }
}
