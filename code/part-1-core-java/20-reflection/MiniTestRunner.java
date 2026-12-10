// Full example: a tiny JUnit-style test runner. It loads a class by name,
// finds the methods marked @Check, runs each on a fresh instance and
// reports pass / fail, all through reflection.
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

// The marker. RUNTIME retention, or reflection could not see it.
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Check {
    String value() default "";      // optional display name
}

// What the runner throws when a check fails, like JUnit's AssertionFailedError
class CheckFailed extends RuntimeException {
    CheckFailed(String message) { super(message); }
}

// The code under test, and the class full of checks for it
class PriceCalculator {
    int total(int price, int quantity) { return price * quantity; }

    int withDiscount(int price, int percent) {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("percent out of range: " + percent);
        }
        return price - price * percent / 100;
    }
}

class PriceCalculatorChecks {
    private final PriceCalculator calc = new PriceCalculator();

    static void assertEquals(int expected, int actual) {
        if (expected != actual) {
            throw new CheckFailed("expected " + expected + " but was " + actual);
        }
    }

    @Check("total multiplies price by quantity")
    void totalMultiplies() { assertEquals(60, calc.total(20, 3)); }

    @Check
    void discountTenPercent() { assertEquals(90, calc.withDiscount(100, 10)); }

    @Check
    void discountRoundsDown() { assertEquals(66, calc.withDiscount(99, 33)); }   // wrong expectation: it is 67

    @Check("a bad percent is rejected")
    void badPercent() { calc.withDiscount(100, 150); }                          // throws

    @Check
    static void staticCheck() { }                                               // skipped by the runner

    void helperNotACheck() { throw new IllegalStateException("never runs"); }
}

public class MiniTestRunner {
    public static void main(String[] args) throws ReflectiveOperationException {
        String className = args.length > 0 ? args[0] : "PriceCalculatorChecks";
        Class<?> type = Class.forName(className);

        // 1. Find the @Check methods. getDeclaredMethods has no defined order: sort by name.
        List<Method> checks = new ArrayList<>();
        for (Method m : type.getDeclaredMethods()) {
            if (m.isAnnotationPresent(Check.class)) {
                checks.add(m);
            }
        }
        checks.sort(Comparator.comparing(Method::getName));
        System.out.println("Running " + checks.size() + " checks in " + type.getSimpleName());

        int passed = 0;
        int failed = 0;
        for (Method m : checks) {
            String name = m.getAnnotation(Check.class).value();
            String label = name.isEmpty() ? m.getName() : name;

            // 2. Validate the signature, as JUnit does
            if (Modifier.isStatic(m.getModifiers()) || m.getParameterCount() != 0) {
                System.out.println("  SKIP " + label + ": must be non-static with no parameters");
                continue;
            }

            // 3. A fresh instance per check, so checks cannot affect each other
            Object instance = type.getDeclaredConstructor().newInstance();
            m.setAccessible(true);
            try {
                m.invoke(instance);
                System.out.println("  PASS " + label);
                passed++;
            } catch (InvocationTargetException e) {
                // 4. Unwrap: the real failure is the cause
                Throwable cause = e.getCause();
                String kind = cause instanceof CheckFailed ? "FAIL" : "ERROR";
                System.out.println("  " + kind + " " + label + ": " + cause);
                failed++;
            }
        }
        System.out.println(passed + " passed, " + failed + " failed");
        System.out.println("ignored (no @Check): " + Arrays.stream(type.getDeclaredMethods())
                .filter(m -> !m.isAnnotationPresent(Check.class))
                .map(Method::getName).sorted().toList());
    }
}
