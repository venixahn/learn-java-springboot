// Exercise 3: java.time objects are immutable. plusDays returns a new
// object; ignoring the return value is a silent bug.
import java.time.LocalDate;

public class Ex3ImmutableBug {
    static LocalDate dueDateBuggy(LocalDate borrowed) {
        LocalDate due = borrowed;
        due.plusDays(14);                  // result thrown away
        return due;
    }

    static LocalDate dueDateFixed(LocalDate borrowed) {
        return borrowed.plusDays(14);      // use the returned object
    }

    public static void main(String[] args) {
        LocalDate borrowed = LocalDate.of(2026, 12, 8);
        System.out.println("borrowed       " + borrowed);
        System.out.println("buggy due date " + dueDateBuggy(borrowed));
        System.out.println("fixed due date " + dueDateFixed(borrowed));

        // Reassigning the variable is the usual way to "update" it.
        LocalDate d = borrowed;
        d = d.plusDays(1);
        System.out.println("d after d = d.plusDays(1): " + d + ", borrowed still " + borrowed);

        // Calls chain, because each returns a new object.
        LocalDate chained = borrowed.plusMonths(1).withDayOfMonth(1).minusDays(1);
        System.out.println("last day of borrowed's month: " + chained);

        // Two equal values are equals() even though they are different objects.
        LocalDate a = LocalDate.of(2026, 12, 22);
        LocalDate b = borrowed.plusDays(14);
        System.out.println("a.equals(b) = " + a.equals(b) + ", a == b: " + (a == b));
    }
}
