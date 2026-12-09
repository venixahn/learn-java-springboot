// Exercise 6: ISO toString/parse, patterns with an explicit Locale,
// DateTimeParseException, and the yyyy / uuuu / YYYY pitfall.
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.time.format.ResolverStyle;
import java.util.Locale;

public class Ex6ParseFormat {
    public static void main(String[] args) {
        // 1. ISO-8601 round trip
        LocalDate d = LocalDate.parse("2026-03-08");
        LocalDateTime dt = LocalDateTime.parse("2026-03-08T14:05:30");
        ZonedDateTime z = ZonedDateTime.parse("2026-03-08T14:05:30-04:00[America/New_York]");
        System.out.println("parsed " + d + " | " + dt + " | " + z);
        System.out.println("ISO_WEEK_DATE " + d.format(DateTimeFormatter.ISO_WEEK_DATE)
                + ", BASIC_ISO_DATE " + d.format(DateTimeFormatter.BASIC_ISO_DATE));

        // 2. Patterns with an explicit Locale
        DateTimeFormatter us = DateTimeFormatter.ofPattern("EEEE, MMMM d, uuuu 'at' h:mm a", Locale.US);
        DateTimeFormatter fr = DateTimeFormatter.ofPattern("EEEE d MMMM uuuu 'à' HH:mm", Locale.FRANCE);
        DateTimeFormatter cn = DateTimeFormatter.ofPattern("uuuu年M月d日 EEEE HH:mm", Locale.CHINA);
        System.out.println();
        System.out.println("US    " + dt.format(us));
        System.out.println("FR    " + dt.format(fr));
        System.out.println("CHINA " + dt.format(cn));
        System.out.println("dd/MM/uuuu " + dt.format(DateTimeFormatter.ofPattern("dd/MM/uuuu")));
        System.out.println("MEDIUM US    " + d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.US)));
        System.out.println("MEDIUM CHINA " + d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.CHINA)));

        // 3. Parsing with a pattern, and bad input
        DateTimeFormatter dmy = DateTimeFormatter.ofPattern("dd/MM/uuuu");
        System.out.println();
        System.out.println("parse 08/03/2026 with dd/MM/uuuu = " + LocalDate.parse("08/03/2026", dmy));
        for (String bad : new String[] {"2026-3-8", "2026-02-30", "2026-13-01"}) {
            try {
                LocalDate.parse(bad);
            } catch (DateTimeParseException e) {
                System.out.println(bad + " -> " + e.getMessage());
            }
        }
        try {
            LocalDate.parse("8/3/2026", dmy);
        } catch (DateTimeParseException e) {
            System.out.println("8/3/2026 -> " + e.getMessage() + " (error index " + e.getErrorIndex() + ")");
        }

        // 4. yyyy vs YYYY: YYYY is the week-based year, and the week rules depend on the Locale
        System.out.println();
        DateTimeFormatter lower = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US);
        DateTimeFormatter upperUs = DateTimeFormatter.ofPattern("YYYY-MM-dd", Locale.US);
        DateTimeFormatter upperUk = DateTimeFormatter.ofPattern("YYYY-MM-dd", Locale.UK);
        System.out.println("date        day        yyyy        YYYY (US)   YYYY (UK)");
        for (LocalDate day : new LocalDate[] {LocalDate.of(2026, 12, 26), LocalDate.of(2026, 12, 27),
                                              LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 2),
                                              LocalDate.of(2027, 1, 4)}) {
            System.out.printf("%s  %-9s  %s  %s  %s%n", day, day.getDayOfWeek(),
                    day.format(lower), day.format(upperUs), day.format(upperUk));
        }

        // yyyy vs uuuu: they differ only with STRICT resolving (and for years before 1)
        System.out.println();
        DateTimeFormatter strictY = DateTimeFormatter.ofPattern("yyyy-MM-dd").withResolverStyle(ResolverStyle.STRICT);
        DateTimeFormatter strictU = DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
        try {
            LocalDate.parse("2026-03-08", strictY);
        } catch (DateTimeParseException e) {
            System.out.println("STRICT yyyy -> " + e.getMessage());
        }
        System.out.println("STRICT uuuu -> " + LocalDate.parse("2026-03-08", strictU));
        try {
            LocalDate.parse("2026-02-29", strictU);
        } catch (DateTimeParseException e) {
            System.out.println("STRICT uuuu, 2026-02-29 -> " + e.getMessage());
        }
        System.out.println("SMART (default), 2026-02-29 -> " + LocalDate.parse("2026-02-29", DateTimeFormatter.ofPattern("uuuu-MM-dd")));
    }
}
