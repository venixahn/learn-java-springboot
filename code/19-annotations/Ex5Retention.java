// Exercise 5: @Retention decides how long an annotation lives.
// SOURCE: dropped by javac. CLASS (the default): written to the .class file
// but not loaded at run time. RUNTIME: visible to code running in the JVM.
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.SOURCE)
@interface Ex5Source {}

@Retention(RetentionPolicy.CLASS)
@interface Ex5Class {}

@interface Ex5NoRetention {}          // no @Retention at all: same as CLASS

@Retention(RetentionPolicy.RUNTIME)
@interface Ex5Runtime {}

@Ex5Source
@Ex5Class
@Ex5NoRetention
@Ex5Runtime
public class Ex5Retention {

    @Override                         // @Override itself is SOURCE
    public String toString() {
        return "Ex5Retention";
    }

    @Deprecated                       // @Deprecated is RUNTIME
    void old() {}

    public static void main(String[] args) throws Exception {
        Class<Ex5Retention> c = Ex5Retention.class;
        System.out.println("SOURCE  visible at run time? " + c.isAnnotationPresent(Ex5Source.class));
        System.out.println("CLASS   visible at run time? " + c.isAnnotationPresent(Ex5Class.class));
        System.out.println("default visible at run time? " + c.isAnnotationPresent(Ex5NoRetention.class));
        System.out.println("RUNTIME visible at run time? " + c.isAnnotationPresent(Ex5Runtime.class));
        System.out.println("all run-time annotations on the class: " + c.getAnnotations().length);

        System.out.println("@Override on toString()?  "
                + c.getDeclaredMethod("toString").isAnnotationPresent(Override.class));
        System.out.println("@Deprecated on old()?     "
                + c.getDeclaredMethod("old").isAnnotationPresent(Deprecated.class));

        // The meta-annotation can be read too: which policy does each one use?
        System.out.println("Override   retention: " + Override.class.getAnnotation(Retention.class).value());
        System.out.println("Deprecated retention: " + Deprecated.class.getAnnotation(Retention.class).value());
        System.out.println("Ex5Runtime retention: " + Ex5Runtime.class.getAnnotation(Retention.class).value());
    }
}
