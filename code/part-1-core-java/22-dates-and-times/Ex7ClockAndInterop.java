// Exercise 7: inject a Clock so "now" is testable, and convert to and
// from the old java.util.Date at the edges.
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;

public class Ex7ClockAndInterop {
    // Code that needs "today" takes a Clock instead of calling LocalDate.now().
    static class Ex7Coupon {
        private final LocalDate expires;
        private final Clock clock;
        Ex7Coupon(LocalDate expires, Clock clock) {
            this.expires = expires;
            this.clock = clock;
        }
        boolean isValid() {
            return !LocalDate.now(clock).isAfter(expires);
        }
    }

    public static void main(String[] args) {
        ZoneId zone = ZoneId.of("Europe/Berlin");
        Clock fixed = Clock.fixed(Instant.parse("2026-12-31T23:30:00Z"), zone);
        System.out.println("clock            " + fixed);
        System.out.println("Instant.now      " + Instant.now(fixed));
        System.out.println("LocalDate.now    " + LocalDate.now(fixed));
        System.out.println("ZonedDateTime.now " + ZonedDateTime.now(fixed));
        System.out.println("same clock in UTC " + LocalDate.now(fixed.withZone(ZoneId.of("UTC"))));

        LocalDate expires = LocalDate.of(2027, 1, 1);
        System.out.println();
        System.out.println("coupon valid at fixed clock?      " + new Ex7Coupon(expires, fixed).isValid());
        Clock dayLater = Clock.offset(fixed, Duration.ofDays(1));
        System.out.println("coupon valid one day later?       " + new Ex7Coupon(expires, dayLater).isValid());
        System.out.println("offset clock instant              " + dayLater.instant());

        // Interop with java.util.Date: both directions go through Instant.
        System.out.println();
        Instant instant = Instant.parse("2026-03-08T07:00:00Z");
        Date legacy = Date.from(instant);
        System.out.println("Date.from(instant).getTime() = " + legacy.getTime());
        Instant back = legacy.toInstant();
        System.out.println("date.toInstant()             = " + back);
        System.out.println("round trip equal?            " + back.equals(instant));
        System.out.println("as New York time             " + back.atZone(ZoneId.of("America/New_York")));
    }
}
