// Exercise 1: why java.time replaced java.util.Date and Calendar.
// Months in Calendar are 0-based, and a Date can be changed by anyone
// who holds a reference to it. LocalDate has neither problem.
import java.time.LocalDate;
import java.time.Month;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.TimeZone;

public class Ex1OldApiProblems {
    // A class that "protects" its start date, but only stores the reference.
    static class Ex1Event {
        private final Date start;
        Ex1Event(Date start) { this.start = start; }
        Date start() { return start; }
    }

    public static void main(String[] args) {
        // 1. Calendar months are 0-based: 3 means APRIL, not March.
        Calendar cal = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        cal.clear();
        cal.set(2026, 3, 15);
        System.out.println("Calendar set(2026, 3, 15): MONTH field = " + cal.get(Calendar.MONTH)
                + ", as an Instant = " + cal.toInstant());
        cal.set(2026, Calendar.MARCH, 15);
        System.out.println("Calendar.MARCH constant = " + Calendar.MARCH
                + ", as an Instant = " + cal.toInstant());

        // 2. Date is mutable: a "final" field does not make the object constant.
        Date d = Date.from(cal.toInstant());
        Ex1Event event = new Ex1Event(d);
        System.out.println("event starts " + event.start().toInstant());
        d.setTime(0);                              // the caller still holds d
        System.out.println("after d.setTime(0): " + event.start().toInstant());

        // 3. The java.time way: months are 1-based, and the object can't change.
        LocalDate march15 = LocalDate.of(2026, 3, 15);
        System.out.println("LocalDate.of(2026, 3, 15) = " + march15
                + ", month = " + march15.getMonth() + " (" + march15.getMonthValue() + ")");
        System.out.println("LocalDate.of(2026, Month.MARCH, 15) = " + LocalDate.of(2026, Month.MARCH, 15));
        System.out.println("plusDays(1) = " + march15.plusDays(1) + ", original still " + march15);
    }
}
