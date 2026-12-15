# 45 — Getting Ready for Production

<!-- nav -->
[← 44 — Testing Spring Boot apps](44-testing-spring-boot-apps.md) · [📋 Roadmap](../ROADMAP.md) · [46 — Deploying with Docker (Dockerfile, Compose & PostgreSQL) →](46-deploying-with-docker.md)
<!-- /nav -->

> **Goal:** Make the bookshelf something a server can run and watch: Actuator endpoints for health, info and metrics (exposed on purpose, not all at once), a close look at the executable jar and its layers, a `prod` profile driven by environment variables, graceful shutdown, and JSON log lines.

## Where we are

The bookshelf has a REST API ([lesson 38](38-spring-mvc-and-rest-controllers.md)), settings and profiles ([lesson 39](39-configuration-and-profiles.md)), a database ([lesson 42](42-orm-and-spring-data-jpa.md)), validation ([lesson 43](43-validation-and-error-handling.md)) and 14 tests ([lesson 44](44-testing-spring-boot-apps.md)). On a laptop that is enough: you start it, read the console, stop it with Ctrl+C. On a server nobody watches the console. Other programs start the app, ask it "are you alive?", collect its logs, and stop it when a new version comes. Each of those needs something from the app:

| Who | Asks | This lesson's answer |
| --- | --- | --- |
| a load balancer, Docker, Kubernetes | "are you up? can you take traffic?" | `/actuator/health` |
| a person on call | "which version is this?" | `/actuator/info` |
| a monitoring system | "how many requests, how slow, how much memory?" | `/actuator/metrics` |
| a log collector | "what happened, in a form I can search?" | structured (JSON) logging |
| the deployment | "start it, configure it, stop it cleanly" | `java -jar`, env vars, graceful shutdown |

Lesson 46 puts the result into a Docker container; everything here is what that container will rely on.

---

## Spring Boot Actuator

**Actuator** adds ready-made **endpoints** for running an application: health, info, metrics, and more. It is one starter:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId> <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

According to `mvn dependency:tree`, it brings `spring-boot-actuator` and its auto-configuration, Boot 4's new `spring-boot-health` module, and **Micrometer** 1.18.0, the metrics library whose numbers Actuator shows. Without any configuration, the startup log gains the line `Exposing 1 endpoint beneath base path '/actuator'`, and only that one endpoint answers:

```text
$ curl -s localhost:8080/actuator
{"_links":{"self":{"href":"http://localhost:8080/actuator","templated":false},"health":{"href":"http://localhost:8080/actuator/health","templated":false},"health-path":{"href":"http://localhost:8080/actuator/health/{*path}","templated":true}}}
$ curl -s localhost:8080/actuator/health
{"groups":["liveness","readiness"],"status":"UP"}
$ curl -s localhost:8080/actuator/info
{"detail":"No static resource actuator/info.","status":404,"title":"Not Found"}
```

(Log and Maven output in this lesson is trimmed to the relevant lines, marked `...`. The 404 is a `ProblemDetail` from lesson 43's `ApiExceptionHandler`: for Spring MVC, an unexposed endpoint is just a path nothing handles.)

### Exposing endpoints on purpose

Actuator has more than twenty endpoints, some only when their technology is present. Some are harmless (`health`), some reveal a lot (`env` lists configuration, `beans` the whole container, `heapdump` downloads the JVM's memory, secrets included), and one can stop the app (`shutdown`). So Boot separates two questions:

```mermaid
flowchart LR
    E["an endpoint<br/>(health, info, env, shutdown, ...)"] --> A{"access allowed?<br/>management.endpoint.ID.access"}
    A -- "none" --> OFF["does not exist<br/>(default for shutdown, heapdump)"]
    A -- "read-only or unrestricted" --> X{"exposed over HTTP?<br/>management.endpoints.web.exposure.include"}
    X -- "not listed" --> HID["exists, but no URL<br/>(default for everything but health)"]
    X -- "listed" --> ANS["/actuator/ID answers"]
```

The bookshelf lists exactly what it needs, in `application.properties`:

```properties
management.endpoints.web.exposure.include=health,info,metrics
```

`include=*` would expose everything that has access, in one line. [Exercise 2](#2-what-is-exposed-and-where-ex2-exposure) shows what that means: 12 endpoints, including `env` and `beans` (285 beans, by name and class). Without Spring Security (not covered in this course), anyone who reaches the port can read them. The rule: **expose a short list on purpose**, never `*` on a server; if you need more, move them to a separate port that only the internal network reaches (`management.server.port=8081`, also in exercise 2).

---

## Health: "am I OK?"

`/actuator/health` asks a set of **health indicators** and combines their answers. With `spring-boot-starter-data-jpa` on the classpath there is one for the database; others check free disk space, SSL certificates, and the application's own availability state. To see each component, the bookshelf's base settings turn details on:

```properties
management.endpoint.health.show-details=always
```

```text
$ curl -s localhost:8080/actuator/health
{"components":{"db":{"details":{"database":"H2","validationQuery":"isValid()"},"status":"UP"},"diskSpace":{"details":{"total":1081101176832,"free":1018280275968,"threshold":10485760,"path":"/home/venix/proj/learn-java-springboot/code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/.","exists":true},"status":"UP"},"livenessState":{"status":"UP"},"ping":{"status":"UP"},"readinessState":{"status":"UP"},"ssl":{"details":{"expiringChains":[],"invalidChains":[],"validChains":[]},"status":"UP"}},"groups":["liveness","readiness"],"status":"UP"}
```

`db` borrowed a connection from the pool and asked the driver whether it is valid (`isValid()`, a JDBC method). One component also answers alone: `curl -s localhost:8080/actuator/health/db` gives `{"details":{"database":"H2","validationQuery":"isValid()"},"status":"UP"}`.

```mermaid
flowchart LR
    DB["db: UP"] --> AGG["overall status<br/>(the worst one wins)"]
    DISK["diskSpace: UP"] --> AGG
    PING["ping: UP"] --> AGG
    MORE["livenessState, readinessState,<br/>ssl, your own indicators"] --> AGG
    AGG -- "UP" --> OK["HTTP 200"]
    AGG -- "DOWN or OUT_OF_SERVICE" --> BAD["HTTP 503"]
```

The **HTTP status** is what machines read: a container healthcheck or a load balancer doesn't parse JSON, it checks for 200. [Exercise 1](#1-a-custom-health-indicator-ex1-health-indicator) writes an indicator of its own and watches the answer turn into `503`.

### Liveness and readiness

The two **groups** are a smaller question each. **Liveness** (`/actuator/health/liveness`): is the process working at all, or stuck so badly it should be restarted? **Readiness** (`/actuator/health/readiness`): may it receive requests *right now*? An app that is starting, shutting down, or waiting for a dependency is alive but not ready. Boot 4.2 creates both groups by default (`management.endpoint.health.probes.enabled` is `true`), and keeps external checks such as `db` out of liveness on purpose: a database outage should stop traffic, not make every instance restart in a loop.

Readiness also covers startup. Tomcat accepts connections *before* the `CommandLineRunner`s (seeding, `StartupReport`) have run, and only after them does Boot mark the app ready. A script that started the bookshelf with `SPRING_PROFILES_ACTIVE=prod` and polled `/actuator/health/readiness` every 20 ms printed each change of answer:

```text
18:40:31.569  [000]
18:40:38.776 {"status":"OUT_OF_SERVICE"} [503]
18:40:38.852 {"status":"UP"} [200]
```

First no connection at all (`000`), then for about 80 ms a server that answers but isn't ready (`503`, `OUT_OF_SERVICE`), then `UP`. The log of that run (in UTC) has `Tomcat started` at `02:40:38.564` and the last runner's line, `bookshelf started with 0 books`, at `02:40:38.818`. A healthcheck that only waited for *any* answer would have sent traffic too early.

### How much to show

Details help a developer, but they also tell a stranger the database product, file paths and disk sizes. The default is `show-details=never`, and the `prod` profile goes back to it. Then the body is just the status, and single components aren't reachable:

```text
$ curl -s localhost:8080/actuator/health
{"groups":["liveness","readiness"],"status":"UP"}
$ curl -s localhost:8080/actuator/health/db -o /dev/null -w '%{http_code}\n'
404
```

---

## Info: "which version is this?"

`/actuator/info` is empty until something contributes to it. The bookshelf uses three sources, none of which needs git:

| Source | How |
| --- | --- |
| `build` | the Boot plugin's `build-info` goal writes `META-INF/build-info.properties` during `mvn package` |
| `app` | `info.*` properties, copied when `management.info.env.enabled=true` |
| `java` | `management.info.java.enabled=true` |

```xml
<plugin>
    <groupId>org.springframework.boot</groupId> <artifactId>spring-boot-maven-plugin</artifactId>
    <executions><execution><goals><goal>build-info</goal></goals></execution></executions>
</plugin>
```

```properties
management.info.env.enabled=true
management.info.java.enabled=true
info.app.description=A small REST API for books
info.app.owner=Platform team
```

```text
$ curl -s localhost:8080/actuator/info
{"app":{"description":"A small REST API for books","owner":"Platform team"},"build":{"artifact":"bookshelf","name":"bookshelf","time":"1980-02-01T00:00:00Z","version":"0.0.1-SNAPSHOT","group":"com.example"},"java":{"jvm":{"name":"OpenJDK 64-Bit Server VM","vendor":"Eclipse Adoptium","version":"25.0.5.1+2-LTS"},"runtime":{"name":"OpenJDK Runtime Environment","version":"25.0.5.1+2-LTS"},"vendor":{"name":"Eclipse Adoptium","version":"Temurin-25.0.5.1+2"},"version":"25.0.5.1"}}
```

The odd build time is not a bug. Maven 3.10's built-in super POM sets `project.build.outputTimestamp` to `1980-02-01T00:00:00Z` (`mvn help:effective-pom -Dverbose` shows it, marked `super-pom`) for **reproducible builds**: the same sources give a byte-for-byte identical jar, so every timestamp in it, this one included, is fixed. The version is the useful part. (With a git repository, the `git-commit-id-maven-plugin` adds a `git` section with the commit id; the bookshelf leaves it out.)

---

## Metrics: "how is it doing?"

`/actuator/metrics` lists every meter Micrometer collects: about 70 names for the bookshelf (the exact number grows as meters appear, e.g. after the first request), from the JVM (`jvm.memory.used`, `jvm.gc.pause`, `jvm.threads.live`), the process, Tomcat, the HikariCP pool (`hikaricp.connections.active`), Spring Data (`spring.data.repository.invocations`) and every HTTP request (`http.server.requests`). One name gives its values, and `?tag=` filters them. After one `GET /books` and one `GET /books/99`:

```text
$ curl -s 'localhost:8080/actuator/metrics/http.server.requests?tag=uri:/books/%7Bid%7D'
{"availableTags":[{"tag":"exception","values":["none"]},{"tag":"method","values":["GET"]},{"tag":"error","values":["none"]},{"tag":"outcome","values":["CLIENT_ERROR"]},{"tag":"status","values":["404"]}],"baseUnit":"seconds","measurements":[{"statistic":"COUNT","value":1.0},{"statistic":"TOTAL_TIME","value":0.021768498},{"statistic":"MAX","value":0.021768498}],"name":"http.server.requests"}
```

(`%7Bid%7D` is `{id}`, URL-encoded.) The `uri` tag is the **route template**, `/books/{id}`, not `/books/99`: one time series per route, however many ids exist. Count, total time and maximum are enough to compute the average latency per endpoint.

The bookshelf adds one meter of its own, [`BookMetrics`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/src/main/java/com/example/bookshelf/metrics/BookMetrics.java). A **gauge** is a value that goes up and down; Micrometer calls the function each time the value is read:

```java
@Component
public class BookMetrics {

    public BookMetrics(MeterRegistry registry, BookRepository repository) {
        Gauge.builder("bookshelf.books", repository, BookRepository::count)
                .description("Number of books on the shelf")
                .register(registry);
    }
}
```

```text
$ curl -s localhost:8080/actuator/metrics/bookshelf.books
{"availableTags":[],"description":"Number of books on the shelf","measurements":[{"statistic":"VALUE","value":3.0}],"name":"bookshelf.books"}
```

After a `POST /books`, the same call said `"value":4.0`. The `MeterRegistry` is a bean that Boot creates; the gauge is the only new code. Counters and timers are in [exercise 3](#3-counters-timers-and-gauges-ex3-custom-metrics). In real systems a monitoring server such as Prometheus polls such numbers every few seconds and draws graphs; that needs one more dependency and is beyond this course.

---

## The executable jar, up close

[Lesson 36](36-what-spring-boot-is.md#the-executable-jar) showed the manifest: `Main-Class` is Boot's `JarLauncher`, `Start-Class` is ours. Here is the rest of the 56 MB file. `mvn package` first builds a normal jar (kept as `bookshelf-0.0.1-SNAPSHOT.jar.original`, 25 KB: only our classes), then the plugin's `repackage` goal builds the executable one around it (`Replacing main artifact ... with repackaged archive, adding nested dependencies in BOOT-INF/.`).

`unzip -l target/bookshelf-0.0.1-SNAPSHOT.jar` (241 entries) shows four areas:

```mermaid
flowchart TB
    subgraph JAR["bookshelf-0.0.1-SNAPSHOT.jar"]
        M["META-INF/<br/>MANIFEST.MF, build-info.properties,<br/>maven/.../pom.xml"]
        L["org/springframework/boot/loader/<br/>JarLauncher and friends (plain classes)"]
        C["BOOT-INF/classes/<br/>our .class files, application*.properties"]
        LIB["BOOT-INF/lib/<br/>78 library jars, stored as jars"]
        IDX["BOOT-INF/classpath.idx<br/>BOOT-INF/layers.idx"]
    end
```

The loader is the only part the JVM can use directly. A standard JVM cannot load classes from a jar *inside* a jar, so `JarLauncher` installs a class loader that can, using URLs like the one [exercise 4](#4-inside-the-jar-ex4-jar-layers) prints: `jar:nested:/.../ex4-jar-layers-0.0.1-SNAPSHOT.jar/!BOOT-INF/lib/spring-boot-4.2.0.jar!/`. To make that fast, the nested jars are **stored, not compressed**:

```text
$ unzip -v target/bookshelf-0.0.1-SNAPSHOT.jar | grep lib/h2-
 2693360  Stored  2693360   0% 1980-02-01 00:00 f48a07bb  BOOT-INF/lib/h2-2.5.252.jar
```

The largest of the 78 are `hibernate-core-7.4.15.Final.jar` (15 MB), `byte-buddy` (4.7 MB), `tomcat-embed-core` (3.7 MB) and `h2` (2.7 MB). `classpath.idx` lists the jars in classpath order, so the order is the same on every run.

### Layers

`layers.idx` sorts the content into four **layers**, ordered from "rarely changes" to "changes on every build":

```text
- "dependencies":
  - "BOOT-INF/lib/"
- "spring-boot-loader":
  - "org/"
- "snapshot-dependencies":
- "application":
  - "BOOT-INF/classes/"
  - "BOOT-INF/classpath.idx"
  - "BOOT-INF/layers.idx"
  - "META-INF/"
```

Why care? Fixing one line in `BookService` changes 25 KB of our classes, but a new fat jar is 56 MB again. Container images (lesson 46) are built in layers too, and a layer that didn't change isn't rebuilt, pushed or downloaded again. The jar carries a small tool for this, `spring-boot-jarmode-tools` (added by the plugin to `BOOT-INF/lib/`):

```text
$ java -Djarmode=tools -jar target/bookshelf-0.0.1-SNAPSHOT.jar list-layers
dependencies
spring-boot-loader
snapshot-dependencies
application
```

Its other commands are `extract` and `sbom` (prints the jar's software bill of materials, a list of everything inside).

```mermaid
flowchart LR
    FAT["fat jar, 56 MB"] -- "extract --layers --launcher" --> D1["dependencies/<br/>library jars"]
    FAT --> D2["spring-boot-loader/<br/>JarLauncher"]
    FAT --> D3["snapshot-dependencies/<br/>(empty here)"]
    FAT --> D4["application/<br/>our classes, KBs"]
    D1 -. "same on most builds" .-> IMG["4 image layers:<br/>only application/ changes<br/>when our code changes"]
    D4 -.-> IMG
```

---

## Running in production: the `prod` profile and environment variables

The jar is the same everywhere; **configuration** changes per environment (lesson 39). The bookshelf's [`application-prod.properties`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/src/main/resources/application-prod.properties) now holds the production defaults:

```properties
bookshelf.welcome-message=Welcome to the bookshelf.
bookshelf.seed-data=false
spring.main.banner-mode=off

spring.jpa.show-sql=false
logging.structured.format.console=ecs
management.endpoints.web.exposure.include=health,info
management.endpoint.health.show-details=never
spring.lifecycle.timeout-per-shutdown-phase=20s
```

No metrics and no health details for anonymous callers, JSON logs (next section), and a shutdown limit (after that). Anything that differs per machine (a port, a database URL, a password) does **not** go into the file; it comes from the environment, through relaxed binding (`server.port` becomes `SERVER_PORT`). Boot's own settings bind exactly like `bookshelf.*`:

```bash
SPRING_PROFILES_ACTIVE=prod SERVER_PORT=9090 MANAGEMENT_ENDPOINT_HEALTH_SHOWDETAILS=always \
  java -jar target/bookshelf-0.0.1-SNAPSHOT.jar
```

```text
$ curl -s localhost:9090/actuator/health/db
{"details":{"database":"H2","validationQuery":"isValid()"},"status":"UP"}
$ curl -s localhost:9090/books
[]
```

Port 9090, health details switched back on for one run (say, while debugging), and the empty catalog of `prod`. Lesson 46 sets the database connection the same way, with `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` pointing at PostgreSQL, without changing the jar.

---

## Structured logging: one JSON object per line

A log collector (Elasticsearch, Loki, a cloud console) receives the lines from many instances. Lesson 30's pattern lines are made for eyes; to filter by level, logger or order id, a program would have to parse them. Since Boot 3.4, one property switches the console to **structured logging**, one JSON object per event:

```properties
logging.structured.format.console=ecs
```

Three formats are built in: `ecs` (Elastic Common Schema), `logstash` and `gelf` (Graylog). With the `prod` profile, one line of the bookshelf's log:

```text
{"@timestamp":"2026-12-15T02:29:58.833149826Z","log":{"level":"INFO","logger":"com.example.bookshelf.service.ConsoleNotifier"},"process":{"pid":102251,"thread":{"name":"http-nio-8080-exec-6"}},"service":{"name":"bookshelf","version":"0.0.1-SNAPSHOT"},"message":"[notify] added #4 Refactoring","ecs":{"version":"8.11"}}
```

The timestamp is in UTC (`Z`), `service.name` comes from `spring.application.name`, `service.version` from the jar. MDC values and SLF4J key-value pairs ([lesson 30](../part-2-ecosystem/30-logging-with-slf4j-and-logback.md)) become fields of their own ([exercise 6](#6-structured-logging-formats-ex6-structured-logging)).

JSON logs only work if **every** line is JSON. Three classes in the bookshelf wrote around the logger, with `System.out.println`: `StartupReport` and the two notifiers (`[notify] ...` above is now a log call). They use SLF4J now, and `StartupReport`'s bean list became `DEBUG`, so it only shows with the `dev` profile. Likewise, `spring.jpa.show-sql=true` prints `Hibernate: select ...` straight to standard output, so `prod` turns it off. Afterwards, every line of a prod run parsed as JSON: `jq -r .message` on the 33-line log file printed every message, including the active profile and `Exposing 2 endpoints beneath base path '/actuator'`.

---

## Graceful shutdown

To deploy a new version, the old process is stopped, usually with the signal **SIGTERM** (what `kill` sends; `docker stop` sends it too). A request that is running at that moment should still get its answer. Boot does this by default in 4.2 (`server.shutdown=graceful`): the JVM's shutdown hook (lesson 37's `@PreDestroy` runs from it) first tells Tomcat to stop accepting connections and wait for the active requests:

```mermaid
sequenceDiagram
    participant K as kill -TERM
    participant T as Tomcat
    participant R as request in flight
    participant S as Spring context
    K->>T: shutdown hook starts
    T->>T: stop accepting connections
    Note over T: new requests are refused
    R->>T: response finished
    T->>S: Graceful shutdown complete
    S->>S: @PreDestroy, close JPA and the pool
```

The bookshelf's log shows these steps at every stop (see the full example below). The wait has a limit, `spring.lifecycle.timeout-per-shutdown-phase` (default 30 s; `prod` sets 20 s). Whoever sends SIGTERM also waits only so long before sending SIGKILL, which can't be handled (Docker waits 10 s by default), so the app's limit should be the shorter one. [Exercise 5](#5-graceful-shutdown-ex5-graceful-shutdown) stops an app during a 3-second request, then with a limit too short, then with `server.shutdown=immediate`.

---

## Full example: the production-ready bookshelf

[`bookshelf/`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/) starts as a copy of lesson 44's project.

| File | Change |
| --- | --- |
| [`pom.xml`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/pom.xml) | `+ spring-boot-starter-actuator`; `build-info` goal |
| [`application.properties`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/src/main/resources/application.properties) | exposure `health,info,metrics`, health details, `info.*` |
| [`application-prod.properties`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/src/main/resources/application-prod.properties) | the production settings shown above |
| [`metrics/BookMetrics`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/src/main/java/com/example/bookshelf/metrics/BookMetrics.java) | **new**: the `bookshelf.books` gauge |
| [`StartupReport`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/src/main/java/com/example/bookshelf/StartupReport.java), [`ConsoleNotifier`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/src/main/java/com/example/bookshelf/service/ConsoleNotifier.java), [`EmailNotifier`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/src/main/java/com/example/bookshelf/service/EmailNotifier.java) | SLF4J instead of `System.out` |
| [`BookApiEndToEndTest`](../../code/part-3-spring-boot/45-getting-ready-for-production/bookshelf/src/test/java/com/example/bookshelf/BookApiEndToEndTest.java) | **new test**: health `UP` with `db` `UP`, `build.artifact` in info, `bookshelf.books` exists, `env` is a 404 |

```bash
cd code/part-3-spring-boot/45-getting-ready-for-production/bookshelf
mvn -q package
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar                              # laptop
SPRING_PROFILES_ACTIVE=prod java -jar target/bookshelf-0.0.1-SNAPSHOT.jar  # production settings
```

`mvn package` now runs 15 tests (`Tests run: 15, Failures: 0, Errors: 0, Skipped: 0`). A run with `SPRING_PROFILES_ACTIVE=prod BOOKSHELF_SEEDDATA=true`:

```text
$ curl -s localhost:8080/actuator/metrics
{"detail":"No static resource actuator/metrics.","status":404,"title":"Not Found"}
$ curl -s localhost:8080/books/1
{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}
$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Refactoring","author":"Martin Fowler","year":2018}'
{"id":4,"title":"Refactoring","author":"Martin Fowler","year":2018}
```

Its log, 34 JSON lines, reduced with `jq -c '[.log.level, .log.logger, .message]'` to the lines from our code and the shutdown:

```text
["INFO","com.example.bookshelf.BookSeeder","seeded 3 books"]
["INFO","com.example.bookshelf.StartupReport","active profiles: [prod]"]
["INFO","com.example.bookshelf.StartupReport","settings: BookshelfProperties[welcomeMessage=Welcome to the bookshelf., maxLimit=20, seedData=true]"]
["INFO","com.example.bookshelf.service.EmailNotifier","[email to librarian@example.com] bookshelf started with 3 books"]
...
["INFO","com.example.bookshelf.service.ConsoleNotifier","[notify] added #4 Refactoring"]
["INFO","org.springframework.boot.tomcat.GracefulShutdown","Commencing graceful shutdown. Waiting for active requests to complete"]
["INFO","org.springframework.boot.tomcat.GracefulShutdown","Graceful shutdown complete"]
["INFO","org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean","Closing JPA EntityManagerFactory for persistence unit 'default'"]
["INFO","com.zaxxer.hikari.HikariDataSource","HikariPool-1 - Shutdown initiated..."]
["INFO","com.zaxxer.hikari.HikariDataSource","HikariPool-1 - Shutdown completed."]
```

The environment variable won over the `prod` file (`seedData=true`), as in lesson 39. The `metrics` endpoint, exposed on a laptop, is gone in `prod`; `health` stays, as status only, which is exactly what a container healthcheck in lesson 46 will call.

---

## Exercises

Each exercise is its own small Spring Boot 4.2.0 project in [`code/part-3-spring-boot/45-getting-ready-for-production/`](../../code/part-3-spring-boot/45-getting-ready-for-production/), package `com.example.ops`. Exercises 1, 2, 3 and 5 are web apps on port 8080 (and 8081), stopped with `kill` after the `curl` calls; 4 and 6 have no web server. In the captures, the `[200]` after a response is its HTTP status, printed by curl's `-w '  [%{http_code}]\n'` (left out of the commands shown).

```bash
cd code/part-3-spring-boot/45-getting-ready-for-production/ex1-health-indicator
mvn -q package
java -jar target/ex1-health-indicator-0.0.1-SNAPSHOT.jar
# ...the same in ex2-exposure, ex3-custom-metrics, ex4-jar-layers, ex5-graceful-shutdown, ex6-structured-logging
```

### 1. A custom health indicator: [`ex1-health-indicator/`](../../code/part-3-spring-boot/45-getting-ready-for-production/ex1-health-indicator/)

`WarehouseHealthIndicator` implements `HealthIndicator` (package `org.springframework.boot.health.contributor` in Boot 4) and reports `Health.up()` or `Health.down()` for a fake remote warehouse, which `POST /warehouse/down` and `/warehouse/up` switch off and on. The readiness group includes it: `management.endpoint.health.group.readiness.include=readinessState,warehouse`.

```text
$ curl -s localhost:8080/actuator/health/readiness
{"components":{"readinessState":{"status":"UP"},"warehouse":{"details":{"url":"http://warehouse.internal"},"status":"UP"}},"status":"UP"}  [200]
$ curl -s -X POST localhost:8080/warehouse/down
warehouse is now unreachable  [200]
$ curl -s localhost:8080/actuator/health/warehouse
{"details":{"error":"connection refused"},"status":"DOWN"}  [503]
$ curl -s localhost:8080/actuator/health/liveness
{"status":"UP"}  [200]
$ curl -s localhost:8080/actuator/health/readiness
{"components":{"readinessState":{"status":"UP"},"warehouse":{"details":{"error":"connection refused"},"status":"DOWN"}},"status":"DOWN"}  [503]
$ curl -s -X POST localhost:8080/warehouse/up
warehouse is reachable again  [200]
$ curl -s localhost:8080/actuator/health/readiness
{"components":{"readinessState":{"status":"UP"},"warehouse":{"details":{"url":"http://warehouse.internal"},"status":"UP"}},"status":"UP"}  [200]
```

The bean `warehouseHealthIndicator` became the component `warehouse`. One `DOWN` turned the overall health and readiness into `503`, while liveness stayed `200`: stop sending traffic, but don't restart.

### 2. What is exposed, and where: [`ex2-exposure/`](../../code/part-3-spring-boot/45-getting-ready-for-production/ex2-exposure/)

The same app (one `/hello` endpoint, a made-up `app.api-key=s3cr3t-value`) started four times with different arguments. With no arguments, only `health` is exposed, as in the bookshelf. With `--management.endpoints.web.exposure.include=*` the log says `Exposing 12 endpoints beneath base path '/actuator'`:

```text
$ curl -s localhost:8080/actuator | jq -r '._links | keys[]' | tr '\n' ' '
beans conditions configprops configprops-prefix env env-toMatch health health-path info loggers loggers-name mappings metrics metrics-requiredMetricName sbom sbom-id scheduledtasks self threaddump
$ curl -s localhost:8080/actuator/env/app.api-key
{"activeProfiles":[],"defaultProfiles":["default"],"property":{"source":"Config resource 'class path resource [application.properties]' via location 'optional:classpath:/'","value":"******"},...}  [200]
$ curl -s -X POST localhost:8080/actuator/shutdown
{"timestamp":"2026-12-15T02:33:41.221Z","status":404,"error":"Not Found","path":"/actuator/shutdown"}  [404]
```

`env` masks values by default (`******`), but still shows every property name and where it came from. `shutdown` and `heapdump` are missing even with `*`, because their access is `none` by default. A third run turned both on (`--management.endpoint.heapdump.access=read-only --management.endpoint.shutdown.access=unrestricted`): `/actuator/heapdump` downloaded a 33 MB memory dump, and one unauthenticated `POST` stopped the app:

```text
$ curl -s -X POST localhost:8080/actuator/shutdown
{"message":"Shutting down, bye..."}  [200]
```

The last run used `--management.server.port=8081`: the app on 8080, Actuator on its own Tomcat on 8081, each a 404 on the other:

```text
$ curl -s localhost:8080/hello
hello  [200]
$ curl -s localhost:8080/actuator/health
{"timestamp":"2026-12-15T02:33:45.202Z","status":404,"error":"Not Found","path":"/actuator/health"}  [404]
$ curl -s localhost:8081/actuator/health
{"groups":["liveness","readiness"],"status":"UP"}  [200]
$ curl -s localhost:8081/hello
{"timestamp":"2026-12-15T02:33:45.231Z","status":404,"error":"Not Found","path":"/hello"}  [404]
```

A firewall or container network can then open 8080 to the world and keep 8081 internal.

### 3. Counters, timers and gauges: [`ex3-custom-metrics/`](../../code/part-3-spring-boot/45-getting-ready-for-production/ex3-custom-metrics/)

`OrderService` registers the three basic Micrometer meters: a **counter** `shop.orders` with an `item` tag, a **timer** `shop.packing` around some pretend work (10 ms per letter of the item name), and a **gauge** `shop.orders.waiting` on a queue. Three orders and one shipment later:

```text
$ curl -s localhost:8080/actuator/metrics/shop.orders
{"availableTags":[{"tag":"item","values":["pen","book"]}],"measurements":[{"statistic":"COUNT","value":3.0}],"name":"shop.orders"}  [200]
$ curl -s 'localhost:8080/actuator/metrics/shop.orders?tag=item:book'
{"availableTags":[],"measurements":[{"statistic":"COUNT","value":2.0}],"name":"shop.orders"}  [200]
$ curl -s localhost:8080/actuator/metrics/shop.packing
{"availableTags":[],"baseUnit":"seconds","description":"Time to pack an order","measurements":[{"statistic":"COUNT","value":3.0},{"statistic":"TOTAL_TIME","value":0.110434459},{"statistic":"MAX","value":0.040160195}],"name":"shop.packing"}  [200]
$ curl -s localhost:8080/actuator/metrics/shop.orders.waiting
{"availableTags":[],"measurements":[{"statistic":"VALUE","value":2.0}],"name":"shop.orders.waiting"}  [200]
```

Without a tag filter, the counter sums all its tag values (3); `item:book` narrows it to 2. The timer counted three calls, about 110 ms in total, the slowest 40 ms ("book"). The gauge is a current value: 3 orders in, 1 shipped, 2 waiting.

### 4. Inside the jar: [`ex4-jar-layers/`](../../code/part-3-spring-boot/45-getting-ready-for-production/ex4-jar-layers/)

A non-web app (`spring-boot-starter` only) that prints where the JVM loaded two classes from. As a fat jar, from nested jars:

```text
$ java -jar target/ex4-jar-layers-0.0.1-SNAPSHOT.jar
our class:    jar:nested:/home/venix/.../ex4-jar-layers/target/ex4-jar-layers-0.0.1-SNAPSHOT.jar/!BOOT-INF/classes/!/
Spring class: jar:nested:/home/venix/.../ex4-jar-layers/target/ex4-jar-layers-0.0.1-SNAPSHOT.jar/!BOOT-INF/lib/spring-boot-4.2.0.jar!/
launched by:  target/ex4-jar-layers-0.0.1-SNAPSHOT.jar
```

`extract` (run inside `target/`) unpacks it into a plain jar plus a `lib/` folder with the 20 library jars; the plain jar's manifest names `com.example.ops.WhereAmIApp` as `Main-Class` and lists `lib/...` in `Class-Path`, so no Boot loader is involved:

```text
$ java -Djarmode=tools -jar ex4-jar-layers-0.0.1-SNAPSHOT.jar extract --destination app
$ java -jar app/ex4-jar-layers-0.0.1-SNAPSHOT.jar
our class:    file:/home/venix/.../ex4-jar-layers/target/app/ex4-jar-layers-0.0.1-SNAPSHOT.jar
Spring class: file:/home/venix/.../ex4-jar-layers/target/app/lib/spring-boot-4.2.0.jar
launched by:  app/ex4-jar-layers-0.0.1-SNAPSHOT.jar
$ java -Djarmode=tools -jar ex4-jar-layers-0.0.1-SNAPSHOT.jar extract --layers --launcher --destination layered
$ for l in layered/*; do echo "$l: $(find $l -type f | wc -l) files, $(du -sh $l | cut -f1)"; done
layered/application: 8 files, 76K
layered/dependencies: 20 files, 8.7M
layered/snapshot-dependencies: 0 files, 4.0K
layered/spring-boot-loader: 103 files, 700K
```

(`...` shortens the paths.) With `--layers`, each layer gets its own folder: 8.7 MB of libraries that rarely change, and 76 KB of our application. Lesson 46 copies such folders into an image one by one.

### 5. Graceful shutdown: [`ex5-graceful-shutdown/`](../../code/part-3-spring-boot/45-getting-ready-for-production/ex5-graceful-shutdown/)

`GET /slow?seconds=3` sleeps before answering. A script starts that request, sends `kill -TERM` one second later, then tries a new request half a second after that:

```text
kill -TERM (after 1 s)
$ curl -s 'localhost:8080/slow?seconds=0'   (new request during shutdown)
(curl exit code 7)
$ curl -s 'localhost:8080/slow?seconds=3'   (started before the kill)
done after 3 s
  [200]
```

```text
...18:35:26.165 ... [nio-8080-exec-2] com.example.ops.ShutdownApp              : request started, working 3 s
...18:35:27.166 ... [ionShutdownHook] o.s.boot.tomcat.GracefulShutdown         : Commencing graceful shutdown. Waiting for active requests to complete
...18:35:29.165 ... [nio-8080-exec-2] com.example.ops.ShutdownApp              : request finished
...18:35:29.179 ... [tomcat-shutdown] o.s.boot.tomcat.GracefulShutdown         : Graceful shutdown complete
...18:35:29.182 ... [ionShutdownHook] com.example.ops.ShutdownApp              : @PreDestroy: closing resources
```

The running request got its `200`; the new one couldn't even connect (curl's exit code 7). With `--spring.lifecycle.timeout-per-shutdown-phase=2s` and a 5-second request, the wait ran out:

```text
... INFO ... o.s.c.support.DefaultLifecycleProcessor  : Shutdown phase 2147482623 ends with 1 bean still running after timeout of 2000ms: [webServerGracefulShutdown]
... INFO ... o.s.boot.tomcat.GracefulShutdown         : Graceful shutdown aborted with one or more requests still active
```

and curl got no answer at all (exit code 52, "empty reply from server"). With `--server.shutdown=immediate`, the 3-second request ended the same way, without any `GracefulShutdown` lines. In both cases `@PreDestroy` still ran.

### 6. Structured logging formats: [`ex6-structured-logging/`](../../code/part-3-spring-boot/45-getting-ready-for-production/ex6-structured-logging/)

A `CommandLineRunner` logs three events: `order received` with an MDC value `orderId`, `order shipped` with fluent-API key-values `orderId` and `items`, and a `WARN` with a `NumberFormatException`. Run plain, then with `--logging.structured.format.console=ecs`, `logstash` and `gelf`. The `order shipped` line in each (the plain one trimmed at the front):

```text
... INFO 105745 --- [ex6-structured-logging] [           main] com.example.ops.LoggingApp               : order shipped
{"@timestamp":"2026-12-15T02:36:11.458976002Z","log":{"level":"INFO","logger":"com.example.ops.LoggingApp"},"process":{"pid":105797,"thread":{"name":"main"}},"service":{"name":"ex6-structured-logging","version":"0.0.1-SNAPSHOT"},"message":"order shipped","orderId":"A-1001","items":3,"ecs":{"version":"8.11"}}
{"@timestamp":"2026-12-14T18:36:13.702412946-08:00","@version":"1","message":"order shipped","logger_name":"com.example.ops.LoggingApp","thread_name":"main","level":"INFO","level_value":20000,"orderId":"A-1001","items":3}
{"version":"1.1","short_message":"order shipped","timestamp":1797302175.815,"level":6,"_level_name":"INFO","_process_pid":105743,"_process_thread_name":"main","host":"ex6-structured-logging","_service_version":"0.0.1-SNAPSHOT","_log_logger":"com.example.ops.LoggingApp","_orderId":"A-1001","_items":3}
```

The plain pattern drops the key-values (lesson 30 needed `%kvp` for them); every JSON format keeps them as fields, and `"items":3` stays a number. Each format names the same facts differently (`log.level`, `level`, `_level_name`), which is why you pick the one your log collector expects. The `WARN` event became a single line too: in ECS the exception went into `"error":{"type":"java.lang.NumberFormatException","message":"For input string: \"three\"","stack_trace":"java.lang.NumberFormatException: ...\n\tat ..."}`, with the line breaks escaped as `\n`, so a collector can no longer split one stack trace into a separate event per line.

## Recap

- **Actuator** (`spring-boot-starter-actuator`) adds endpoints under `/actuator`. Over HTTP only `health` is exposed by default; list what you need in `management.endpoints.web.exposure.include`, never `*` on a server. `shutdown` and `heapdump` have access `none` by default. `management.server.port` moves Actuator to its own port.
- **Health** combines indicators (`db`, `diskSpace`, `ping`, your own `HealthIndicator`s) into one status: `UP` is HTTP 200, `DOWN` is 503. **Liveness** and **readiness** groups exist by default; keep external dependencies out of liveness. Show details on a laptop, not to strangers (`show-details=never`, the default).
- **Info** shows what you feed it: `build-info` from the Boot plugin, `info.*` properties (with `management.info.env.enabled`), Java facts. Maven's reproducible-build timestamp makes the build time `1980-02-01`.
- **Metrics** come from **Micrometer**: JVM, Tomcat, HikariCP, `http.server.requests` per route template, plus your own counters, timers and gauges registered in the `MeterRegistry`.
- The **executable jar**: Boot's loader classes, `BOOT-INF/classes`, uncompressed nested jars in `BOOT-INF/lib`, and `classpath.idx`/`layers.idx`. `java -Djarmode=tools -jar app.jar extract [--layers --launcher]` unpacks it into plain jars or into layers that change at different speeds.
- **Production config**: one jar; a `prod` profile for production defaults; per-machine values (ports, URLs, passwords) from environment variables such as `SERVER_PORT` or `SPRING_DATASOURCE_URL`.
- **Structured logging**: `logging.structured.format.console=ecs` (or `logstash`, `gelf`) writes one JSON object per line, with MDC and key-value pairs as fields. Only works if nothing bypasses the logger: no `System.out`, no `show-sql`.
- **Graceful shutdown** is on by default: on SIGTERM, Tomcat stops accepting connections, finishes running requests for up to `spring.lifecycle.timeout-per-shutdown-phase`, then the context closes (`@PreDestroy`, JPA, the pool).

---

<!-- nav -->
[← 44 — Testing Spring Boot apps](44-testing-spring-boot-apps.md) · [📋 Roadmap](../ROADMAP.md) · [46 — Deploying with Docker (Dockerfile, Compose & PostgreSQL) →](46-deploying-with-docker.md)
<!-- /nav -->
