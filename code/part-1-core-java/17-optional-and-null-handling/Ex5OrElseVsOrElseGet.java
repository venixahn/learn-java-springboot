// Exercise 5: orElse(x) evaluates x before the call, even when the Optional
// has a value; orElseGet(supplier) only calls the supplier when it is empty.
import java.util.Optional;

public class Ex5OrElseVsOrElseGet {
    static int loads = 0;

    static String loadDefault() {         // stands in for something slow
        loads++;
        System.out.println("    loadDefault() runs");
        return "default";
    }

    public static void main(String[] args) {
        Optional<String> present = Optional.of("cached");
        Optional<String> empty = Optional.empty();

        System.out.println("present.orElse(loadDefault()):");
        System.out.println("    -> " + present.orElse(loadDefault()));
        System.out.println("present.orElseGet(Ex5OrElseVsOrElseGet::loadDefault):");
        System.out.println("    -> " + present.orElseGet(Ex5OrElseVsOrElseGet::loadDefault));
        System.out.println("empty.orElse(loadDefault()):");
        System.out.println("    -> " + empty.orElse(loadDefault()));
        System.out.println("empty.orElseGet(Ex5OrElseVsOrElseGet::loadDefault):");
        System.out.println("    -> " + empty.orElseGet(Ex5OrElseVsOrElseGet::loadDefault));
        System.out.println("loadDefault() ran " + loads + " times, needed 2");

        System.out.println("empty.orElse(\"guest\") -> " + empty.orElse("guest") + "   (a constant: orElse is fine)");
    }
}
