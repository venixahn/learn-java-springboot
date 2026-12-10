// Exercise 5: Duration vs Period, and what happens around daylight saving
// time changes in a real zone (America/New_York, 2026).
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public class Ex5ZonesAndDst {
    public static void main(String[] args) {
        ZoneId ny = ZoneId.of("America/New_York");

        // 1. Period vs Duration across the spring-forward night (2026-03-08).
        ZonedDateTime saturday = ZonedDateTime.of(2026, 3, 7, 9, 0, 0, 0, ny);
        System.out.println("start                      " + saturday);
        System.out.println("plus(Period.ofDays(1))     " + saturday.plus(Period.ofDays(1)));
        System.out.println("plus(Duration.ofHours(24)) " + saturday.plus(Duration.ofHours(24)));
        System.out.println("real hours from Sat 09:00 to Sun 09:00: "
                + Duration.between(saturday, saturday.plusDays(1)).toHours());

        System.out.println();
        System.out.println("Period.of(1, 2, 3)     = " + Period.of(1, 2, 3));
        System.out.println("Duration.ofMinutes(90) = " + Duration.ofMinutes(90));

        // 2. The same instant in different zones.
        System.out.println();
        Instant launch = Instant.parse("2026-07-01T14:00:00Z");
        for (String id : new String[] {"UTC", "America/New_York", "Europe/London", "Asia/Shanghai", "Asia/Kolkata"}) {
            ZonedDateTime z = launch.atZone(ZoneId.of(id));
            System.out.printf("%-17s %s%n", id, z.toLocalDateTime() + " " + z.getOffset());
        }
        ZonedDateTime nyMeeting = ZonedDateTime.of(2026, 7, 1, 10, 0, 0, 0, ny);
        ZonedDateTime inTokyo = nyMeeting.withZoneSameInstant(ZoneId.of("Asia/Tokyo"));
        ZonedDateTime sameLocal = nyMeeting.withZoneSameLocal(ZoneId.of("Asia/Tokyo"));
        System.out.println("withZoneSameInstant(Tokyo) " + inTokyo);
        System.out.println("withZoneSameLocal(Tokyo)   " + sameLocal);
        System.out.println("same instant? " + nyMeeting.toInstant().equals(inTokyo.toInstant())
                + " / " + nyMeeting.toInstant().equals(sameLocal.toInstant()));

        // 3. The gap: 02:30 on 2026-03-08 never happens in New York.
        System.out.println();
        ZonedDateTime gap = ZonedDateTime.of(LocalDateTime.of(2026, 3, 8, 2, 30), ny);
        System.out.println("gap      02:30 -> " + gap);
        System.out.println("valid offsets: " + ny.getRules().getValidOffsets(LocalDateTime.of(2026, 3, 8, 2, 30)));

        // 4. The overlap: 01:30 on 2026-11-01 happens twice.
        ZonedDateTime overlap = ZonedDateTime.of(LocalDateTime.of(2026, 11, 1, 1, 30), ny);
        System.out.println("overlap  01:30 -> " + overlap);
        System.out.println("later    01:30 -> " + overlap.withLaterOffsetAtOverlap());
        System.out.println("valid offsets: " + ny.getRules().getValidOffsets(LocalDateTime.of(2026, 11, 1, 1, 30)));
        System.out.println("minutes between the two 01:30s: "
                + Duration.between(overlap, overlap.withLaterOffsetAtOverlap()).toMinutes());
    }
}
