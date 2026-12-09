// Exercise 6: meta-annotations, i.e. annotations placed on annotation interfaces:
// @Target, @Inherited, @Repeatable and @Documented (plus @Retention from Ex5).
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Arrays;

// @Target limits where an annotation may be used. Ex6Endpoint is for methods only,
// so these two lines added at the end of this file
//
//     @Ex6Endpoint("/x")
//     class Ex6Somewhere {}
//
// give:
// Ex6MetaAnnotations.java:101: error: annotation interface not applicable to this kind of declaration
// @Ex6Endpoint("/x")
// ^
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Ex6Endpoint {
    String value();
}

// Several targets at once, written as an array.
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@interface Ex6Owned {
    String value();
}

// @Inherited: an annotation on a class that subclasses also appear to have.
// @Documented: javadoc shows this annotation in the docs of annotated classes.
@Documented
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@interface Ex6Audited {}

// @Repeatable: the same annotation may appear more than once. It needs a
// "container" annotation whose value() is an array of it. Without @Repeatable,
// the second @Ex6Tag below is rejected:
// Ex6MetaAnnotations.java:70: error: Ex6Tag is not a repeatable annotation interface
// @Ex6Tag("experimental")
// ^
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(Ex6Tags.class)
@interface Ex6Tag {
    String value();
}

@Retention(RetentionPolicy.RUNTIME)
@interface Ex6Tags {
    Ex6Tag[] value();
}

@Ex6Audited
@Ex6Owned("billing team")
class Ex6BaseService {
    @Ex6Endpoint("/status")
    void status() {}
}

class Ex6InvoiceService extends Ex6BaseService {}   // no annotations of its own

@Ex6Tag("fast")
@Ex6Tag("experimental")
class Ex6Tagged {}

@Ex6Tag("solo")
class Ex6TaggedOnce {}

public class Ex6MetaAnnotations {
    public static void main(String[] args) throws Exception {
        System.out.println("endpoint on status(): "
                + Ex6BaseService.class.getDeclaredMethod("status")
                        .getAnnotation(Ex6Endpoint.class).value());

        Class<?> child = Ex6InvoiceService.class;
        System.out.println("child has @Ex6Audited (inherited)? " + child.isAnnotationPresent(Ex6Audited.class));
        System.out.println("child has @Ex6Owned (not inherited)? " + child.isAnnotationPresent(Ex6Owned.class));
        System.out.println("child's own annotations: " + child.getDeclaredAnnotations().length);

        // Two @Ex6Tag are stored inside one @Ex6Tags container.
        Class<?> tagged = Ex6Tagged.class;
        System.out.println("getAnnotationsByType(Ex6Tag): "
                + Arrays.toString(tagged.getAnnotationsByType(Ex6Tag.class)));
        System.out.println("getAnnotation(Ex6Tag):  " + tagged.getAnnotation(Ex6Tag.class));
        System.out.println("getAnnotation(Ex6Tags): " + tagged.getAnnotation(Ex6Tags.class));
        // A single @Ex6Tag is stored as itself, with no container.
        System.out.println("used once, getAnnotation(Ex6Tag): "
                + Ex6TaggedOnce.class.getAnnotation(Ex6Tag.class));

        System.out.println("@Ex6Audited is @Documented? "
                + Ex6Audited.class.isAnnotationPresent(Documented.class));
    }
}
