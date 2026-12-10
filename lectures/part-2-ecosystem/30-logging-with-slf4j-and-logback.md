# 30 — Logging (SLF4J & Logback)

<!-- nav -->
[← 29 — Unit testing with JUnit](29-unit-testing-with-junit.md) · [📋 Roadmap](../ROADMAP.md) · [31 — Gradle at a glance (vs Maven) →](31-gradle-at-a-glance.md)
<!-- /nav -->

> **Goal:** Replace `System.out.println` with real logging: call the SLF4J API from your code, let Logback decide what gets written where, and control levels, formats and files from a `logback.xml` instead of from the code.

## Why not `System.out.println`?

Every program so far reported what it was doing with `System.out.println`. That is fine for a ten-line exercise and painful for a real application:

| You want to… | With `println` | With a logging library |
| --- | --- | --- |
| know **when** something happened | build the timestamp yourself | `%d` in the pattern |
| know **which thread** and **which class** wrote it | add it to every message | `%thread`, `%logger` |
| tell an error from chatter | read every line | levels: TRACE, DEBUG, INFO, WARN, ERROR |
| silence the chatter in production | delete or comment out code | change one level in a config file |
| write to a file, or to both console and file | redirect the whole output | add an appender in the config |
| see a full stack trace for an error | call `e.printStackTrace()` | pass the exception as the last argument |

The idea behind every row: the **code** says what happened and how important it is; the **configuration** decides what is kept, how it looks, and where it goes. Those decisions can change without recompiling.

```mermaid
flowchart LR
    C["your code<br/>log.info(...)"] --> LG["logger<br/>(named after the class)"]
    LG --> LV{"level enabled<br/>for this logger?"}
    LV -- "no" --> DROP["dropped<br/>(almost free)"]
    LV -- "yes" --> EV["log event<br/>time, thread, level,<br/>logger, message"]
    EV --> A1["console appender"]
    EV --> A2["file appender"]
    A1 --> P1["formatted by a pattern"]
    A2 --> P2["formatted by a pattern"]
```

---

## The facade: SLF4J is the API, Logback does the work

Java has several logging libraries: **Logback**, **Log4j 2**, and the JDK's own **java.util.logging** (JUL). A library such as a database driver can't know which one your application uses. The answer is a **facade**: a small API that only defines how to *call* logging, with no opinion on where the output goes.

**SLF4J** (Simple Logging Facade for Java) is that API. Your code imports only `org.slf4j.Logger` and `org.slf4j.LoggerFactory`. At run time, SLF4J looks for a **provider** (also called a binding): a jar that implements the API. **Logback** is the provider used in this lesson; it was written by the same author as SLF4J and implements it directly.

```mermaid
flowchart TB
    APP["your code and your libraries<br/>import org.slf4j.Logger"] --> API["slf4j-api<br/>(the facade)"]
    API --> LB["logback-classic<br/>(used here)"]
    API -.-> L4["Log4j 2<br/>(via log4j-slf4j2-impl)"]
    API -.-> JUL["java.util.logging<br/>(via slf4j-jdk14)"]
    API -.-> NOP["no provider found:<br/>NOP, everything discarded"]
```

Exactly one provider should be on the classpath. Switching from Logback to Log4j 2 means swapping a dependency in `pom.xml`; not a line of Java changes.

### How SLF4J 2.x finds its provider

SLF4J 2.x uses the JDK's `ServiceLoader`. A provider jar contains a file `META-INF/services/org.slf4j.spi.SLF4JServiceProvider` naming its provider class. In `logback-classic-1.6.8.jar` that file contains:

```text
ch.qos.logback.classic.spi.LogbackServiceProvider
```

The first call to `LoggerFactory.getLogger(...)` triggers the search:

```mermaid
flowchart TD
    G["first LoggerFactory.getLogger(...)"] --> SL["ServiceLoader scans the classpath for<br/>META-INF/services/org.slf4j.spi.SLF4JServiceProvider"]
    SL --> F{"how many found?"}
    F -- "one" --> USE["use it (here: Logback)"]
    F -- "none" --> W["print a warning to stderr,<br/>use the NOP logger"]
    F -- "several" --> M["print a warning,<br/>use the first one"]
```

(SLF4J 1.x used a different mechanism, "static binding"; old provider jars built for 1.x are ignored by 2.x, which warns about them only when it finds no 2.x provider.)

With only `slf4j-api` and no provider ([Exercise 1](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex1-no-provider/)), the program still runs, but SLF4J warns once on standard error and every log call does nothing:

```text
SLF4J(W): No SLF4J providers were found.
SLF4J(W): Defaulting to no-operation (NOP) logger implementation
SLF4J(W): See https://www.slf4j.org/codes.html#noProviders for further details.
```

If your logs are mysteriously empty, look for that warning first.

### The dependencies

Every project in this lesson declares the API and the provider (lesson 28 explains dependencies and scopes):

```xml
<dependency>
    <groupId>org.slf4j</groupId>
    <artifactId>slf4j-api</artifactId>
    <version>2.0.20</version>
</dependency>
<dependency>
    <groupId>ch.qos.logback</groupId>
    <artifactId>logback-classic</artifactId>
    <version>1.6.8</version>
</dependency>
```

`logback-classic` pulls in `logback-core` and an `slf4j-api` of its own (2.0.19); the version declared directly in the pom, 2.0.20, wins ("nearest wins", lesson 28).

The projects are run with `mvn -q compile exec:java`; the `exec-maven-plugin` (3.8.0) names the main class in each `pom.xml`. One side effect shows up in every log line: `exec:java` runs your `main` inside Maven's own JVM, on a new thread named after the class, such as `com.example.logging.OrderApp.main()`. Started with plain `java`, the same line would show the thread `main`.

> The JDK also has a tiny logging API of its own, `System.Logger` (Java 9+), which by default writes through java.util.logging. Both work, but most libraries and frameworks, Spring Boot included, use SLF4J.

---

## Basic use

### One logger per class

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    ...
}
```

- `getLogger(OrderService.class)` names the logger after the fully qualified class name, `com.example.logging.service.OrderService`. That name is what the configuration matches on, and it appears in the output.
- `private static final`: one logger shared by all instances, never reassigned, not part of the class's API. The variable name `log` (or `logger`, or `LOG`) is a convention.
- `getLogger("payments")` also works and gives a logger named by a string, but class names are the norm.

### Levels

Five levels, from most detailed to most severe:

| Level | Meant for | Example |
| --- | --- | --- |
| `TRACE` | step-by-step detail, almost never on | "entering validate()" |
| `DEBUG` | detail useful while developing | "order 1 total = 30.0" |
| `INFO` | normal milestones | "order processor starting" |
| `WARN` | something odd, but the program copes | "order 1 already stored" |
| `ERROR` | something failed | "order 3 rejected" + stack trace |

A logger set to a level lets that level **and everything more severe** through:

```mermaid
flowchart LR
    T["TRACE"] --> D["DEBUG"] --> I["INFO"] --> W["WARN"] --> E["ERROR"]
    S["logger level set to INFO"] -. "lets through" .-> I
    S -. "lets through" .-> W
    S -. "lets through" .-> E
    S -. "drops" .-> D
    S -. "drops" .-> T
```

The **default** depends on the provider. Logback with no configuration at all sets the root logger to `DEBUG`, so TRACE is off and everything else is on ([Exercise 2](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex2-default-config/)). `OFF` is a sixth value for configuration only: it disables a logger entirely. `log.isDebugEnabled()` and friends ask whether a level is currently on.

### `{}` placeholders, not string concatenation

```java
log.debug("order {} total = {}", order.id(), order.total());   // good
log.debug("order " + order.id() + " total = " + order.total()); // works, but wasteful
```

Each `{}` is replaced by the next argument, using its `toString()`. The difference shows when the level is **off**: with placeholders, the logger checks the level first and never builds the message. With `+`, Java builds the whole string *before* calling `debug`, which then throws it away. [Exercise 3](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex3-placeholders/) counts the `toString()` calls of an argument, with DEBUG disabled, over 1000 calls each:

```text
concatenation, debug off: 1000 toString calls
placeholder,   debug off: 0 toString calls
```

The arguments themselves are still evaluated: `log.debug("{}", expensiveDetails())` calls the method even when DEBUG is off. For genuinely expensive work, guard with `if (log.isDebugEnabled())` or pass a lambda to the fluent API (below).

### Logging exceptions

Pass the exception as the **last argument**, after the values for the placeholders. SLF4J recognises it as a `Throwable` and the provider prints the stack trace, including every `Caused by:` ([Exercise 4](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex4-exceptions/)):

```java
log.error("order {} rejected", order.id(), e);      // message + full stack trace
log.error("order {} rejected: {}", order.id(), e.getMessage()); // message only: trace lost
```

Logging `e.getMessage()` alone throws away exactly the information needed to find the bug. And don't both log *and* rethrow the same exception: it ends up in the log twice. Log it where it is handled.

### The fluent API (SLF4J 2.x)

SLF4J 2 adds a builder style: `atInfo()`, `atDebug()`, … return an event builder.

```java
log.atInfo()
        .addKeyValue("orderId", 42)
        .addKeyValue("total", 30.0)
        .log("order stored");

log.atDebug().log(() -> "details: " + expensiveDetails()); // lambda runs only if DEBUG is on
```

Key-value pairs are structured data attached to the event; Logback prints them with `%kvp` as `orderId="42" total="30.0"` ([Exercise 5](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex5-mdc-and-fluent/)). Tools that collect logs as JSON can search on them. For everyday messages, the classic `log.info("...", args)` style is still the most common.

---

## Configuring Logback

### With no configuration file

When Logback finds no configuration, it sets up a console appender and the root level `DEBUG`, with a fixed format. One line from Exercise 2:

```text
17:11:59.536 [com.example.logging.DefaultConfig.main()] INFO com.example.logging.DefaultConfig -- level 3: INFO
```

Time, thread, level, logger, `--`, message. Timestamps (and, in general, thread names) **vary** between runs, in every output in this lesson.

### `logback.xml`

Logback looks on the classpath for `logback-test.xml`, then `logback.xml`. In a Maven project, `src/main/resources/logback.xml` is copied to `target/classes/` and so ends up on the classpath (and in the jar). A minimal file:

```xml
<configuration>
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{20} - %msg%n</pattern>
        </encoder>
    </appender>

    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
    </root>
</configuration>
```

- An **appender** is a destination: `ConsoleAppender`, `FileAppender`, `RollingFileAppender`, and many more (network, database, …).
- The **encoder** turns an event into bytes, here with a **pattern layout**.
- `<root>` configures the root logger: its level, and the appenders every event ends up in.

The pattern's conversion words:

| Word | Prints | Example |
| --- | --- | --- |
| `%d{HH:mm:ss.SSS}` | date/time, in a `DateTimeFormatter`-like format (lesson 22) | `17:11:26.424` |
| `%thread` | thread name | `worker-a1f3` |
| `%level`, `%-5level` | level; `-5` pads it left-aligned to 5 characters | `INFO ` |
| `%logger`, `%logger{20}` | logger name; `{20}` shortens package names to fit about 20 characters | `c.e.l.s.OrderService` |
| `%msg` | the formatted message | `order 2 is large: 1200.0` |
| `%n` | a line separator | |
| `%ex{3}` | the exception, at most 3 frames per trace (added in full automatically if absent) | |
| `%X{key}` | an MDC value (below) | `a1f3` |
| `%kvp` | key-value pairs from the fluent API | `orderId="42"` |

### Per-package levels and the root

Logger names form a tree by their dots: `com.example.logging.service.OrderService` is a child of `com.example.logging.service`, which is a child of `com.example.logging`, and so on up to the **root** logger. A logger with no level of its own uses the level of its nearest configured ancestor:

```xml
<logger name="com.example.logging.service" level="DEBUG"/>
<logger name="com.example.logging.repo" level="WARN"/>
<root level="INFO"> ... </root>
```

```mermaid
flowchart TB
    R["root<br/>INFO, appenders CONSOLE and FILE"] --> CE["com.example.logging<br/>(no level: inherits INFO)"]
    CE --> APP["...OrderApp<br/>INFO"]
    CE --> SV["...service<br/>DEBUG"]
    CE --> RP["...repo<br/>WARN"]
    SV --> OS["...service.OrderService<br/>DEBUG"]
    RP --> OR["...repo.OrderRepository<br/>WARN"]
```

This is how a real application turns on DEBUG for the one package being investigated while keeping a noisy library at WARN: `<logger name="org.hibernate" level="WARN"/>`. Events still travel up to the appenders attached to the root (Logback calls this *additivity*), so the two `<logger>` lines need no appenders of their own.

### Writing to a file

```xml
<appender name="FILE" class="ch.qos.logback.core.FileAppender">
    <file>logs/orders.log</file>
    <append>false</append>
    <encoder>
        <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger - %msg%n</pattern>
    </encoder>
</appender>
```

The path is relative to the working directory, and Logback creates the `logs/` folder. `append` defaults to `true` (keep adding to the file across runs); `false` starts fresh. Each appender has its own pattern, so the file can carry the full date and logger names while the console stays short. Log files don't belong in version control: this repository's `.gitignore` already ignores `*.log`.

### Rolling files

A plain file grows forever. A `RollingFileAppender` starts a new file when a **triggering** condition is met and renames the old one according to a **rolling policy**. The usual choice, `SizeAndTimeBasedRollingPolicy`, rolls over every day and when the file passes a size, and deletes old files:

```xml
<rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
    <fileNamePattern>logs/app-%d{yyyy-MM-dd}.%i.log</fileNamePattern>
    <maxFileSize>1KB</maxFileSize>      <!-- tiny, for the demo; 10MB is typical -->
    <maxHistory>7</maxHistory>
    <totalSizeCap>10KB</totalSizeCap>
</rollingPolicy>
```

```mermaid
flowchart LR
    W["events written to<br/>logs/app.log"] --> CHK{"past 1 KB,<br/>or a new day?"}
    CHK -- "no" --> W
    CHK -- "yes" --> REN["rename it to<br/>app-DATE.N.log"]
    REN --> NEW["start a new, empty<br/>logs/app.log"]
    NEW --> W
    REN --> CLEAN["delete files older than<br/>maxHistory days or over totalSizeCap"]
```

[Exercise 6](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex6-rolling-file/) writes 60 lines and lists the folder.

---

## MDC: context on every line

A server handles many requests at once, so their log lines interleave. The **MDC** (Mapped Diagnostic Context) is a per-thread map of values that the pattern can print on every line, with no need to pass them to each method:

```java
MDC.put("requestId", requestId);   // every log line on this thread now carries it
try {
    log.info("request received");
    checkStock();                  // logs inside it get the id too
} finally {
    MDC.remove("requestId");       // threads are reused: always clean up
}
```

With `[req=%X{requestId}]` in the pattern, Exercise 5 prints (first lines):

```text
[com.example.logging.MdcAndFluent.main()] [req=] INFO  before any request
[worker-a1f3] [req=a1f3] INFO  request received
[worker-a1f3] [req=a1f3] INFO  checking stock
```

Because the MDC belongs to the thread (lesson 24), two requests on two threads never see each other's id. Web frameworks commonly put a request or trace id there.

---

## Full example: an order processor

[`order-processor/`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/order-processor/) has three classes in three packages: [`OrderApp`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/order-processor/src/main/java/com/example/logging/OrderApp.java) feeds four orders to [`OrderService`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/order-processor/src/main/java/com/example/logging/service/OrderService.java), which validates them and passes them to [`OrderRepository`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/order-processor/src/main/java/com/example/logging/repo/OrderRepository.java). Its [`logback.xml`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/order-processor/src/main/resources/logback.xml) combines the pieces above:

- root level `INFO`, with `service` at `DEBUG` and `repo` at `WARN`;
- a **console** appender with a `ThresholdFilter`, so the console shows only INFO and above even though `service` logs DEBUG;
- a **file** appender, `logs/orders.log`, with full dates and logger names, receiving every event the loggers let through;
- the console threshold written as `${CONSOLE_LEVEL:-INFO}`: a variable read from a system property, `INFO` if unset.

```bash
cd code/part-2-ecosystem/30-logging-with-slf4j-and-logback/order-processor
mvn -q compile exec:java
```

Console output:

```text
17:11:26.424 [com.example.logging.OrderApp.main()] INFO  c.e.logging.OrderApp - order processor starting
17:11:26.430 [com.example.logging.OrderApp.main()] INFO  c.e.l.s.OrderService - processing order 1 (2 x book)
17:11:26.433 [com.example.logging.OrderApp.main()] INFO  c.e.l.s.OrderService - processing order 2 (1 x laptop)
17:11:26.433 [com.example.logging.OrderApp.main()] WARN  c.e.l.s.OrderService - order 2 is large: 1200.0
17:11:26.433 [com.example.logging.OrderApp.main()] INFO  c.e.l.s.OrderService - processing order 3 (0 x pen)
17:11:26.434 [com.example.logging.OrderApp.main()] ERROR c.e.l.s.OrderService - order 3 rejected
java.lang.IllegalArgumentException: quantity must be positive, was 0
	at com.example.logging.service.OrderService.validate(OrderService.java:35)
	at com.example.logging.service.OrderService.process(OrderService.java:20)
	at com.example.logging.OrderApp.main(OrderApp.java:27)
	at java.base/jdk.internal.reflect.DirectMethodHandleAccessor.invoke(DirectMethodHandleAccessor.java:104)
	at java.base/java.lang.reflect.Method.invoke(Method.java:565)
	at org.codehaus.mojo.exec.AbstractExecJavaBase.executeMainMethod(AbstractExecJavaBase.java:695)
	at org.codehaus.mojo.exec.ExecJavaMojo.executeMainMethod(ExecJavaMojo.java:142)
	at org.codehaus.mojo.exec.AbstractExecJavaBase.doExecClassLoader(AbstractExecJavaBase.java:670)
	at org.codehaus.mojo.exec.AbstractExecJavaBase.lambda$execute$0(AbstractExecJavaBase.java:433)
	at java.base/java.lang.Thread.run(Thread.java:1474)
17:11:26.437 [com.example.logging.OrderApp.main()] INFO  c.e.l.s.OrderService - processing order 1 (2 x book)
17:11:26.437 [com.example.logging.OrderApp.main()] WARN  c.e.l.r.OrderRepository - order 1 already stored, ignoring the duplicate
17:11:26.437 [com.example.logging.OrderApp.main()] INFO  c.e.logging.OrderApp - done: 2 of 4 orders processed
```

The lower stack frames belong to `exec:java`, which calls `main` by reflection (lesson 20). The repository's `debug` and `info` calls never appear: its logger is at WARN, so only the duplicate warning gets through.

`logs/orders.log` from the same run (stack trace trimmed to its first line):

```text
2026-12-09 17:11:26.424 [com.example.logging.OrderApp.main()] INFO  com.example.logging.OrderApp - order processor starting
2026-12-09 17:11:26.430 [com.example.logging.OrderApp.main()] INFO  com.example.logging.service.OrderService - processing order 1 (2 x book)
2026-12-09 17:11:26.432 [com.example.logging.OrderApp.main()] DEBUG com.example.logging.service.OrderService - order 1 total = 30.0
2026-12-09 17:11:26.433 [com.example.logging.OrderApp.main()] INFO  com.example.logging.service.OrderService - processing order 2 (1 x laptop)
2026-12-09 17:11:26.433 [com.example.logging.OrderApp.main()] DEBUG com.example.logging.service.OrderService - order 2 total = 1200.0
2026-12-09 17:11:26.433 [com.example.logging.OrderApp.main()] WARN  com.example.logging.service.OrderService - order 2 is large: 1200.0
2026-12-09 17:11:26.433 [com.example.logging.OrderApp.main()] INFO  com.example.logging.service.OrderService - processing order 3 (0 x pen)
2026-12-09 17:11:26.434 [com.example.logging.OrderApp.main()] ERROR com.example.logging.service.OrderService - order 3 rejected
java.lang.IllegalArgumentException: quantity must be positive, was 0
...
2026-12-09 17:11:26.437 [com.example.logging.OrderApp.main()] INFO  com.example.logging.service.OrderService - processing order 1 (2 x book)
2026-12-09 17:11:26.437 [com.example.logging.OrderApp.main()] DEBUG com.example.logging.service.OrderService - order 1 total = 30.0
2026-12-09 17:11:26.437 [com.example.logging.OrderApp.main()] WARN  com.example.logging.repo.OrderRepository - order 1 already stored, ignoring the duplicate
2026-12-09 17:11:26.437 [com.example.logging.OrderApp.main()] INFO  com.example.logging.OrderApp - done: 2 of 4 orders processed
```

The file has the three DEBUG lines the console filtered out. The same events, two destinations, two formats.

### Turning output down without touching code

Maven passes `-D` properties on its command line as system properties, and `exec:java` runs in Maven's JVM, so `${CONSOLE_LEVEL}` picks them up (stack trace trimmed to its first line, as above):

```text
$ mvn -q compile exec:java -DCONSOLE_LEVEL=WARN
17:11:01.639 [com.example.logging.OrderApp.main()] WARN  c.e.l.s.OrderService - order 2 is large: 1200.0
17:11:01.641 [com.example.logging.OrderApp.main()] ERROR c.e.l.s.OrderService - order 3 rejected
java.lang.IllegalArgumentException: quantity must be positive, was 0
...
17:11:01.646 [com.example.logging.OrderApp.main()] WARN  c.e.l.r.OrderRepository - order 1 already stored, ignoring the duplicate
$ mvn -q compile exec:java -DCONSOLE_LEVEL=OFF
$
```

With `OFF` the console stays empty, while `logs/orders.log` still receives all 23 lines. No Java was recompiled for any of this.

---

## Logging in Spring Boot

Spring Boot (Part 3, from lesson 32) uses exactly this stack by default: SLF4J and Logback arrive with its starters, and classes declare their loggers the same way. Levels can then also be set in `application.properties` (lesson 35), for example `logging.level.com.example=DEBUG`.

---

## Exercises

Each exercise is its own small Maven project in [`code/part-2-ecosystem/30-logging-with-slf4j-and-logback/`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/). Run each from inside its folder:

```bash
cd code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex1-no-provider
mvn -q compile exec:java
# ...and the same in ex2-default-config, ex3-placeholders, ex4-exceptions, ex5-mdc-and-fluent, ex6-rolling-file
```

`-q` hides Maven's own output, so what's shown is the program's output. Timestamps, dates and the `exec:java` thread names vary between runs and machines.

### 1. No provider: [`ex1-no-provider/`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex1-no-provider/)

```text
SLF4J(W): No SLF4J providers were found.
SLF4J(W): Defaulting to no-operation (NOP) logger implementation
SLF4J(W): See https://www.slf4j.org/codes.html#noProviders for further details.
logger class:  org.slf4j.helpers.NOPLogger
logger name:   NOP
error enabled: false
```

Only `slf4j-api` is in the pom. The three warnings go to standard error (`2>/dev/null` hides them), and the logger is a `NOPLogger` that reports every level as disabled, so the two log calls print nothing.

### 2. Logback's default configuration: [`ex2-default-config/`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex2-default-config/)

```text
17:11:59.531 [com.example.logging.DefaultConfig.main()] DEBUG com.example.logging.DefaultConfig -- level 2: DEBUG
17:11:59.536 [com.example.logging.DefaultConfig.main()] INFO com.example.logging.DefaultConfig -- level 3: INFO
17:11:59.537 [com.example.logging.DefaultConfig.main()] WARN com.example.logging.DefaultConfig -- level 4: WARN
17:11:59.537 [com.example.logging.DefaultConfig.main()] ERROR com.example.logging.DefaultConfig -- level 5: ERROR, the most severe
logger class:  ch.qos.logback.classic.Logger
logger name:   com.example.logging.DefaultConfig
trace enabled: false
debug enabled: true
17:11:59.539 [com.example.logging.DefaultConfig.main()] INFO payments -- a logger named by a string
```

With `logback-classic` added and no `logback.xml`, the logger is Logback's own class, the root level is DEBUG (the TRACE line is missing), and the format is Logback's fixed default.

### 3. Placeholders and cost: [`ex3-placeholders/`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex3-placeholders/)

```text
INFO  one: Report[42 rows]
INFO  two: a and 7
INFO  three: 1, 2.5, [x, y]
INFO  no argument for this one: {}
INFO  an escaped placeholder: {} and a real one: here
toString calls after the INFO lines: 1
concatenation, debug off: 1000 toString calls
placeholder,   debug off: 0 toString calls
expensiveDetails calls:   0
```

A `{}` with no argument is printed as is, and `\\{}` in Java source gives a literal `{}`. With DEBUG off, placeholders skip `toString()` entirely, and the `isDebugEnabled()` guard and the fluent lambda both skip the expensive call.

### 4. Logging exceptions: [`ex4-exceptions/`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex4-exceptions/)

```text
ERROR could not start shop-app
java.io.UncheckedIOException: config app.properties unavailable
	at com.example.logging.LoggingExceptions.loadConfig(LoggingExceptions.java:34)
	at com.example.logging.LoggingExceptions.main(LoggingExceptions.java:14)
	at java.base/jdk.internal.reflect.DirectMethodHandleAccessor.invoke(DirectMethodHandleAccessor.java:104)
Caused by: java.io.IOException: file not found: app.properties
	at com.example.logging.LoggingExceptions.readFile(LoggingExceptions.java:39)
	at com.example.logging.LoggingExceptions.loadConfig(LoggingExceptions.java:32)
	at com.example.logging.LoggingExceptions.main(LoggingExceptions.java:14)
ERROR could not start shop-app: config app.properties unavailable
ERROR could not start shop-app because {}
java.io.UncheckedIOException: config app.properties unavailable
	at com.example.logging.LoggingExceptions.loadConfig(LoggingExceptions.java:34)
	at com.example.logging.LoggingExceptions.main(LoggingExceptions.java:14)
	at java.base/jdk.internal.reflect.DirectMethodHandleAccessor.invoke(DirectMethodHandleAccessor.java:104)
Caused by: java.io.IOException: file not found: app.properties
	at com.example.logging.LoggingExceptions.readFile(LoggingExceptions.java:39)
	at com.example.logging.LoggingExceptions.loadConfig(LoggingExceptions.java:32)
	at com.example.logging.LoggingExceptions.main(LoggingExceptions.java:14)
WARN  retrying later
java.io.IOException: file not found: app.properties
	at com.example.logging.LoggingExceptions.readFile(LoggingExceptions.java:39)
	at com.example.logging.LoggingExceptions.loadConfig(LoggingExceptions.java:32)
	at com.example.logging.LoggingExceptions.main(LoggingExceptions.java:14)
```

The pattern's `%ex{3}` keeps 3 frames per trace. The exception as last argument brings its trace and cause; `e.getMessage()` gives one bare line. In SLF4J 2, a trailing `Throwable` is treated as the exception even when a `{}` is left unfilled.

### 5. MDC and the fluent API: [`ex5-mdc-and-fluent/`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex5-mdc-and-fluent/)

```text
[com.example.logging.MdcAndFluent.main()] [req=] INFO  before any request
[worker-a1f3] [req=a1f3] INFO  request received
[worker-a1f3] [req=a1f3] INFO  checking stock
[worker-a1f3] [req=a1f3] INFO  request done
[worker-b7c9] [req=b7c9] INFO  request received
[worker-b7c9] [req=b7c9] INFO  checking stock
[worker-b7c9] [req=b7c9] INFO  request done
[com.example.logging.MdcAndFluent.main()] [req=] INFO  after the requests
[com.example.logging.MdcAndFluent.main()] [req=] INFO  order stored orderId="42" total="30.0"
[com.example.logging.MdcAndFluent.main()] [req=] WARN  stock low for pen left="3"
```

Each worker thread sets its own `requestId`, and `checkStock()` logs it without receiving it as a parameter; the main thread's MDC stays empty. The last two lines come from the fluent API, with key-value pairs printed by `%kvp`.

### 6. Rolling files: [`ex6-rolling-file/`](../../code/part-2-ecosystem/30-logging-with-slf4j-and-logback/ex6-rolling-file/)

On a fresh run (no `logs/` folder yet):

```text
app-2026-12-09.0.log        1035 bytes
app-2026-12-09.1.log        1044 bytes
app-2026-12-09.2.log        1044 bytes
app.log                      348 bytes
```

Each time `app.log` grew past 1 KB it was renamed with the date and an index, and a new `app.log` started; the active file holds the last lines (events 55 to 60). A second run continues with indexes 3, 4, 5. The date in the names is the day of the run.

## Recap

- Logging beats `println`: levels, timestamps, thread and logger names, several destinations, and all of it controlled by configuration, not code.
- **SLF4J** is the facade your code calls (`org.slf4j.Logger`); a **provider** does the work. Here that is **Logback**; Log4j 2 and java.util.logging are alternatives. SLF4J 2.x finds the provider with `ServiceLoader`; with none, it warns `No SLF4J providers were found` and discards everything (NOP).
- `private static final Logger log = LoggerFactory.getLogger(Foo.class);` one logger per class, named after it.
- Levels TRACE, DEBUG, INFO, WARN, ERROR: a logger passes its level and everything more severe. Logback's unconfigured default is DEBUG.
- Use `{}` placeholders: the message is only built when the level is on. Arguments are still evaluated; guard expensive ones with `isDebugEnabled()` or a fluent-API lambda.
- Pass the exception as the **last argument** to get its stack trace and causes.
- `src/main/resources/logback.xml`: appenders (console, file, rolling file) with pattern encoders (`%d %thread %-5level %logger %msg %n`), `<logger>` levels per package, and the `<root>` level and appenders.
- The **MDC** adds per-thread context, such as a request id, to every line via `%X{key}`.
- Timestamps and thread names vary between runs. Spring Boot (lesson 32 on) uses SLF4J and Logback out of the box.

---

<!-- nav -->
[← 29 — Unit testing with JUnit](29-unit-testing-with-junit.md) · [📋 Roadmap](../ROADMAP.md) · [31 — Gradle at a glance (vs Maven) →](31-gradle-at-a-glance.md)
<!-- /nav -->
