// Exercise 1: where annotations can go. One annotation interface, Ex1Note,
// placed on a class, a field, a constructor, a method, a parameter and a
// local variable, then read back at run time where that is possible.
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;

// No @Target: usable on every kind of declaration (but not on type uses).
@Retention(RetentionPolicy.RUNTIME)
@interface Ex1Note {
    String value();
}

// A type-use annotation: it goes on a use of a type, not on a declaration.
@Target(ElementType.TYPE_USE)
@interface Ex1NonEmpty {}

@Ex1Note("on a class")
public class Ex1Placement {

    @Ex1Note("on a field")
    private int count;

    @Ex1Note("on a constructor")
    Ex1Placement() {}

    @Ex1Note("on a method")
    void greet(@Ex1Note("on a parameter") String name) {
        @Ex1Note("on a local variable")
        String message = "Hello, " + name;
        System.out.println(message);
    }

    // Several annotations can sit on one declaration, and an annotation is a
    // modifier, so it may also appear among the other modifiers.
    @Deprecated
    @SuppressWarnings("unused")
    public @Ex1Note("among modifiers") static void helper() {}

    // Type-use annotations: on the element type of a List and on a return type.
    static List<@Ex1NonEmpty String> names() {
        return List.of("Ada", "Linus");
    }

    public static void main(String[] args) throws Exception {
        new Ex1Placement().greet("Ada");
        System.out.println(names());

        Class<Ex1Placement> c = Ex1Placement.class;
        System.out.println("class:       " + c.getAnnotation(Ex1Note.class).value());
        System.out.println("field:       "
                + c.getDeclaredField("count").getAnnotation(Ex1Note.class).value());
        System.out.println("constructor: "
                + c.getDeclaredConstructor().getAnnotation(Ex1Note.class).value());
        var greet = c.getDeclaredMethod("greet", String.class);
        System.out.println("method:      " + greet.getAnnotation(Ex1Note.class).value());
        System.out.println("parameter:   "
                + greet.getParameters()[0].getAnnotation(Ex1Note.class).value());
        System.out.println("helper has " + c.getDeclaredMethod("helper").getAnnotations().length
                + " run-time annotations (@SuppressWarnings is not kept)");
        // A local variable has no run-time handle at all: its annotation is
        // only seen by the compiler and annotation processors.
    }
}
