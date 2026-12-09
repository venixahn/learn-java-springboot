// Exercise 2: the main java.time types, built from fixed values,
// and how they convert into one another.
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

public class Ex2MainTypes {
    public static void main(String[] args) {
        LocalDate date = LocalDate.of(2026, 7, 14);
        LocalTime time = LocalTime.of(9, 30);
        LocalDateTime local = LocalDateTime.of(date, time);
        System.out.println("LocalDate      " + date);
        System.out.println("LocalTime      " + time);
        System.out.println("LocalDateTime  " + local);

        ZoneId paris = ZoneId.of("Europe/Paris");
        ZonedDateTime zoned = local.atZone(paris);
        System.out.println("ZonedDateTime  " + zoned);

        OffsetDateTime offset = zoned.toOffsetDateTime();
        System.out.println("OffsetDateTime " + offset);

        Instant instant = zoned.toInstant();
        System.out.println("Instant        " + instant);
        System.out.println("epoch seconds  " + instant.getEpochSecond());

        // A fixed offset is not a zone: it never changes with the seasons.
        ZoneOffset plusTwo = ZoneOffset.ofHours(2);
        System.out.println("ZoneOffset     " + plusTwo + ", ZoneOffset.UTC = " + ZoneOffset.UTC);

        // Going back: an Instant needs a zone before it has a date or a time.
        System.out.println("instant in Tokyo  " + instant.atZone(ZoneId.of("Asia/Tokyo")));
        System.out.println("its LocalDate     " + instant.atZone(ZoneId.of("Asia/Tokyo")).toLocalDate());
        System.out.println("its LocalTime     " + instant.atZone(ZoneId.of("Asia/Tokyo")).toLocalTime());

        // Getters
        System.out.println(date.getYear() + " " + date.getMonth() + " " + date.getDayOfMonth()
                + " " + date.getDayOfWeek() + ", day " + date.getDayOfYear() + " of the year"
                + ", leap year? " + date.isLeapYear());
    }
}
