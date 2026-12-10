// Full example: a subscription calculator. Everything is computed from
// fixed dates and a fixed Clock, so the output is the same on every run.
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

record Subscription(String customer, LocalDate start, Period trial, ZoneId zone) {

    LocalDate firstBillingDate() {
        return start.plus(trial);
    }

    // Always count from the first billing date, never from the previous one,
    // so a 31st that was clamped to the 28th comes back to the 31st.
    LocalDate billingDate(int n) {
        return firstBillingDate().plusMonths(n);
    }

    List<LocalDate> billingDates(int count) {
        List<LocalDate> dates = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            dates.add(billingDate(i));
        }
        return dates;
    }

    LocalDate nextBillingDate(Clock clock) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        int n = 0;
        while (billingDate(n).isBefore(today)) {
            n++;
        }
        return billingDate(n);
    }

    boolean inTrial(Clock clock) {
        return LocalDate.now(clock.withZone(zone)).isBefore(firstBillingDate());
    }
}

public class SubscriptionDemo {
    static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM uuuu", Locale.US);
    static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("EEE d MMM uuuu, HH:mm (zzz)", Locale.US);

    public static void main(String[] args) {
        ZoneId newYork = ZoneId.of("America/New_York");
        ZoneId shanghai = ZoneId.of("Asia/Shanghai");
        Subscription sub = new Subscription("Ada", LocalDate.of(2026, 1, 17), Period.ofDays(14), newYork);

        System.out.println("Customer " + sub.customer() + ", started " + sub.start().format(DAY)
                + ", trial " + sub.trial());
        System.out.println("First billing date: " + sub.firstBillingDate().format(DAY));
        System.out.println("Billing dates:");
        for (LocalDate d : sub.billingDates(6)) {
            System.out.println("  " + d.format(DAY));
        }

        // "Now" comes from a fixed clock: 2026-03-08 15:00 UTC.
        Clock clock = Clock.fixed(Instant.parse("2026-03-08T15:00:00Z"), newYork);
        LocalDate today = LocalDate.now(clock);
        LocalDate next = sub.nextBillingDate(clock);
        System.out.println();
        System.out.println("Today (fixed clock): " + today.format(DAY) + ", in trial: " + sub.inTrial(clock));
        System.out.println("Next billing date:   " + next.format(DAY) + ", in "
                + ChronoUnit.DAYS.between(today, next) + " days");
        System.out.println("Customer for:        " + Period.between(sub.start(), today));

        // A support call booked in New York time, shown to a colleague in Shanghai.
        ZonedDateTime call = ZonedDateTime.of(LocalDate.of(2026, 3, 9), LocalTime.of(20, 30), newYork);
        Duration length = Duration.ofMinutes(45);
        ZonedDateTime callEnd = call.plus(length);
        System.out.println();
        System.out.println("Support call (" + length + "):");
        System.out.println("  New York " + call.format(DAY_TIME) + " to " + callEnd.toLocalTime());
        ZonedDateTime callShanghai = call.withZoneSameInstant(shanghai);
        System.out.println("  Shanghai " + callShanghai.format(DAY_TIME) + " to "
                + callEnd.withZoneSameInstant(shanghai).toLocalTime());
        System.out.println("  stored as Instant " + call.toInstant());
        Duration untilCall = Duration.between(Instant.now(clock), call.toInstant());
        System.out.println("  starts in " + untilCall.toHours() + " h " + untilCall.toMinutesPart() + " min");

        // A daily reminder at 09:00 local time keeps its wall-clock time across DST.
        System.out.println();
        System.out.println("Daily 09:00 reminder around the DST change:");
        ZonedDateTime reminder = ZonedDateTime.of(LocalDateTime.of(2026, 3, 7, 9, 0), newYork);
        for (int i = 0; i < 3; i++) {
            ZonedDateTime r = reminder.plusDays(i);
            System.out.println("  " + r.format(DAY_TIME) + "  = " + r.toInstant());
        }
    }
}
