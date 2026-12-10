# 22 — Dates & times (`java.time`)

<!-- nav -->
[← 21 — Nested, inner & anonymous classes](21-nested-inner-and-anonymous-classes.md) · [📋 Roadmap](../ROADMAP.md) · [23 — File I/O (`java.nio.file`) & console input →](23-file-io-and-console-input.md)
<!-- /nav -->

> **Goal:** Pick the right `java.time` type for a date, a time, a moment or a length of time, do date arithmetic without the classic bugs, convert between time zones correctly across daylight saving changes, and parse and format text with an explicit `Locale`.

## Why `java.time`?

Java has had three date APIs. The first two, `java.util.Date` (Java 1.0) and `java.util.Calendar` (Java 1.1), are famous for being hard to use correctly. Java 8 added the `java.time` package, designed (as JSR-310) by the author of the popular Joda-Time library, and it is the one to use in new code ([Exercise 1](../../code/part-1-core-java/22-dates-and-times/Ex1OldApiProblems.java)).

What went wrong with the old classes:

- **0-based months.** In `Calendar`, January is `0`, so `set(2026, 3, 15)` means **April** 15. Days of the month still start at 1.
- **Mutable.** A `Date` has `setTime(...)`. A class that stores a `Date` in a `final` field can still see it change if the caller keeps a reference; this is why lesson 08's defensive copies matter.
- **Confusing names.** A `java.util.Date` is not a date: it is a moment in time, counted in milliseconds since 1970. Its `toString()` prints that moment in the JVM's default time zone, which makes it look like it has one.
- **One class for everything.** There was no type for "a birthday" (a date with no time and no zone) or "opening time" (a time with no date).

Exercise 1 shows both: the `Calendar` set to `(2026, 3, 15)` is the instant `2026-04-15T00:00:00Z`, and an `Ex1Event` holding a `Date` in a `final` field reports `1970-01-01T00:00:00Z` after the caller runs `d.setTime(0)`.

In `java.time` months run from 1 to 12 (or use the `Month` enum: `Month.MARCH`), and every object is **immutable**. You should still recognise `Date` and `Calendar`: older libraries, JDBC code and many tutorials use them. The last section shows how to convert at the edges.

---

## The main types

Each type answers a different question. The first three have **no time zone** at all; they are "what is written on a calendar or a clock on the wall" ([Exercise 2](../../code/part-1-core-java/22-dates-and-times/Ex2MainTypes.java)):

| Type | Holds | Example `toString()` | Typical use |
|---|---|---|---|
| `LocalDate` | year, month, day | `2026-07-14` | birthday, due date, holiday |
| `LocalTime` | hour, minute, second, nanos | `09:30` | opening time, alarm |
| `LocalDateTime` | date + time | `2026-07-14T09:30` | "the meeting is at 9:30 on the 14th", zone understood |
| `ZonedDateTime` | date + time + zone rules | `2026-07-14T09:30+02:00[Europe/Paris]` | showing a moment to a person in a place |
| `OffsetDateTime` | date + time + fixed offset | `2026-07-14T09:30+02:00` | timestamps in APIs and databases |
| `Instant` | a point on the UTC time line | `2026-07-14T07:30:00Z` | log entries, "created at", stored timestamps |
| `ZoneId` | a region's rules | `Europe/Paris` | input to the zoned types |
| `ZoneOffset` | a fixed distance from UTC | `+02:00`, `Z` | one offset, no daylight saving rules |

A `ZoneId` like `Europe/Paris` is a set of **rules**: Paris is `+01:00` in winter and `+02:00` in summer. A `ZoneOffset` is just one number. The rules come from the IANA time zone database, which ships inside the JDK and is updated with JDK releases.

```mermaid
flowchart LR
    LD["LocalDate<br/>2026-07-14"] -- "atTime(time)" --> LDT["LocalDateTime<br/>2026-07-14T09:30"]
    LT["LocalTime<br/>09:30"] -- "atDate(date)" --> LDT
    LDT -- "atZone(ZoneId)" --> ZDT["ZonedDateTime<br/>...+02:00[Europe/Paris]"]
    ZDT -- "toOffsetDateTime()" --> ODT["OffsetDateTime<br/>...+02:00"]
    ZDT -- "toInstant()" --> INS["Instant<br/>2026-07-14T07:30:00Z"]
    INS -- "atZone(ZoneId)" --> ZDT
    ZDT -- "toLocalDate(), toLocalTime()" --> LD
```

Going right adds information (a time, then a zone) and pins down an exact moment. Going from an `Instant` back to a calendar date always needs a zone: the same instant is July 14 in Paris and could be July 15 in Tokyo.

```java
LocalDateTime local = LocalDateTime.of(2026, 7, 14, 9, 30);
ZonedDateTime zoned = local.atZone(ZoneId.of("Europe/Paris"));  // 2026-07-14T09:30+02:00[Europe/Paris]
Instant instant = zoned.toInstant();                            // 2026-07-14T07:30:00Z
instant.atZone(ZoneId.of("Asia/Tokyo"))                          // 2026-07-14T16:30+09:00[Asia/Tokyo]
instant.getEpochSecond()                                         // 1784014200
```

The getters read like English: `getYear()`, `getMonth()` (`JULY`, a `Month` enum), `getMonthValue()` (`7`), `getDayOfMonth()`, `getDayOfWeek()` (`TUESDAY`), `getDayOfYear()` (`195`), `isLeapYear()`.

### Which type to use

```mermaid
flowchart TB
    Q1{"Is it an exact moment<br/>that happened or will happen<br/>everywhere at once?"} -- "yes" --> Q2{"Storing or showing it?"}
    Q2 -- "storing, logging,<br/>comparing" --> I["Instant<br/>(or OffsetDateTime in a database)"]
    Q2 -- "showing to a person" --> Z["ZonedDateTime<br/>in that person's ZoneId"]
    Q1 -- "no, it is a calendar<br/>or wall-clock value" --> Q3{"Date, time or both?"}
    Q3 -- "date" --> D["LocalDate"]
    Q3 -- "time" --> T["LocalTime"]
    Q3 -- "both" --> DT["LocalDateTime"]
```

The common rule is **store an `Instant`, display a `ZonedDateTime`**. A server records "order placed at `2026-07-14T07:30:00Z`" and each customer sees it converted to their own zone. A birthday, by contrast, is a `LocalDate`: it is July 14 wherever you are, and turning it into an instant would make it a different day in some zones.

### What about "now"?

Every date and time type has a `now()` method: `LocalDate.now()`, `Instant.now()`, `ZonedDateTime.now()`. They read the system clock and use the JVM's **default time zone**, so their result differs every run and from machine to machine. This lesson never prints them; it uses fixed values and, later, a fixed `Clock`.

---

## Immutable: always use the return value

Every "change" method in `java.time` (`plusDays`, `withYear`, `atZone`, ...) returns a **new** object and leaves the original alone, exactly like `String` methods (lesson 03). That makes these objects safe to share, but it creates one classic bug ([Exercise 3](../../code/part-1-core-java/22-dates-and-times/Ex3ImmutableBug.java)):

```java
static LocalDate dueDateBuggy(LocalDate borrowed) {
    LocalDate due = borrowed;
    due.plusDays(14);                  // result thrown away
    return due;
}

static LocalDate dueDateFixed(LocalDate borrowed) {
    return borrowed.plusDays(14);      // use the returned object
}
```

For a book borrowed on `2026-12-08`, the buggy version returns `2026-12-08` and the fixed one `2026-12-22`. The bug compiles without a warning. To "update" a variable, reassign it: `d = d.plusDays(1);`. Because each call returns a new object, calls chain: `borrowed.plusMonths(1).withDayOfMonth(1).minusDays(1)` is `2026-12-31`, the last day of the month.

Compare values with `equals`, never `==`: two `LocalDate`s for the same day are equal but are usually different objects.

---

## Arithmetic and comparison

[Exercise 4](../../code/part-1-core-java/22-dates-and-times/Ex4Arithmetic.java) starts from `2026-01-31`:

```java
start.plusDays(1)                                        // 2026-02-01
start.minusYears(1)                                      // 2025-01-31
start.plus(3, ChronoUnit.DAYS)                           // 2026-02-03
start.withDayOfMonth(1)                                  // 2026-01-01
start.with(TemporalAdjusters.next(DayOfWeek.MONDAY))     // 2026-02-02
```

`plusX`/`minusX` move by an amount; `withX` sets one field. `TemporalAdjusters` (in `java.time.temporal`) has ready-made rules like "first day of next month" and "next Monday".

### Month-end clamping

There is no February 31, so adding a month to January 31 **clamps** to the last valid day:

```java
start.plusMonths(1)                    // 2026-02-28
start.plusMonths(2)                    // 2026-03-31
start.plusMonths(1).plusMonths(1)      // 2026-03-28
LocalDate.of(2028, 2, 29).plusYears(1) // 2029-02-28
```

No exception, no rollover into March. The third line is the trap: once clamped to the 28th, the date stays on the 28th. For a monthly schedule, always compute "start plus *n* months" from the original date instead of adding one month to the previous result; the full example does this.

### Comparing

`isBefore` and `isAfter` read naturally (most types also have `isEqual`): `submitted.isBefore(deadline)` is `true` for `2026-02-27` and `2026-03-01`. All the date and time types (`LocalDate` through `Instant`) also implement `Comparable` (lesson 13), so they sort and work with `compareTo`.

### The distance between two dates

```java
LocalDate from = LocalDate.of(2026, 1, 15);
LocalDate to = LocalDate.of(2026, 12, 25);
ChronoUnit.DAYS.between(from, to)     // 344
ChronoUnit.MONTHS.between(from, to)   // 11
Period.between(from, to)              // P11M10D
ChronoUnit.DAYS.between(to, from)     // -344
```

`ChronoUnit.X.between` counts **whole** units and drops the remainder: from `2026-05-01T22:00` to `2026-05-02T21:59` is `0` days. It is negative when the second argument comes first. `from.until(to, ChronoUnit.DAYS)` is the same calculation written from the other side.

---

## `Duration` vs `Period`

Two types describe an amount of time, and they measure differently ([Exercise 5](../../code/part-1-core-java/22-dates-and-times/Ex5ZonesAndDst.java)):

| | `Duration` | `Period` |
|---|---|---|
| Measures | exact seconds and nanoseconds | years, months, days |
| Thinks like | a stopwatch | a calendar |
| `toString()` | `Duration.ofMinutes(90)` is `PT1H30M` | `Period.of(1, 2, 3)` is `P1Y2M3D` |
| One day is | `Duration.ofDays(1)` = `PT24H`, always 24 hours | `Period.ofDays(1)`, "same time tomorrow" |
| Works with | `Instant`, `LocalTime`, `LocalDateTime`, `ZonedDateTime` | `LocalDate`, `LocalDateTime`, `ZonedDateTime` |

The strings are ISO-8601 durations: `P` starts it, `T` separates the date part from the time part. `Duration.between(a, b)` and `Period.between(a, b)` compute them from two values.

They only disagree when a day is not 24 hours long, which happens at a **daylight saving time** (DST) change. In New York, clocks jump from 02:00 to 03:00 on Sunday 2026-03-08, so that day has 23 hours:

```java
ZoneId ny = ZoneId.of("America/New_York");
ZonedDateTime saturday = ZonedDateTime.of(2026, 3, 7, 9, 0, 0, 0, ny);
saturday.plus(Period.ofDays(1))       // 2026-03-08T09:00-04:00[America/New_York]
saturday.plus(Duration.ofHours(24))   // 2026-03-08T10:00-04:00[America/New_York]
```

```mermaid
flowchart LR
    S["Sat 2026-03-07<br/>09:00 at -05:00"] -- "plus Period.ofDays(1):<br/>same wall-clock time" --> P["Sun 2026-03-08<br/>09:00 at -04:00<br/>(23 real hours later)"]
    S -- "plus Duration.ofHours(24):<br/>exactly 24 hours" --> D["Sun 2026-03-08<br/>10:00 at -04:00"]
```

Use a `Period` (or `plusDays`) for "the same time next day", such as a daily alarm. Use a `Duration` (or `plusHours`) for "exactly this long", such as a 24-hour token expiry. `Duration.between(saturday, saturday.plusDays(1)).toHours()` is `23`.

---

## Time zones

### The same instant, many zones

One `Instant` is one moment for the whole world; each zone just shows it differently. `Instant.parse("2026-07-01T14:00:00Z")` is 10:00 (`-04:00`) in `America/New_York`, 15:00 (`+01:00`) in `Europe/London`, 22:00 (`+08:00`) in `Asia/Shanghai` and 19:30 (`+05:30`) in `Asia/Kolkata`; Exercise 5 prints the list.

Offsets are not always whole hours (India is `+05:30`), and they change with the season (London is `+01:00` in July, `Z` in January). Always use a region ID like `Europe/London`, not a fixed offset or a three-letter abbreviation: `CST` means China Standard Time and also US Central Standard Time.

A `ZonedDateTime` has two ways to "move" to another zone:

```java
ZonedDateTime nyMeeting = ZonedDateTime.of(2026, 7, 1, 10, 0, 0, 0, ny);
nyMeeting.withZoneSameInstant(ZoneId.of("Asia/Tokyo"))   // 2026-07-01T23:00+09:00[Asia/Tokyo]
nyMeeting.withZoneSameLocal(ZoneId.of("Asia/Tokyo"))     // 2026-07-01T10:00+09:00[Asia/Tokyo]
```

`withZoneSameInstant` is the conversion you almost always want: the same moment, shown on a Tokyo clock. `withZoneSameLocal` keeps the wall-clock time `10:00` and so describes a **different** moment, 13 hours earlier.

### Gaps and overlaps

A DST change makes some local times special. In New York on 2026-03-08, the local time 02:30 **never happens** (a gap). On 2026-11-01, clocks go back from 02:00 to 01:00, so 01:30 **happens twice** (an overlap). `ZonedDateTime.of` doesn't throw for either; it resolves them by fixed rules:

```java
ZonedDateTime.of(LocalDateTime.of(2026, 3, 8, 2, 30), ny)    // 2026-03-08T03:30-04:00[America/New_York]
ZonedDateTime overlap = ZonedDateTime.of(LocalDateTime.of(2026, 11, 1, 1, 30), ny);
overlap                                                      // 2026-11-01T01:30-04:00[America/New_York]
overlap.withLaterOffsetAtOverlap()                           // 2026-11-01T01:30-05:00[America/New_York]
```

```mermaid
flowchart TB
    L["a LocalDateTime<br/>plus a ZoneId"] --> Q{"How many valid<br/>offsets at that<br/>local time?"}
    Q -- "one (normal)" --> N["use it"]
    Q -- "zero (gap)" --> G["move the time forward<br/>by the gap length:<br/>02:30 becomes 03:30"]
    Q -- "two (overlap)" --> O["use the earlier offset,<br/>the first 01:30 (-04:00)"]
    O -- "withLaterOffsetAtOverlap()" --> O2["the second 01:30 (-05:00)"]
```

In a **gap**, the local time is shifted later by the length of the gap (one hour here), using the offset after the change. In an **overlap**, the earlier offset is used, which is the first occurrence; `withLaterOffsetAtOverlap()` picks the second, and `withEarlierOffsetAtOverlap()` goes back. `zone.getRules().getValidOffsets(localDateTime)` shows how many offsets exist: an empty list for a gap, two for an overlap. Code that schedules jobs at local times between 01:00 and 03:00 needs to think about both cases.

---

## Parsing and formatting

### ISO by default

Every type's `toString()` prints ISO-8601, and its `parse` method reads the same format back. No formatter, no locale ([Exercise 6](../../code/part-1-core-java/22-dates-and-times/Ex6ParseFormat.java)):

```java
LocalDate.parse("2026-03-08")                                          // 2026-03-08
LocalDateTime.parse("2026-03-08T14:05:30")                             // 2026-03-08T14:05:30
ZonedDateTime.parse("2026-03-08T14:05:30-04:00[America/New_York]")     // same text back
Instant.parse("2026-07-01T14:00:00Z")
```

`DateTimeFormatter` also has ISO constants: `ISO_WEEK_DATE` gives `2026-W10-7`, `BASIC_ISO_DATE` gives `20260308`. ISO is the right choice for files, JSON and logs (Spring Boot sends dates as ISO strings by default).

### Patterns with a `Locale`

For people, `DateTimeFormatter.ofPattern` takes a pattern and, ideally, a `Locale`. Without one, month and day **names** come from the JVM's default locale, so the same program prints different text on different machines. With `LocalDateTime dt = 2026-03-08T14:05:30`:

```java
DateTimeFormatter.ofPattern("EEEE, MMMM d, uuuu 'at' h:mm a", Locale.US)   // Sunday, March 8, 2026 at 2:05 PM
DateTimeFormatter.ofPattern("EEEE d MMMM uuuu 'à' HH:mm", Locale.FRANCE)   // dimanche 8 mars 2026 à 14:05
DateTimeFormatter.ofPattern("uuuu年M月d日 EEEE HH:mm", Locale.CHINA)        // 2026年3月8日 星期日 14:05
```

| Letter | Meaning | Examples |
|---|---|---|
| `uuuu` / `yyyy` | year / year of era | `2026` |
| `M`, `MM`, `MMM`, `MMMM` | month | `3`, `03`, `Mar`, `March` |
| `d`, `dd` | day of month | `8`, `08` |
| `E`, `EEEE` | day of week | `Sun`, `Sunday` |
| `H`, `HH` / `h` | hour 0-23 / hour 1-12 | `14` / `2` |
| `mm`, `ss` | minute, second | `05`, `30` |
| `a` | AM/PM | `PM` |
| `'text'` | literal text | `'at'` |

Letter case matters: `MM` is month and `mm` is minute. `DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(...)` uses each locale's own style instead of your pattern: `Mar 8, 2026` for `Locale.US`, `2026年3月8日` for `Locale.CHINA`. Formatters are immutable and thread-safe, so keep them in `static final` fields (the old `SimpleDateFormat` was neither).

### Bad input: `DateTimeParseException`

Parsing text that doesn't match throws `java.time.format.DateTimeParseException`, an unchecked exception (lesson 12). Its message gives either the position or the reason:

- `LocalDate.parse("2026-3-8")` throws `DateTimeParseException: Text '2026-3-8' could not be parsed at index 5`, because ISO needs two-digit months and days. `getErrorIndex()` returns that `5`.
- `LocalDate.parse("2026-02-30")` throws `DateTimeParseException: Text '2026-02-30' could not be parsed: Invalid date 'FEBRUARY 30'`. The ISO formatters check that the date really exists.

With a `dd/MM/uuuu` pattern, `"08/03/2026"` parses to `2026-03-08`.

### The `YYYY` trap

`YYYY` looks like "year" but is the **week-based year**: the year that the date's *week* belongs to. Weeks near New Year can belong to the neighbouring year, and the week rules come from the `Locale` (US weeks start on Sunday; UK weeks follow ISO-8601 and start on Monday):

```text
date        day        yyyy        YYYY (US)   YYYY (UK)
2026-12-26  SATURDAY   2026-12-26  2026-12-26  2026-12-26
2026-12-27  SUNDAY     2026-12-27  2027-12-27  2026-12-27
2026-12-31  THURSDAY   2026-12-31  2027-12-31  2026-12-31
2027-01-02  SATURDAY   2027-01-02  2027-01-02  2026-01-02
2027-01-04  MONDAY     2027-01-04  2027-01-04  2027-01-04
```

`2027-12-27` for a date in December 2026 is a whole year off, and the bug only shows up in the last or first days of a year. Use `uuuu` or `yyyy`, never `YYYY`, unless you really mean week numbering.

`yyyy` and `uuuu` print the same for modern dates. The difference is that `yyyy` is the *year of era*, which needs an era to be a full date. With the default `SMART` resolver nobody notices, but with `ResolverStyle.STRICT` the pattern `yyyy-MM-dd` can't parse at all.

`"2026-03-08"` with `yyyy-MM-dd` and `STRICT` throws `DateTimeParseException: ... Unable to obtain LocalDate from TemporalAccessor: {DayOfMonth=8, MonthOfYear=3, YearOfEra=2026},ISO ...` (full text in Exercise 6), while `uuuu-MM-dd` and `STRICT` parses it. `STRICT` is worth knowing: the default `SMART` style quietly turns `2026-02-29` into `2026-02-28` (it still rejects day 32 or month 13), and `uuuu` plus `STRICT` rejects it with `Invalid date 'February 29' as '2026' is not a leap year`.

---

## `Clock`: making "now" testable

A method that calls `LocalDate.now()` gives a different answer every day, so you can't test "is this coupon still valid on New Year's Eve?". The fix is to pass in a `java.time.Clock` and call `now(clock)` ([Exercise 7](../../code/part-1-core-java/22-dates-and-times/Ex7ClockAndInterop.java)):

```java
static class Ex7Coupon {
    private final LocalDate expires;
    private final Clock clock;
    // constructor takes both
    boolean isValid() {
        return !LocalDate.now(clock).isAfter(expires);
    }
}
```

| Clock | Behaviour |
|---|---|
| `Clock.systemDefaultZone()` | the real time, default zone; what plain `now()` uses |
| `Clock.systemUTC()` | the real time in UTC |
| `Clock.fixed(instant, zone)` | always the same instant; for tests and examples |
| `Clock.offset(clock, duration)` | another clock, shifted |

With `Clock.fixed(Instant.parse("2026-12-31T23:30:00Z"), ZoneId.of("Europe/Berlin"))`, `LocalDate.now(clock)` is `2027-01-01`, but the same clock in UTC gives `2026-12-31`. A coupon expiring `2027-01-01` is valid at that clock and invalid on `Clock.offset(fixed, Duration.ofDays(1))`.

The clock's zone decides what "today" is: the same instant is already 2027 in Berlin but still 2026 in UTC. Production code passes `Clock.systemDefaultZone()` (or a configured zone); tests pass a fixed clock. Lesson 29 writes such tests with JUnit, and a Spring app can provide the `Clock` as a bean (lesson 33).

```mermaid
flowchart LR
    P["production:<br/>Clock.systemDefaultZone()"] --> C["Ex7Coupon<br/>LocalDate.now(clock)"]
    T["test:<br/>Clock.fixed(...)"] --> C
    T2["test:<br/>Clock.offset(fixed, 1 day)"] --> C
    C --> R["isValid()<br/>same code, predictable answer"]
```

---

## Interop with `java.util.Date`

Old and new APIs meet through `Instant`, because both represent a moment:

```java
Instant instant = Instant.parse("2026-03-08T07:00:00Z");
Date legacy = Date.from(instant);     // new -> old; getTime() is 1772953200000
Instant back = legacy.toInstant();    // old -> new; 2026-03-08T07:00:00Z, equals(instant) is true
```

`Calendar` has `toInstant()` too, and `GregorianCalendar.from(zonedDateTime)` goes the other way. Convert at the boundary with the old library and use `java.time` everywhere else. (`java.sql.Date` and `java.sql.Timestamp` have similar bridges; JDBC 4.2 maps `LocalDate`, `LocalDateTime` and `OffsetDateTime` directly, and JPA, lesson 37, also handles `Instant`.)

---

## Full example

### [`SubscriptionDemo.java`](../../code/part-1-core-java/22-dates-and-times/SubscriptionDemo.java)

A `Subscription` record holds a customer, a start date, a trial `Period` and the customer's `ZoneId`. The program:

- computes the billing dates as `firstBillingDate().plusMonths(n)`, always counting from the first date so that month-end clamping doesn't stick;
- finds today's date and the next billing date from a **fixed clock** (2026-03-08 15:00 UTC), so the output never changes;
- books a 45-minute support call in New York time, converts it for a colleague in Shanghai, and keeps it as an `Instant`;
- shows a daily 09:00 reminder made with `plusDays`, which keeps its local time across the DST change while its instant moves by 23 hours.

```java
LocalDate billingDate(int n) {
    return firstBillingDate().plusMonths(n);
}
```

```text
Customer Ada, started Sat 17 Jan 2026, trial P14D
First billing date: Sat 31 Jan 2026
Billing dates:
  Sat 31 Jan 2026
  Sat 28 Feb 2026
  Tue 31 Mar 2026
  Thu 30 Apr 2026
  Sun 31 May 2026
  Tue 30 Jun 2026

Today (fixed clock): Sun 8 Mar 2026, in trial: false
Next billing date:   Tue 31 Mar 2026, in 23 days
Customer for:        P1M19D

Support call (PT45M):
  New York Mon 9 Mar 2026, 20:30 (EDT) to 21:15
  Shanghai Tue 10 Mar 2026, 08:30 (CST) to 09:15
  stored as Instant 2026-03-10T00:30:00Z
  starts in 33 h 30 min

Daily 09:00 reminder around the DST change:
  Sat 7 Mar 2026, 09:00 (EST)  = 2026-03-07T14:00:00Z
  Sun 8 Mar 2026, 09:00 (EDT)  = 2026-03-08T13:00:00Z
  Mon 9 Mar 2026, 09:00 (EDT)  = 2026-03-09T13:00:00Z
```

February's bill falls on the 28th, and March's is back on the 31st because each date starts from January 31. The call is on Monday evening in New York but Tuesday morning in Shanghai; it is the same instant. The day and month names and the zone abbreviations (`EDT`, `CST`) come from the formatters' `Locale.US`, and `CST` here is China Standard Time, which shows again why abbreviations are only for display. The reminders' instants are 23 hours apart and then 24.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/22-dates-and-times/`](../../code/part-1-core-java/22-dates-and-times/). Compile and run it from there:

```bash
cd code/part-1-core-java/22-dates-and-times
javac -d out *.java
java -cp out SubscriptionDemo
java -cp out Ex1OldApiProblems      # ...and so on for each class
```

Every exercise uses fixed dates, explicit `ZoneId`s and explicit `Locale`s, so the outputs below are the same on any machine.

### 1. The old API's problems: [`Ex1OldApiProblems.java`](../../code/part-1-core-java/22-dates-and-times/Ex1OldApiProblems.java)

```text
Calendar set(2026, 3, 15): MONTH field = 3, as an Instant = 2026-04-15T00:00:00Z
Calendar.MARCH constant = 2, as an Instant = 2026-03-15T00:00:00Z
event starts 2026-03-15T00:00:00Z
after d.setTime(0): 1970-01-01T00:00:00Z
LocalDate.of(2026, 3, 15) = 2026-03-15, month = MARCH (3)
LocalDate.of(2026, Month.MARCH, 15) = 2026-03-15
plusDays(1) = 2026-03-16, original still 2026-03-15
```

`Calendar`'s month `3` is April, and a `Date` held in a `final` field still changes when the caller mutates it. `LocalDate` uses 1-based months and returns new objects instead of changing.

### 2. The main types: [`Ex2MainTypes.java`](../../code/part-1-core-java/22-dates-and-times/Ex2MainTypes.java)

```text
LocalDate      2026-07-14
LocalTime      09:30
LocalDateTime  2026-07-14T09:30
ZonedDateTime  2026-07-14T09:30+02:00[Europe/Paris]
OffsetDateTime 2026-07-14T09:30+02:00
Instant        2026-07-14T07:30:00Z
epoch seconds  1784014200
ZoneOffset     +02:00, ZoneOffset.UTC = Z
instant in Tokyo  2026-07-14T16:30+09:00[Asia/Tokyo]
its LocalDate     2026-07-14
its LocalTime     16:30
2026 JULY 14 TUESDAY, day 195 of the year, leap year? false
```

One local value gains a zone, then becomes an offset date-time and an `Instant`. The `Instant` only gets a date and a time again once it is placed in a zone. `toString` omits zero seconds for the local and zoned types but always prints them for `Instant`.

### 3. The ignored return value: [`Ex3ImmutableBug.java`](../../code/part-1-core-java/22-dates-and-times/Ex3ImmutableBug.java)

```text
borrowed       2026-12-08
buggy due date 2026-12-08
fixed due date 2026-12-22
d after d = d.plusDays(1): 2026-12-09, borrowed still 2026-12-08
last day of borrowed's month: 2026-12-31
a.equals(b) = true, a == b: false
```

Calling `plusDays` without using the result changes nothing. Reassigning the variable or chaining calls is the right pattern, and `equals` (not `==`) compares values.

### 4. Arithmetic, comparison and distance: [`Ex4Arithmetic.java`](../../code/part-1-core-java/22-dates-and-times/Ex4Arithmetic.java)

```text
start               2026-01-31
plusDays(1)         2026-02-01
minusYears(1)       2025-01-31
plus(3, DAYS)       2026-02-03
withDayOfMonth(1)   2026-01-01
with(next MONDAY)   2026-02-02

Jan 31 plusMonths(1) = 2026-02-28
Jan 31 plusMonths(2) = 2026-03-31
plusMonths(1).plusMonths(1) = 2026-03-28
2028-02-29 plusYears(1) = 2029-02-28

submitted.isBefore(deadline) = true
submitted.isAfter(deadline)  = false
deadline.isEqual(2026-03-01) = true

DAYS.between   = 344
MONTHS.between = 11
Period.between = P11M10D
backwards      = -344
DAYS.between 22:00 and next day 21:59 = 0 (whole days only)
```

Month and year arithmetic clamps to the last valid day instead of failing, and a clamped date stays clamped. `between` counts whole units only and is negative when the dates are reversed.

### 5. Duration, Period, zones and DST: [`Ex5ZonesAndDst.java`](../../code/part-1-core-java/22-dates-and-times/Ex5ZonesAndDst.java)

```text
start                      2026-03-07T09:00-05:00[America/New_York]
plus(Period.ofDays(1))     2026-03-08T09:00-04:00[America/New_York]
plus(Duration.ofHours(24)) 2026-03-08T10:00-04:00[America/New_York]
real hours from Sat 09:00 to Sun 09:00: 23

Period.of(1, 2, 3)     = P1Y2M3D
Duration.ofMinutes(90) = PT1H30M

UTC               2026-07-01T14:00 Z
America/New_York  2026-07-01T10:00 -04:00
Europe/London     2026-07-01T15:00 +01:00
Asia/Shanghai     2026-07-01T22:00 +08:00
Asia/Kolkata      2026-07-01T19:30 +05:30
withZoneSameInstant(Tokyo) 2026-07-01T23:00+09:00[Asia/Tokyo]
withZoneSameLocal(Tokyo)   2026-07-01T10:00+09:00[Asia/Tokyo]
same instant? true / false

gap      02:30 -> 2026-03-08T03:30-04:00[America/New_York]
valid offsets: []
overlap  01:30 -> 2026-11-01T01:30-04:00[America/New_York]
later    01:30 -> 2026-11-01T01:30-05:00[America/New_York]
valid offsets: [-04:00, -05:00]
minutes between the two 01:30s: 60
```

Across the spring-forward night a calendar day is 23 hours, so `Period` and `Duration` land an hour apart. A missing local time moves forward by the gap; a doubled one takes the earlier offset unless asked for the later.

### 6. Parsing and formatting: [`Ex6ParseFormat.java`](../../code/part-1-core-java/22-dates-and-times/Ex6ParseFormat.java)

```text
parsed 2026-03-08 | 2026-03-08T14:05:30 | 2026-03-08T14:05:30-04:00[America/New_York]
ISO_WEEK_DATE 2026-W10-7, BASIC_ISO_DATE 20260308

US    Sunday, March 8, 2026 at 2:05 PM
FR    dimanche 8 mars 2026 à 14:05
CHINA 2026年3月8日 星期日 14:05
dd/MM/uuuu 08/03/2026
MEDIUM US    Mar 8, 2026
MEDIUM CHINA 2026年3月8日

parse 08/03/2026 with dd/MM/uuuu = 2026-03-08
2026-3-8 -> Text '2026-3-8' could not be parsed at index 5
2026-02-30 -> Text '2026-02-30' could not be parsed: Invalid date 'FEBRUARY 30'
2026-13-01 -> Text '2026-13-01' could not be parsed: Invalid value for MonthOfYear (valid values 1 - 12): 13
8/3/2026 -> Text '8/3/2026' could not be parsed at index 0 (error index 0)

date        day        yyyy        YYYY (US)   YYYY (UK)
2026-12-26  SATURDAY   2026-12-26  2026-12-26  2026-12-26
2026-12-27  SUNDAY     2026-12-27  2027-12-27  2026-12-27
2026-12-31  THURSDAY   2026-12-31  2027-12-31  2026-12-31
2027-01-02  SATURDAY   2027-01-02  2027-01-02  2026-01-02
2027-01-04  MONDAY     2027-01-04  2027-01-04  2027-01-04

STRICT yyyy -> Text '2026-03-08' could not be parsed: Unable to obtain LocalDate from TemporalAccessor: {DayOfMonth=8, MonthOfYear=3, YearOfEra=2026},ISO of type java.time.format.Parsed
STRICT uuuu -> 2026-03-08
STRICT uuuu, 2026-02-29 -> Text '2026-02-29' could not be parsed: Invalid date 'February 29' as '2026' is not a leap year
SMART (default), 2026-02-29 -> 2026-02-28
```

Names follow the formatter's `Locale`, and bad text throws `DateTimeParseException` with the position or the reason. `YYYY` gives the wrong year near New Year, differently for US and UK week rules; `uuuu` with `STRICT` is the safest pattern for parsing.

### 7. `Clock` and `Date` interop: [`Ex7ClockAndInterop.java`](../../code/part-1-core-java/22-dates-and-times/Ex7ClockAndInterop.java)

```text
clock            FixedClock[2026-12-31T23:30:00Z,Europe/Berlin]
Instant.now      2026-12-31T23:30:00Z
LocalDate.now    2027-01-01
ZonedDateTime.now 2027-01-01T00:30+01:00[Europe/Berlin]
same clock in UTC 2026-12-31

coupon valid at fixed clock?      true
coupon valid one day later?       false
offset clock instant              2027-01-01T23:30:00Z

Date.from(instant).getTime() = 1772953200000
date.toInstant()             = 2026-03-08T07:00:00Z
round trip equal?            true
as New York time             2026-03-08T03:00-04:00[America/New_York]
```

With a fixed clock, `now(clock)` is predictable, and the clock's zone decides the date. `Clock.offset` moves time forward without waiting. `Date.from` and `toInstant()` convert losslessly through `Instant`.

## Recap

- Use `java.time` (Java 8+). `java.util.Date` and `Calendar` are mutable, `Calendar` months start at 0, and a `Date` is really an instant; recognise them, but don't use them in new code.
- `LocalDate`, `LocalTime` and `LocalDateTime` have no zone. `ZonedDateTime` adds a `ZoneId` (rules), `OffsetDateTime` a fixed `ZoneOffset`, and `Instant` is a point on the UTC time line. Store an `Instant`; display a `ZonedDateTime`.
- All `java.time` objects are immutable: `plusDays` returns a new object, and ignoring it is a silent bug. Compare with `equals`, `isBefore`, `isAfter`.
- `plusMonths` clamps to the month's last day (Jan 31 + 1 month = Feb 28). Compute schedules from the original date. `ChronoUnit.DAYS.between` counts whole units; `Period.between` gives years, months and days.
- `Duration` is exact time (`PT24H`); `Period` is calendar time (`P1D`). Across a DST change they differ: in New York on 2026-03-08, one day is 23 hours.
- Convert zones with `withZoneSameInstant`. `ZonedDateTime.of` moves a gap time forward and picks the earlier offset in an overlap. Use region IDs, not abbreviations.
- `toString`/`parse` use ISO-8601. `DateTimeFormatter.ofPattern(pattern, locale)` formats for people; names depend on the `Locale`, so pass one. Bad input throws `DateTimeParseException`. Use `uuuu` or `yyyy`, never `YYYY` (week-based year).
- `now()` depends on the system clock and default zone. Inject a `Clock` and use `Clock.fixed` in tests (lesson 29).
- Bridge to old code with `Date.from(instant)` and `date.toInstant()`.

---

<!-- nav -->
[← 21 — Nested, inner & anonymous classes](21-nested-inner-and-anonymous-classes.md) · [📋 Roadmap](../ROADMAP.md) · [23 — File I/O (`java.nio.file`) & console input →](23-file-io-and-console-input.md)
<!-- /nav -->
