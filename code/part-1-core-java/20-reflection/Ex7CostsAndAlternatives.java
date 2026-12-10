// Exercise 7: what reflection gives up. A typo in a direct call is a
// compile error; the same typo through reflection compiles and fails at
// run time. MethodHandles are the faster, checked-once alternative.
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;

public class Ex7CostsAndAlternatives {
    public static void main(String[] args) throws Throwable {
        String s = "reflection";

        // Direct call with a typo does not compile:
        //   System.out.println(s.toUppercase());
        //   error: cannot find symbol
        //     symbol:   method toUppercase()
        //     location: variable s of type String
        System.out.println("direct:     " + s.toUpperCase());

        // The same typo through reflection compiles fine and fails only when run
        try {
            Method m = String.class.getMethod("toUppercase");
            System.out.println(m.invoke(s));
        } catch (NoSuchMethodException e) {
            System.out.println("reflective: " + e);
        }

        // The return type is lost too: invoke returns Object, so a cast is needed
        Method upper = String.class.getMethod("toUpperCase");
        Object raw = upper.invoke(s);
        String text = (String) raw;
        System.out.println("reflective: " + text);

        // Wrong argument types are also a run-time problem, not a compile error
        Method charAt = String.class.getMethod("charAt", int.class);
        try {
            charAt.invoke(s, "0");
        } catch (IllegalArgumentException e) {
            System.out.println("charAt.invoke(s, \"0\") -> " + e.getMessage());
        }

        // MethodHandles: look the method up once (type checked at lookup),
        // then call it like a function. No Method object, no access check per call.
        MethodHandle h = MethodHandles.lookup()
                .findVirtual(String.class, "toUpperCase", MethodType.methodType(String.class));
        String viaHandle = (String) h.invokeExact(s);
        System.out.println("handle:     " + viaHandle + "  type " + h.type());

        try {
            MethodHandles.lookup().findVirtual(String.class, "toUppercase", MethodType.methodType(String.class));
        } catch (NoSuchMethodException e) {
            System.out.println("handle typo -> " + e.getMessage());
        }
    }
}
