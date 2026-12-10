// Exercise 4: declaring your own annotation interfaces with @interface:
// elements, defaults, the `value` shorthand, and the allowed element types.
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

enum Ex4Level { LOW, NORMAL, HIGH }

// An annotation can be the type of another annotation's element.
@Retention(RetentionPolicy.RUNTIME)
@interface Ex4Contact {
    String name();
    String email() default "";
}

// Every allowed kind of element type, most of them with a default.
@Retention(RetentionPolicy.RUNTIME)
@interface Ex4Info {
    String author();                                  // String, no default: required
    int version() default 1;                          // a primitive
    Ex4Level level() default Ex4Level.NORMAL;         // an enum
    Class<?> handler() default Object.class;          // a Class
    Ex4Contact contact() default @Ex4Contact(name = "nobody");  // an annotation
    String[] tags() default {};                       // an array of any of these
}

// An element named `value` can be set without writing its name,
// as long as it is the only element given.
@Retention(RetentionPolicy.RUNTIME)
@interface Ex4Label {
    String value();
    boolean visible() default true;
}

// No elements at all: a "marker" annotation.
@Retention(RetentionPolicy.RUNTIME)
@interface Ex4Marker {}

// Element types that are NOT allowed, e.g.
//
//     @interface Ex4Bad { Object data(); Integer count(); java.util.List<String> names(); }
//
// in a file Ex4Bad.java of its own, give this error once per element (3 times):
// Ex4Bad.java:1: error: invalid type for annotation interface element
//
// Element values must be compile-time constants, never null:
//     @Ex4Label(null)      -> error: element value must be a constant expression
//     @Ex4Label(someField) -> error: element value must be a constant expression  (unless someField is a constant)
// A required element left out, or a misspelt one:
//     @Ex4Info             -> error: annotation @Ex4Info is missing a default value for the element 'author'
//     @Ex4Info(author = "Ada", colour = "red")
//                          -> error: cannot find symbol
//                               symbol:   method colour()
//                               location: @interface Ex4Info

public class Ex4CustomAnnotation {
    static final String PREFIX = "v";                 // a constant: allowed below

    @Ex4Info(author = "Ada")
    void defaultsOnly() {}

    @Ex4Info(author = "Linus", version = 3, level = Ex4Level.HIGH,
             handler = String.class,
             contact = @Ex4Contact(name = "Linus", email = "linus@kernel.example"),
             tags = {"core", "fast"})
    void everything() {}

    @Ex4Info(author = "Grace", tags = "single")       // one-element array: braces optional
    void oneTag() {}

    @Ex4Label("shorthand")                            // same as @Ex4Label(value = "shorthand")
    void shorthand() {}

    @Ex4Label(value = PREFIX + "2", visible = false)  // two elements: `value =` is required
    void longhand() {}

    @Ex4Marker
    void marked() {}

    public static void main(String[] args) throws Exception {
        for (String name : new String[] {"defaultsOnly", "everything", "oneTag",
                                         "shorthand", "longhand", "marked"}) {
            var method = Ex4CustomAnnotation.class.getDeclaredMethod(name);
            for (var a : method.getAnnotations()) {
                System.out.println(name + ": " + a);
            }
        }

        // Elements are read back by calling them like methods.
        Ex4Info info = Ex4CustomAnnotation.class.getDeclaredMethod("everything")
                .getAnnotation(Ex4Info.class);
        System.out.println("author = " + info.author() + ", level = " + info.level()
                + ", tags.length = " + info.tags().length
                + ", contact = " + info.contact().name());
        System.out.println("annotationType = " + info.annotationType().getSimpleName()
                + ", is an interface? " + Ex4Info.class.isInterface());
    }
}
