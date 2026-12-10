// Exercise 4: arithmetic, comparison and the distance between dates.
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

public class Ex4Arithmetic {
    public static void main(String[] args) {
        LocalDate start = LocalDate.of(2026, 1, 31);
        System.out.println("start               " + start);
        System.out.println("plusDays(1)         " + start.plusDays(1));
        System.out.println("minusYears(1)       " + start.minusYears(1));
        System.out.println("plus(3, DAYS)       " + start.plus(3, ChronoUnit.DAYS));
        System.out.println("withDayOfMonth(1)   " + start.withDayOfMonth(1));
        System.out.println("with(next MONDAY)   " + start.with(TemporalAdjusters.next(DayOfWeek.MONDAY)));

        // Month-end clamping: there is no Feb 31, so the day is clamped.
        System.out.println();
        System.out.println("Jan 31 plusMonths(1) = " + start.plusMonths(1));
        System.out.println("Jan 31 plusMonths(2) = " + start.plusMonths(2));
        System.out.println("plusMonths(1).plusMonths(1) = " + start.plusMonths(1).plusMonths(1));
        System.out.println("2028-02-29 plusYears(1) = " + LocalDate.of(2028, 2, 29).plusYears(1));

        // Comparison
        System.out.println();
        LocalDate deadline = LocalDate.of(2026, 3, 1);
        LocalDate submitted = LocalDate.of(2026, 2, 27);
        System.out.println("submitted.isBefore(deadline) = " + submitted.isBefore(deadline));
        System.out.println("submitted.isAfter(deadline)  = " + submitted.isAfter(deadline));
        System.out.println("deadline.isEqual(2026-03-01) = " + deadline.isEqual(LocalDate.of(2026, 3, 1)));

        // Distance
        System.out.println();
        LocalDate from = LocalDate.of(2026, 1, 15);
        LocalDate to = LocalDate.of(2026, 12, 25);
        System.out.println("DAYS.between   = " + ChronoUnit.DAYS.between(from, to));
        System.out.println("MONTHS.between = " + ChronoUnit.MONTHS.between(from, to));
        System.out.println("Period.between = " + Period.between(from, to));
        System.out.println("backwards      = " + ChronoUnit.DAYS.between(to, from));

        LocalDateTime t1 = LocalDateTime.of(2026, 5, 1, 22, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 5, 2, 21, 59);
        System.out.println("DAYS.between 22:00 and next day 21:59 = " + ChronoUnit.DAYS.between(t1, t2)
                + " (whole days only)");
    }
}
