# 39 — Configuration and profiles

<!-- nav -->
[← 38 — Spring MVC & REST controllers](38-spring-mvc-and-rest-controllers.md) · [📋 Roadmap](../ROADMAP.md) · [40 — Layered architecture & DTOs →](40-layered-architecture-and-dtos.md)
<!-- /nav -->

> **Goal:** Move settings out of the code: read them with `@Value` or bind a whole group into a `@ConfigurationProperties` record, switch sets of settings with profiles (`dev`, `prod`), and know which source wins when the same setting is given in a file, an environment variable and on the command line.

## Where we are

Bookshelf from [lesson 38](38-spring-mvc-and-rest-controllers.md) works, but some of its choices are written into the Java code: the `/hello` text, "always seed three sample books", "return every book from `GET /books`". On a developer's laptop and on a production server those choices should differ, and changing them shouldn't mean recompiling.

Spring Boot's answer is **externalized configuration**: the code asks for a *named setting* such as `bookshelf.welcome-message`, and the value comes from outside the code: a file in the jar, a file next to it, an environment variable, a command-line argument. Lesson 36 already used this once, `server.port=9090`, and lessons 37 and 38 turned off the banner with `spring.main.banner-mode=off`. This lesson shows how it works and how to use it for our own settings.

---

## `application.properties`

The file `src/main/resources/application.properties` ends up inside the jar, and Boot reads it at startup. Each line is `key=value`; `#` starts a comment:

```properties
spring.application.name=bookshelf

# Our own settings, bound to BookshelfProperties
bookshelf.welcome-message=Hello from bookshelf!
bookshelf.max-limit=20
bookshelf.seed-data=true
```

- **Keys** are dotted names, lower-case, with dashes between words (`max-limit`). This *kebab-case* form is the canonical one.
- **Boot's own keys** start with a known prefix: `server.*` (port...), `spring.*` (application, profiles, later `spring.jpa.*` in lesson 42 and `spring.datasource.*` in lesson 46), `logging.*`. The reference documentation lists them all under "Common Application Properties".
- **Our own keys** get a prefix of their own, here `bookshelf.*`, so they can't clash with Boot's.
- **Values are text.** Spring converts them to whatever type the code asks for: `20` to `int`, `true` to `boolean`, `1500ms` to a `Duration`, `a,b,c` to a `List`.

All sources of settings (this file, others shown below, the JVM's system properties, the operating system's environment variables) are collected into one object, the **`Environment`**, which is itself a bean. The code never opens the file; it asks the `Environment`, directly or through two annotations:

```mermaid
flowchart LR
    F["application.properties<br/>application-dev.properties"] --> ENV["Environment<br/>(one bean, all sources)"]
    E["environment variables"] --> ENV
    A["command-line arguments"] --> ENV
    ENV -- "one key" --> V["@Value(#quot;${bookshelf.welcome-message}#quot;)"]
    ENV -- "a whole prefix" --> CP["@ConfigurationProperties(#quot;bookshelf#quot;)<br/>record BookshelfProperties"]
    V --> B["beans"]
    CP --> B
```

### A word on YAML

Boot reads `application.yml` just as well. YAML uses indentation instead of repeating prefixes:

```yaml
bookshelf:
  welcome-message: Hello from bookshelf!
  max-limit: 20
  seed-data: true
```

The two formats are equivalent; pick one per project. YAML is shorter for deep nesting and lists ([exercise 2](../../code/part-3-spring-boot/39-configuration-and-profiles/ex2-configuration-properties/) uses it), but indentation mistakes are easy to make, and some values need quotes (a bare `off` means the boolean `false`). If both files exist in the same place and set the same key, the `.properties` file wins. Bookshelf stays with `.properties`.

---

## `@Value`: one setting at a time

`@Value("${key}")` on a constructor parameter (or a field) injects one setting. `${...}` is a **placeholder**, looked up in the `Environment`, and `${key:default}` adds a fallback:

```java
@Component
public class Greeter {
    public Greeter(@Value("${greeting.text}") String text,
                   @Value("${greeting.repeat:1}") int repeat,
                   @Value("${greeting.names}") List<String> names,
                   @Value("${greeting.timeout}") Duration timeout) { ... }
}
```

With `greeting.names=Ada,Linus,Grace` and `greeting.timeout=1500ms` in the file and no `greeting.repeat` at all, [exercise 1](../../code/part-3-spring-boot/39-configuration-and-profiles/ex1-value-injection/) prints:

```text
repeat=1, names=[Ada, Linus, Grace] (3 items), timeout=PT1.5S = 1500 ms
```

A placeholder **without** a default whose key is set nowhere stops the application at startup, with `Caused by: org.springframework.util.PlaceholderResolutionException: Could not resolve placeholder 'greeting.signature' in value "${greeting.signature}"`. That failure is a feature: a missing setting is found when the app starts, not hours later when some request first needs it.

`@Value` is handy for one or two values. For a group of related settings it gets repetitive (the key string repeated at every use, each value converted on its own, no single place that lists the app's settings). That is what `@ConfigurationProperties` is for.

---

## `@ConfigurationProperties`: a typed settings object

Bookshelf gets one record that holds all `bookshelf.*` settings ([`BookshelfProperties`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/java/com/example/bookshelf/BookshelfProperties.java)):

```java
@ConfigurationProperties("bookshelf")
public record BookshelfProperties(
        @DefaultValue("Hello from bookshelf!") String welcomeMessage,
        @DefaultValue("20") int maxLimit,
        @DefaultValue("true") boolean seedData) {
}
```

and `@ConfigurationPropertiesScan` next to `@SpringBootApplication` on the application class registers it as a bean.

At startup Boot **binds** the record: for every record component (`welcomeMessage`, `maxLimit`, `seedData`) it looks for `bookshelf.` + the component's name in kebab-case, converts the text to the component's type, and calls the record's constructor. `@DefaultValue` (from `org.springframework.boot.context.properties.bind`) is used only when no source sets the key.

```mermaid
flowchart LR
    K1["bookshelf.welcome-message"] --> C1["String welcomeMessage"]
    K2["bookshelf.max-limit"] --> C2["int maxLimit"]
    K3["bookshelf.seed-data"] --> C3["boolean seedData"]
    C1 --> R["new BookshelfProperties(...)<br/>a bean, injected like any other"]
    C2 --> R
    C3 --> R
```

`@ConfigurationPropertiesScan` finds `@ConfigurationProperties` classes in the application's package and below, like component scanning (lesson 37). The bean gets a generated name, `bookshelf-com.example.bookshelf.BookshelfProperties` (prefix + class name), as the startup report below shows. Any bean then takes it through its constructor:

```java
@GetMapping("/hello")
public String hello() {
    return properties.welcomeMessage() + " " + catalog.count() + " books on the shelf.";
}
```

Compared with `@Value`:

| | `@Value("${...}")` | `@ConfigurationProperties` record |
| --- | --- | --- |
| reads | one key | every key under a prefix |
| key written as | a string, at each use | once, the prefix |
| result | a plain value | an immutable, typed object; `toString()` shows all settings |
| nested groups, lists, maps | awkward | natural ([exercise 2](../../code/part-3-spring-boot/39-configuration-and-profiles/ex2-configuration-properties/)) |
| good for | one-off values | an app's own settings |

A value that doesn't convert is caught at startup too, with a report that names the key, the value, and **where it came from**:

```text
$ java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --bookshelf.max-limit=lots
...
***************************
APPLICATION FAILED TO START
***************************

Description:

Failed to bind properties under 'bookshelf.max-limit' to int:

    Property: bookshelf.max-limit
    Value: "lots"
    Origin: "bookshelf.max-limit" from property source "commandLineArgs"
    Reason: failed to convert java.lang.String to @org.springframework.boot.context.properties.bind.DefaultValue int (caused by java.lang.NumberFormatException: For input string: "lots")
...
```

(Checking *ranges*, such as "max-limit must be at least 1", is Bean Validation, lesson 43.) IDEs can also auto-complete your own keys if the optional `spring-boot-configuration-processor` dependency is added; bookshelf does without it.

---

## Profiles: named sets of settings

A **profile** is a name such as `dev` or `prod`. When a profile is active, Boot also loads `application-<profile>.properties`, **on top of** `application.properties`: keys in the profile file replace the same keys from the base file; all other keys stay. Bookshelf has two:

```properties
# application-dev.properties
bookshelf.welcome-message=Hello from bookshelf (dev)!
bookshelf.max-limit=2
logging.level.com.example.bookshelf=DEBUG
```

```properties
# application-prod.properties
bookshelf.welcome-message=Welcome to the bookshelf.
bookshelf.seed-data=false
spring.main.banner-mode=off
```

`dev` uses a small page size so limiting is visible with only three books, and turns on `DEBUG` logs for our package (logging levels: [lesson 30](../part-2-ecosystem/30-logging-with-slf4j-and-logback.md)). `prod` starts with an empty catalog and no banner. Lesson 42 will add database settings to these same files, and lesson 46 will start the `prod` profile inside Docker.

```mermaid
flowchart TD
    BASE["application.properties<br/>welcome-message = Hello from bookshelf!<br/>max-limit = 20<br/>seed-data = true"]
    DEV["application-dev.properties<br/>welcome-message = Hello from bookshelf (dev)!<br/>max-limit = 2"]
    RES["result with dev active<br/>welcome-message = Hello from bookshelf (dev)!<br/>max-limit = 2<br/>seed-data = true"]
    BASE -- "loaded first" --> RES
    DEV -- "overrides the same keys" --> RES
```

A profile is activated by the setting `spring.profiles.active`, which can come from any source:

```bash
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev   # argument
SPRING_PROFILES_ACTIVE=prod java -jar target/bookshelf-0.0.1-SNAPSHOT.jar   # environment variable
```

The first log lines say which profiles are active: `No active profile set, falling back to 1 default profile: "default"` without one, `The following 1 profile is active: "dev"` with one. Several profiles can be active (`--spring.profiles.active=dev,prod`); for a key set in both files, the profile listed **last** wins. A name with no file, even a typo such as `Prod` (names are case-sensitive), is silently accepted and just changes nothing ([exercise 4](../../code/part-3-spring-boot/39-configuration-and-profiles/ex4-profiles/)).

Profiles can also switch **beans**. `@Profile("prod")` on a `@Component` creates it only when `prod` is active; `@Profile("!prod")` only when it isn't. That is how a real mail sender in production and a console one everywhere else can share one interface (exercise 4 does this). Bookshelf only uses profile *files*.

---

## Environment variables and relaxed binding

Servers and containers (lesson 46) are usually configured through **environment variables**. A name like `bookshelf.max-limit` isn't a valid shell variable name (shells allow only letters, digits and `_`), so Boot maps names with **relaxed binding**: for an environment variable, take the property name, replace `.` with `_`, remove `-`, and write it in upper case.

```mermaid
flowchart LR
    P["bookshelf.max-limit"] -- "dots become _" --> S1["bookshelf_max-limit"]
    S1 -- "dashes removed" --> S2["bookshelf_maxlimit"]
    S2 -- "upper case" --> EV["BOOKSHELF_MAXLIMIT"]
```

| Property | Environment variable |
| --- | --- |
| `bookshelf.welcome-message` | `BOOKSHELF_WELCOMEMESSAGE` |
| `bookshelf.max-limit` | `BOOKSHELF_MAXLIMIT` |
| `bookshelf.seed-data` | `BOOKSHELF_SEEDDATA` |
| `spring.profiles.active` | `SPRING_PROFILES_ACTIVE` |

Boot 4.2 also accepted `BOOKSHELF_MAX_LIMIT` (dash as underscore) in the runs for this lesson, but the form without the dash is the documented one. Relaxed binding works in files and arguments too: `--mail.fromAddress` or `--mail.retry_count` bind to `from-address` and `retry-count`, and list items can be given as `MAIL_RECIPIENTS_0`, `MAIL_RECIPIENTS_1` ([exercise 3](../../code/part-3-spring-boot/39-configuration-and-profiles/ex3-relaxed-binding/)).

When an environment variable doesn't convert, the startup report names it, which helps a lot on a server:

```text
$ BOOKSHELF_MAXLIMIT=lots java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
...
    Property: bookshelf.max-limit
    Value: "lots"
    Origin: System Environment Property "BOOKSHELF_MAXLIMIT"
...
```

---

## Precedence: who wins?

The same key may be set in several places. Boot keeps every source in an ordered list and returns the value from the **first** source that has the key. The sources most often used, highest first:

```mermaid
flowchart TD
    A1["1. command-line arguments<br/>--bookshelf.welcome-message=..."] --> A2["2. Java system properties<br/>java -Dbookshelf.welcome-message=..."]
    A2 --> A3["3. environment variables<br/>BOOKSHELF_WELCOMEMESSAGE=..."]
    A3 --> A4["4. profile files<br/>application-dev.properties"]
    A4 --> A5["5. application.properties"]
    A5 --> A6["6. no source has the key:<br/>@DefaultValue in the record,<br/>or a ${key:default} placeholder"]
```

The rule of thumb is "the more specific to *this* run, the higher": the jar's files hold the defaults, the environment of a machine overrides them, and an argument typed for one start overrides everything. (A file *outside* the jar, `./config/application.properties`, sits between the environment variables and the files inside the jar; [exercise 5](../../code/part-3-spring-boot/39-configuration-and-profiles/ex5-precedence-ladder/) prints the full list.)

Three starts of bookshelf with the `dev` profile, each adding a higher source for `bookshelf.welcome-message`. Each start is followed by a `curl` from a second terminal:

```text
$ java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
$ curl -s localhost:8080/hello
Hello from bookshelf (dev)! 3 books on the shelf.

$ BOOKSHELF_WELCOMEMESSAGE='Hello from an env var!' java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
$ curl -s localhost:8080/hello
Hello from an env var! 3 books on the shelf.

$ BOOKSHELF_WELCOMEMESSAGE='Hello from an env var!' java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev '--bookshelf.welcome-message=Hello from the command line!'
$ curl -s localhost:8080/hello
Hello from the command line! 3 books on the shelf.
```

The profile file beat `application.properties`, the environment variable beat the profile file, and the argument beat the environment variable. Precedence works per key: in all three runs `max-limit` still came from the `dev` file (`settings: BookshelfProperties[welcomeMessage=Hello from the command line!, maxLimit=2, seedData=true]`), because nothing higher set it. Likewise `SPRING_PROFILES_ACTIVE=prod BOOKSHELF_SEEDDATA=true` gives the prod greeting with all three books, the kind of one-key override lesson 46 relies on.

---

## Full example: bookshelf reads its settings

[`bookshelf/`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/) starts as a copy of lesson 38's project. The pom and the CRUD API are unchanged; `GET /books` gains one optional query parameter, `limit`.

| File | Change |
| --- | --- |
| [`BookshelfProperties`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/java/com/example/bookshelf/BookshelfProperties.java) | new: the `bookshelf.*` settings record |
| [`BookshelfApplication`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/java/com/example/bookshelf/BookshelfApplication.java) | `@ConfigurationPropertiesScan` |
| [`HelloController`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/java/com/example/bookshelf/HelloController.java) | greeting from `welcomeMessage()` |
| [`BookController`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/java/com/example/bookshelf/BookController.java) | `GET /books?limit=N`, capped at `maxLimit()` |
| [`BookCatalog`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/java/com/example/bookshelf/BookCatalog.java) | seeds only if `seedData()`; logs each stored book at `DEBUG` |
| [`StartupReport`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/java/com/example/bookshelf/StartupReport.java) | prints the active profiles and the settings |
| [`application.properties`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/resources/application.properties), [`application-dev.properties`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/resources/application-dev.properties), [`application-prod.properties`](../../code/part-3-spring-boot/39-configuration-and-profiles/bookshelf/src/main/resources/application-prod.properties) | the settings shown above |

The new `list` method. `Math.clamp` (Java 21+) keeps the requested size between 0 and the configured maximum, and no `limit` means "the maximum":

```java
@GetMapping
public List<Book> list(@RequestParam(required = false) String author,
        @RequestParam(required = false) Integer limit) {
    List<Book> books = author == null ? catalog.findAll() : catalog.findByAuthor(author);
    int max = properties.maxLimit();
    int size = limit == null ? max : Math.clamp(limit, 0, max);
    return books.stream().limit(size).toList();
}
```

The catalog's `@PostConstruct` now starts with `if (!properties.seedData()) { log.info(...); return; }`.

### Running it

```bash
cd code/part-3-spring-boot/39-configuration-and-profiles/bookshelf
mvn -q package
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar                              # no profile
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev  # dev
SPRING_PROFILES_ACTIVE=prod java -jar target/bookshelf-0.0.1-SNAPSHOT.jar   # prod
```

**No profile.** The values come from `application.properties`:

```text
$ curl -s localhost:8080/hello
Hello from bookshelf! 3 books on the shelf.
$ curl -s 'localhost:8080/books?limit=1'
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}]
$ curl -s 'localhost:8080/books?limit=99'
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008},{"id":3,"title":"Head First Design Patterns","author":"Eric Freeman","year":2004}]
```

**`dev`.** The startup log, trimmed (`...` replaces the timestamp, PID and thread; the level is kept because it matters here):

```text
... INFO c.e.bookshelf.BookshelfApplication       : Starting BookshelfApplication v0.0.1-SNAPSHOT using Java 25.0.5.1 with PID 45241 (...)
... DEBUG c.e.bookshelf.BookshelfApplication       : Running with Spring Boot v4.2.0, Spring v7.1.0
... INFO c.e.bookshelf.BookshelfApplication       : The following 1 profile is active: "dev"
...
... DEBUG com.example.bookshelf.BookCatalog        : stored Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
[notify] added #1 Effective Java
...
--- 3. CommandLineRunner: the context is ready
active profiles: [dev]
settings: BookshelfProperties[welcomeMessage=Hello from bookshelf (dev)!, maxLimit=2, seedData=true]
...
our beans: [appConfig, bookCatalog, bookController, bookshelf-com.example.bookshelf.BookshelfProperties, bookshelfApplication, consoleNotifier, emailNotifier, helloController, startupReport]
...
```

```text
$ curl -s localhost:8080/hello
Hello from bookshelf (dev)! 3 books on the shelf.
$ curl -s localhost:8080/books
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008}]
$ curl -s 'localhost:8080/books?limit=3'
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008}]
```

**`prod`.** No banner, no sample books (`2. @PostConstruct: bookshelf.seed-data=false, starting empty` in the log):

```text
$ curl -s localhost:8080/hello
Welcome to the bookshelf. 0 books on the shelf.
$ curl -s localhost:8080/books
[]
```

Reading it:

- **One jar, three behaviours.** Nothing was recompiled between the runs; only the active profile changed.
- **`logging.level.com.example.bookshelf=DEBUG`** in the `dev` file made both the catalog's `stored ...` lines and Boot's own `Running with Spring Boot v4.2.0` DEBUG line (the application class is in our package) appear.
- **`?limit=3` in dev still returned two books**: the server's `max-limit` caps whatever the client asks for, a common guard on list endpoints.
- **The settings line** is the record's `toString()`, a quick way to see the final, merged values.

---

## Exercises

Each exercise is its own small Spring Boot project (parent 4.2.0, only `spring-boot-starter`, so no web server) in [`code/part-3-spring-boot/39-configuration-and-profiles/`](../../code/part-3-spring-boot/39-configuration-and-profiles/). Each is a console program that prints and exits, with the banner and startup info lines turned off.

```bash
cd code/part-3-spring-boot/39-configuration-and-profiles/ex1-value-injection
mvn -q package
java -jar target/ex1-value-injection-0.0.1-SNAPSHOT.jar
# ...the same in ex2 to ex5, with the arguments and variables shown below
```

### 1. `@Value` and the `Environment`: [`ex1-value-injection/`](../../code/part-3-spring-boot/39-configuration-and-profiles/ex1-value-injection/)

```text
$ java -jar target/ex1-value-injection-0.0.1-SNAPSHOT.jar
appName   = ex1-value-injection
java      = 25.0.5.1
signature = (no signature set)
combined  = app ex1-value-injection on Java 25.0.5.1
getProperty("greeting.text") = Welcome to the library
getProperty("greeting.repeat") = null
getProperty("greeting.repeat", Integer.class, 1) = 1
repeat=1, names=[Ada, Linus, Grace] (3 items), timeout=PT1.5S = 1500 ms
Welcome to the library, Ada and Linus and Grace!

$ java -jar target/ex1-value-injection-0.0.1-SNAPSHOT.jar --greeting.repeat=2 --greeting.timeout=2s '--greeting.names=Ada, Linus'
...
getProperty("greeting.repeat") = 2
getProperty("greeting.repeat", Integer.class, 1) = 2
repeat=2, names=[Ada, Linus] (2 items), timeout=PT2S = 2000 ms
Welcome to the library, Ada and Linus!
Welcome to the library, Ada and Linus!
```

`${java.version}` is a JVM system property, read through the same `Environment` as the file's keys, and placeholders can be mixed with text. A `${key:default}` default lives only in that one `@Value`, so `getProperty` still sees `null`. With `--spring.profiles.active=strict`, a `@Profile("strict")` bean asks for `greeting.signature` without a default, and the start fails with the `PlaceholderResolutionException` shown earlier; adding `--greeting.signature=Bob` makes it print `strict signature: Bob`.

### 2. A properties record from YAML: [`ex2-configuration-properties/`](../../code/part-3-spring-boot/39-configuration-and-profiles/ex2-configuration-properties/)

`application.yml` sets `library.*` with a list, a nested `contact` group and a `fees` map, bound into a record with a nested `Contact` record, `List<DayOfWeek>`, `Duration`, `DataSize` and `Map<String, BigDecimal>`:

```text
$ java -jar target/ex2-configuration-properties-0.0.1-SNAPSHOT.jar
City Library is open on [MONDAY, WEDNESDAY, FRIDAY]
loan period: PT504H = 21 days
max upload:  5242880B = 5120 KB
contact:     Contact[email=desk@library.example, phone=+1 555 0100]
fees:        {late-per-day=0.25, lost-book=30}
max loans:   5

$ java -jar target/ex2-configuration-properties-0.0.1-SNAPSHOT.jar --library.max-loans=8 --library.open-days=SATURDAY,SUNDAY --library.fees.lost-book=45.50
City Library is open on [SATURDAY, SUNDAY]
...
fees:        {lost-book=45.50, late-per-day=0.25}
max loans:   8

$ java -jar target/ex2-configuration-properties-0.0.1-SNAPSHOT.jar --library.open-days=FUNDAY
...
    Origin: "library.open-days" from property source "commandLineArgs"
    Reason: failed to convert java.lang.String to java.time.DayOfWeek (caused by java.lang.IllegalArgumentException: No enum constant java.time.DayOfWeek.FUNDAY)

Action:

Update your application's configuration. The following values are valid:

    FRIDAY
    MONDAY
    SATURDAY
    SUNDAY
    THURSDAY
    TUESDAY
    WEDNESDAY
```

`21d` and `5MB` are Boot's units for `Duration` and `DataSize` (5 MB = 5 × 1024 KB here). An argument replaces a whole list but only one entry of a map. For a bad enum value the report even lists the valid ones; `--library.loan-period='three weeks'` fails the same way (`'three weeks' is not a valid duration`).

### 3. Relaxed binding: [`ex3-relaxed-binding/`](../../code/part-3-spring-boot/39-configuration-and-profiles/ex3-relaxed-binding/)

`record MailProperties(String fromAddress, int retryCount, List<String> recipients)` under the prefix `mail`, plus an `@Value("${mail.from-address}")` for comparison:

```text
$ java -jar target/ex3-relaxed-binding-0.0.1-SNAPSHOT.jar
MailProperties[fromAddress=noreply@example.com, retryCount=3, recipients=[desk@example.com]]
@Value("${mail.from-address}") = noreply@example.com
$ MAIL_FROMADDRESS=env@example.com MAIL_RETRYCOUNT=5 java -jar target/ex3-relaxed-binding-0.0.1-SNAPSHOT.jar
MailProperties[fromAddress=env@example.com, retryCount=5, recipients=[desk@example.com]]
@Value("${mail.from-address}") = env@example.com
$ MAIL_RECIPIENTS_0=a@example.com MAIL_RECIPIENTS_1=b@example.com java -jar target/ex3-relaxed-binding-0.0.1-SNAPSHOT.jar
MailProperties[fromAddress=noreply@example.com, retryCount=3, recipients=[a@example.com, b@example.com]]
@Value("${mail.from-address}") = noreply@example.com
$ java -jar target/ex3-relaxed-binding-0.0.1-SNAPSHOT.jar --mail.fromAddress=camel@example.com --mail.retry_count=7
MailProperties[fromAddress=camel@example.com, retryCount=7, recipients=[desk@example.com]]
@Value("${mail.from-address}") = camel@example.com
```

Environment variables in the documented form (`MAIL_FROMADDRESS`) bind, a list can come as numbered variables (or as one comma-separated `MAIL_RECIPIENTS`, which gives the same list), and camelCase or underscores work in arguments. `@Value` saw the same relaxed values because its key is written in the canonical kebab-case form.

### 4. Profiles for settings and beans: [`ex4-profiles/`](../../code/part-3-spring-boot/39-configuration-and-profiles/ex4-profiles/)

Two `MailSender` beans: `ConsoleMailSender` with `@Profile("!prod")` and `SmtpMailSender` with `@Profile("prod")`. The `shop.*` keys are set in `application.properties` and partly overridden in the `dev` and `prod` files:

```text
$ java -jar target/ex4-profiles-0.0.1-SNAPSHOT.jar
active profiles: []
greeting=Welcome (no profile file), currency=EUR, debug-prices=false
mail sender: ConsoleMailSender
[console mail to ada@example.com] your order has shipped
$ SPRING_PROFILES_ACTIVE=prod java -jar target/ex4-profiles-0.0.1-SNAPSHOT.jar
active profiles: [prod]
greeting=Welcome to the shop, currency=EUR, debug-prices=false
mail sender: SmtpMailSender
[would connect to smtp.example.com:587 and send to ada@example.com] your order has shipped
$ java -jar target/ex4-profiles-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod,dev
active profiles: [prod, dev]
greeting=Welcome, developer, currency=EUR, debug-prices=true
mail sender: SmtpMailSender
[would connect to smtp.example.com:587 and send to ada@example.com] your order has shipped
$ java -jar target/ex4-profiles-0.0.1-SNAPSHOT.jar --spring.profiles.active=Prod
active profiles: [Prod]
greeting=Welcome (no profile file), currency=EUR, debug-prices=false
mail sender: ConsoleMailSender
[console mail to ada@example.com] your order has shipped
```

`currency` is set only in the base file, so every profile keeps it. With `prod,dev` both files load and `dev`, listed last, wins the shared key `shop.greeting`, while `SmtpMailSender` exists because `prod` is active. `Prod` is a different name from `prod`: no file, no `prod` beans, no error.

### 5. The precedence ladder: [`ex5-precedence-ladder/`](../../code/part-3-spring-boot/39-configuration-and-profiles/ex5-precedence-ladder/)

One key, `ladder.source`, is set in `SpringApplication.setDefaultProperties(...)`, in `application.properties` and `application-dev.properties` inside the jar, and in `config/application.properties` in the project folder (outside the jar). The run sets it in every source; `--show-sources` lists the `Environment`'s sources in order:

```text
$ LADDER_SOURCE='an environment variable' java -Dladder.source='a system property (-D)' -jar target/ex5-precedence-ladder-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev '--ladder.source=a command-line argument' --show-sources
ladder.source = a command-line argument
 1. configurationProperties
    ladder.source: a command-line argument
 2. commandLineArgs
    ladder.source: a command-line argument
 3. systemProperties
    ladder.source: a system property (-D)
 4. systemEnvironment
    ladder.source: an environment variable
 5. random
    ladder.source: -
 6. Config resource 'file [config/application.properties]' via location 'optional:file:./config/'
    ladder.source: config/application.properties (outside the jar)
 7. Config resource 'class path resource [application-dev.properties]' via location 'optional:classpath:/'
    ladder.source: application-dev.properties (inside the jar)
 8. Config resource 'class path resource [application.properties]' via location 'optional:classpath:/'
    ladder.source: application.properties (inside the jar)
 9. applicationInfo
    ladder.source: -
10. defaultProperties
    ladder.source: default properties (set in main)
```

Removing the top source each time (the last three runs start from `/tmp`, where there is no `config/` folder; `$OLDPWD` is the project folder):

```text
$ LADDER_SOURCE='an environment variable' java -Dladder.source='a system property (-D)' -jar target/ex5-precedence-ladder-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
ladder.source = a system property (-D)
$ LADDER_SOURCE='an environment variable' java -jar target/ex5-precedence-ladder-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
ladder.source = an environment variable
$ java -jar target/ex5-precedence-ladder-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
ladder.source = config/application.properties (outside the jar)
$ (cd /tmp && java -jar "$OLDPWD/target/ex5-precedence-ladder-0.0.1-SNAPSHOT.jar" --spring.profiles.active=dev)
ladder.source = application-dev.properties (inside the jar)
$ (cd /tmp && java -jar "$OLDPWD/target/ex5-precedence-ladder-0.0.1-SNAPSHOT.jar")
ladder.source = application.properties (inside the jar)
$ (cd /tmp && java -jar "$OLDPWD/target/ex5-precedence-ladder-0.0.1-SNAPSHOT.jar" --spring.config.name=nothing)
...
ladder.source = default properties (set in main)
```

This is the real list behind the precedence diagram. Entry 1 is not a source of its own but a view over all the others that adds relaxed names; `random` supplies `${random.int}`-style values. A file outside the jar beats even the jar's profile file, so an operator can change settings without rebuilding. `--spring.config.name=nothing` makes Boot look for `nothing.properties` instead of `application.properties`, leaving only the defaults (the trimmed lines are the banner and startup log, back because the settings that hide them were not loaded).

## Recap

- Settings live **outside the code** and are collected into the **`Environment`**: `application.properties` (or `application.yml`; `.properties` wins if both set a key), profile files, environment variables, system properties, command-line arguments.
- **`@Value("${key:default}")`** injects one setting; a placeholder with no value and no default stops the app at startup.
- **`@ConfigurationProperties("prefix")`** on a record binds a whole group into a typed, immutable bean; `@DefaultValue` supplies defaults, `@ConfigurationPropertiesScan` registers it. Bad values fail at startup with the key, the value and its origin.
- A **profile** (`spring.profiles.active=dev`) loads `application-dev.properties` on top of the base file; with several profiles the last one wins. `@Profile` switches beans. Profile names are case-sensitive, and unknown ones are silently accepted.
- **Relaxed binding** maps `bookshelf.max-limit` to the environment variable `BOOKSHELF_MAXLIMIT` and accepts camelCase or underscores in files and arguments.
- **Precedence**, highest first: command-line argument, system property, environment variable, files outside the jar, profile file in the jar, `application.properties`, defaults. It applies key by key.
- Bookshelf now has `bookshelf.welcome-message`, `bookshelf.max-limit` (caps `GET /books?limit=`) and `bookshelf.seed-data`, plus `dev` and `prod` profiles. Lesson 40 splits it into layers; lesson 42 adds database settings to the same files.

---

<!-- nav -->
[← 38 — Spring MVC & REST controllers](38-spring-mvc-and-rest-controllers.md) · [📋 Roadmap](../ROADMAP.md) · [40 — Layered architecture & DTOs →](40-layered-architecture-and-dtos.md)
<!-- /nav -->
