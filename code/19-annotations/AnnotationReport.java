// Full example for lesson 19: a tiny "TODO report" tool.
// Classes are marked with @ReportOwner and methods with (repeatable) @ReportTodo.
// The annotations themselves do nothing; AnnotationReport.main reads them at
// run time and prints a report, the way a framework reads @Component or @Test.
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

enum ReportPriority { HIGH, NORMAL, LOW }

/** Who looks after a class. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@interface ReportOwner {
    String value();                     // the team
    String contact() default "";
}

/** Work still to do on a method. May appear several times. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@Repeatable(ReportTodos.class)
@interface ReportTodo {
    String value();
    ReportPriority priority() default ReportPriority.NORMAL;
}

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface ReportTodos {
    ReportTodo[] value();
}

/** A note for human readers only: SOURCE retention, so the report can't see it. */
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
@interface ReportDraft {}

// ---- the code being reported on ----

@ReportOwner(value = "billing", contact = "billing@example.org")
class ReportInvoiceService {
    @ReportTodo(value = "validate tax ids", priority = ReportPriority.HIGH)
    @ReportTodo(value = "cache exchange rates", priority = ReportPriority.LOW)
    void createInvoice() {}

    @ReportTodo("use the new mail template")
    void sendReminder() {}

    void cancelInvoice() {}             // nothing to do here
}

@ReportOwner("platform")
@ReportDraft
class ReportMailService {
    @ReportTodo(value = "retry on timeout", priority = ReportPriority.HIGH)
    void send() {}
}

class ReportLegacyExport {              // no owner: the report flags it
    @ReportTodo("delete after the 2027 migration")
    void exportCsv() {}
}

public class AnnotationReport {

    public static void main(String[] args) {
        List<Class<?>> classes = List.of(
                ReportInvoiceService.class, ReportMailService.class, ReportLegacyExport.class);

        Map<ReportPriority, Integer> counts = new EnumMap<>(ReportPriority.class);
        List<String> unowned = new ArrayList<>();

        for (Class<?> c : classes) {
            ReportOwner owner = c.getAnnotation(ReportOwner.class);   // null if absent
            if (owner == null) {
                unowned.add(c.getSimpleName());
                System.out.println("== " + c.getSimpleName() + "  (NO OWNER)");
            } else {
                String contact = owner.contact().isEmpty() ? "" : ", " + owner.contact();
                System.out.println("== " + c.getSimpleName() + "  (owner: " + owner.value() + contact + ")");
            }

            // getDeclaredMethods() has no fixed order, so sort by name.
            Method[] methods = c.getDeclaredMethods();
            Arrays.sort(methods, Comparator.comparing(Method::getName));
            for (Method m : methods) {
                ReportTodo[] todos = m.getAnnotationsByType(ReportTodo.class);
                for (ReportTodo todo : todos) {
                    System.out.printf("   %-14s [%-6s] %s%n", m.getName(), todo.priority(), todo.value());
                    counts.merge(todo.priority(), 1, Integer::sum);
                }
            }
        }

        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        System.out.println();
        System.out.println("TODOs: " + total + " " + counts);
        System.out.println("classes without an owner: " + unowned);
        System.out.println("@ReportDraft seen on ReportMailService? "
                + ReportMailService.class.isAnnotationPresent(ReportDraft.class));
    }
}
