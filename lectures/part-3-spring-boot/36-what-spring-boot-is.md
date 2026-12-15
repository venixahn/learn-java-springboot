# 36 — What Spring & Spring Boot are

<!-- nav -->
[← 35 — The MVC pattern (by hand)](35-the-mvc-pattern.md) · [📋 Roadmap](../ROADMAP.md) · [37 — The Spring container: beans & dependency injection →](37-the-spring-container-and-beans.md)
<!-- /nav -->

> **Goal:** Know what the Spring Framework, its container and its ecosystem are, what Spring Boot adds on top (starters, auto-configuration, an embedded server, sensible defaults, an executable jar), and create the `bookshelf` app with the real Spring Initializr.

## Where we are

Lessons 33–35 built a small web app by hand, and every piece of plumbing was ours to write:

- [33](33-a-web-server-in-plain-java.md): start an `HttpServer`, route by method and path, write status codes, headers and JSON strings by hand.
- [34](34-ioc-and-dependency-injection.md): stop calling `new` inside classes, inject dependencies through constructors, and let a toy container create and wire the objects.
- [35](35-the-mvc-pattern.md): one front controller that dispatches each request to a controller method, with a model and views.

None of that was about books. It is the same plumbing every web application needs. **Spring** is a framework that already contains all of it, used and tested in a great many real applications, and **Spring Boot** is the tool that sets it up for you.

```mermaid
flowchart LR
    subgraph HAND["built by hand (33-35)"]
        H1["HttpServer.create(...)<br/>lesson 33"]
        H2["toy DI container<br/>lesson 34"]
        H3["front controller<br/>and route table<br/>lesson 35"]
        H4["hand-built JSON strings<br/>lesson 33"]
    end
    subgraph SPRING["provided by Spring and Boot"]
        S1["embedded Tomcat"]
        S2["ApplicationContext"]
        S3["DispatcherServlet"]
        S4["Jackson"]
    end
    H1 --> S1
    H2 --> S2
    H3 --> S3
    H4 --> S4
```

---

## Spring: a framework, a container, an ecosystem

The word "Spring" is used for three related things:

| Name | What it is |
| --- | --- |
| **Spring Framework** | The core library. This lesson uses **7.1.0**, the version Boot 4.2.0 brings in. |
| **The Spring container** | The heart of the framework: an `ApplicationContext` that creates objects (**beans**), injects their dependencies and manages their life cycle. It is lesson 34's toy container, grown up. |
| **The Spring ecosystem** | Projects built on the framework: Spring Boot, Spring Data (databases), Spring Security, Spring Cloud, and more. |

The framework itself is a set of modules: `spring-core` and `spring-beans` (the container's foundations), `spring-context` (the `ApplicationContext`), `spring-web` and `spring-webmvc` (HTTP and the MVC front controller), `spring-jdbc`, `spring-tx` and others. An application picks the modules it needs.

Before Boot, a Spring application usually chose compatible versions of each module and library itself, wrote configuration for the web layer, JSON and so on, and was deployed as a `.war` file into a separately installed server such as Tomcat.

## Spring Boot: what it adds

**Spring Boot** does not replace the framework. It is a layer on top that makes the common decisions for you, so a working application needs almost no setup:

| Feature | What it means |
| --- | --- |
| **Starters** | One dependency per feature (`spring-boot-starter-webmvc` for a web app) that pulls in a tested set of libraries. |
| **Dependency management** | One Boot version fixes the versions of hundreds of libraries, so the pom lists them without `<version>`. |
| **Auto-configuration** | At startup Boot looks at what is on the classpath and creates the beans you would otherwise configure by hand: Tomcat is there, so start a web server; Jackson is there, so turn objects into JSON. |
| **Embedded server** | Tomcat runs *inside* your application. There is nothing to install and nothing to deploy to. |
| **Opinionated defaults** | Port 8080, Logback logging to the console, JSON error responses, and so on. Defaults can be changed, most of them with one line in `application.properties`. |
| **Executable jar** | `mvn package` builds one jar containing your code and every library it needs. `java -jar` runs it. |

```mermaid
flowchart TB
    APP["your code<br/>controllers, services, models"]
    BOOT["Spring Boot<br/>starters, auto-configuration,<br/>defaults, executable jar"]
    FW["Spring Framework<br/>container, Spring MVC, ..."]
    LIBS["third-party libraries<br/>Tomcat, Jackson, Logback, ..."]
    JVM["JDK 25"]
    APP --> BOOT
    BOOT --> FW
    BOOT --> LIBS
    FW --> JVM
    LIBS --> JVM
```

---

## Generating the project with Spring Initializr

**Spring Initializr** at <https://start.spring.io> is the official project generator. The website is a form, but the same service answers plain HTTP requests, so `curl` (lesson 32) can call it directly. This is the exact request that created `bookshelf/`:

```bash
curl -s https://start.spring.io/starter.zip \
  -d type=maven-project -d language=java -d bootVersion=4.2.0 \
  -d baseDir=bookshelf -d groupId=com.example -d artifactId=bookshelf \
  -d name=bookshelf -d packageName=com.example.bookshelf \
  -d javaVersion=25 -d dependencies=web -o bookshelf.zip
```

`dependencies=web` is the Initializr id of "Spring Web" (its description: "Build web, including RESTful, applications using Spring MVC. Uses Apache Tomcat as the default embedded container."). On the day of the capture, Initializr offered Boot 4.2.0 as its default and Java 17, 21, 25 and 27.

`unzip -l bookshelf.zip` lists what came back (trimmed: `...` replaces the plain directory entries):

```text
Archive:  bookshelf.zip
  Length      Date    Time    Name
---------  ---------- -----   ----
        0  2026-12-14 16:58   bookshelf/
    11790  2026-12-14 16:58   bookshelf/mvnw
     1369  2026-12-14 16:58   bookshelf/pom.xml
...
      168  2026-12-14 16:58   bookshelf/.mvn/wrapper/maven-wrapper.properties
       38  2026-12-14 16:58   bookshelf/.gitattributes
...
      320  2026-12-14 16:58   bookshelf/src/main/java/com/example/bookshelf/BookshelfApplication.java
...
        0  2026-12-14 16:58   bookshelf/src/main/resources/templates/
       34  2026-12-14 16:58   bookshelf/src/main/resources/application.properties
        0  2026-12-14 16:58   bookshelf/src/main/resources/static/
...
      216  2026-12-14 16:58   bookshelf/src/test/java/com/example/bookshelf/BookshelfApplicationTests.java
     1243  2026-12-14 16:58   bookshelf/HELP.md
      394  2026-12-14 16:58   bookshelf/.gitignore
     8292  2026-12-14 16:58   bookshelf/mvnw.cmd
---------                     -------
    23864                     27 files
```

| File | Purpose |
| --- | --- |
| `pom.xml` | The Maven build (next section). |
| `BookshelfApplication.java` | The class with `main`. |
| `application.properties` | Settings. It holds one line: `spring.application.name=bookshelf`. |
| `BookshelfApplicationTests.java` | A test that only checks that the application starts (testing is lesson 44). |
| `mvnw`, `mvnw.cmd`, `.mvn/wrapper/` | The **Maven Wrapper**: a script that downloads the Maven version named in `maven-wrapper.properties` (3.10.2 here) on first use. A machine without Maven can build the project with `./mvnw package`. |
| `.gitattributes` | Keeps `mvnw` with Unix line endings and `mvnw.cmd` with Windows ones. |
| `static/`, `templates/`, `HELP.md`, `.gitignore` | Empty web folders, links to docs, ignore rules. Not kept here: the folders are unused (git does not store empty folders) and the repository already ignores `target/`. |

On this machine Maven 3.10.2 is installed too, so both commands print the same version (`./mvnw -v` starts with `Apache Maven 3.10.2 (61b8bc355f4c4325463c22aa9afe4e7811a290f8)`). The notes use `mvn`; `./mvnw` works the same way.

---

## The pom.xml

The generated [`pom.xml`](../../code/part-3-spring-boot/36-what-spring-boot-is/bookshelf/pom.xml), without the XML header and the empty `<description/>`, `<url/>`, `<licenses>`, `<developers>` and `<scm>` placeholders:

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.2.0</version>
    <relativePath/> <!-- lookup parent from repository -->
</parent>
<groupId>com.example</groupId>
<artifactId>bookshelf</artifactId>
<version>0.0.1-SNAPSHOT</version>
<name>bookshelf</name>
<properties>
    <java.version>25</java.version>
</properties>
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-webmvc</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-webmvc-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
<build>
    <plugins>
        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
        </plugin>
    </plugins>
</build>
```

Three things are new compared with the poms of lessons 27–31.

**1. The parent.** A pom can inherit from a parent pom (lesson 28 showed the built-in super-POM). `spring-boot-starter-parent` sets defaults: `maven.compiler.release` comes from `java.version`, the source encoding is UTF-8, and its plugin management configures the Boot plugin. It inherits in turn from `spring-boot-dependencies`, which is a **BOM** (bill of materials): a `<dependencyManagement>` section that fixes a version for every library Boot supports.

```mermaid
flowchart BT
    YOURS["bookshelf/pom.xml<br/>java.version 25, starters"]
    SP["spring-boot-starter-parent 4.2.0<br/>compiler release, encoding,<br/>plugin configuration"]
    DEP["spring-boot-dependencies 4.2.0<br/>versions: Spring 7.1.0, Tomcat 11.0.27,<br/>Jackson 3.1.8, Logback 1.6.6, ..."]
    YOURS -- "inherits" --> SP
    SP -- "inherits" --> DEP
```

That is why **neither dependency has a `<version>`**: the parent manages it. Everything Boot manages is listed without a version in this course; anything the parent does not manage (exercise 5's whole pom, for example) is pinned explicitly, as in Part 2. Upgrading Boot means changing one number, and the whole set moves together to versions tested with each other.

**2. Starters.** A starter is a jar with almost no code whose job is its dependency list. In Boot 4 the Spring Web starter is `spring-boot-starter-webmvc`. Older tutorials use `spring-boot-starter-web`; it still exists in 4.2.0, but its description says "deprecated in favor of spring-boot-starter-webmvc". The direct children of the webmvc starter, from `mvn dependency:tree` (trimmed to the first level):

```text
[INFO] \- org.springframework.boot:spring-boot-starter-webmvc:jar:4.2.0:compile
[INFO]    +- org.springframework.boot:spring-boot-starter:jar:4.2.0:compile
...
[INFO]    +- org.springframework.boot:spring-boot-starter-jackson:jar:4.2.0:compile
...
[INFO]    +- org.springframework.boot:spring-boot-starter-tomcat:jar:4.2.0:compile
...
[INFO]    +- org.springframework.boot:spring-boot-http-converter:jar:4.2.0:compile
...
[INFO]    \- org.springframework.boot:spring-boot-webmvc:jar:4.2.0:compile
...
```

`spring-boot-starter` is the base of every starter (Boot itself, auto-configuration, Logback logging, YAML support); then come JSON (Jackson 3), the embedded Tomcat, and Spring MVC. The executable jar built below carries 34 library jars.

**3. The Boot plugin.** `spring-boot-maven-plugin` repackages the normal jar into an executable one, and adds goals such as `mvn spring-boot:run`.

---

## The application class

[`BookshelfApplication.java`](../../code/part-3-spring-boot/36-what-spring-boot-is/bookshelf/src/main/java/com/example/bookshelf/BookshelfApplication.java), exactly as generated:

```java
package com.example.bookshelf;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BookshelfApplication {

	public static void main(String[] args) {
		SpringApplication.run(BookshelfApplication.class, args);
	}

}
```

An ordinary `main` hands control to `SpringApplication.run`. `@SpringBootApplication` is a composed annotation (lesson 19). Its declaration is annotated with three others:

| Annotation | Meaning |
| --- | --- |
| `@SpringBootConfiguration` | This class is a source of configuration for the container. |
| `@EnableAutoConfiguration` | Switch on auto-configuration. |
| `@ComponentScan` | Find annotated classes (such as `@RestController`) in this package and its sub-packages, and turn them into beans. |

That last row is why the application class sits in the top package `com.example.bookshelf`: every class the app adds later lives in that package or below it, so the scan finds it. Lesson 34's toy container also kept only classes with its own `@Component`, but it was handed the candidate classes in a list; Spring finds them by scanning packages.

```mermaid
flowchart TB
    M["main calls<br/>SpringApplication.run(...)"] --> E["read application.properties,<br/>print the banner"]
    E --> C["create the ApplicationContext"]
    C --> S["component scan:<br/>your classes become beans"]
    S --> A["auto-configuration:<br/>beans for what is on the classpath"]
    A --> T["start embedded Tomcat on 8080"]
    T --> R["log #quot;Started ...#quot;<br/>and wait for requests"]
```

## A tiny endpoint

Initializr gives an application with no endpoints. One small class, [`HelloController.java`](../../code/part-3-spring-boot/36-what-spring-boot-is/bookshelf/src/main/java/com/example/bookshelf/HelloController.java), makes it answer something:

```java
@RestController
public class HelloController {

	@GetMapping("/hello")
	public String hello() {
		return "Hello from bookshelf!";
	}

}
```

`@RestController` marks a class whose method return values *are* the response body, and `@GetMapping("/hello")` routes `GET /hello` to the method. Compare that with lesson 33's handler: no context registration, no method check, no `sendResponseHeaders`, no byte counting. Lesson 38 explains these annotations properly and replaces `/hello` with the `/books` API.

---

## Building and running bookshelf

```bash
cd code/part-3-spring-boot/36-what-spring-boot-is/bookshelf
mvn -q package
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar
```

`mvn -q package` also runs the generated test, which starts the whole application once, so its banner and a few log lines appear during the build. The result is `target/bookshelf-0.0.1-SNAPSHOT.jar`, about 20 MB. (`mvn spring-boot:run` starts the app straight from the sources instead.)

### The startup log, line by line

The real output of `java -jar` (trimmed: `...` marks the path cut from the first log line):

```text
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/

 :: Spring Boot ::                (v4.2.0)

2026-12-14T16:59:59.693-08:00  INFO 8865 --- [bookshelf] [           main] c.e.bookshelf.BookshelfApplication       : Starting BookshelfApplication v0.0.1-SNAPSHOT using Java 25.0.5.1 with PID 8865 (...)
2026-12-14T16:59:59.706-08:00  INFO 8865 --- [bookshelf] [           main] c.e.bookshelf.BookshelfApplication       : No active profile set, falling back to 1 default profile: "default"
2026-12-14T17:00:00.897-08:00  INFO 8865 --- [bookshelf] [           main] o.s.boot.tomcat.TomcatWebServer          : Tomcat initialized with port 8080 (http)
2026-12-14T17:00:00.912-08:00  INFO 8865 --- [bookshelf] [           main] o.apache.catalina.core.StandardService   : Starting service [Tomcat]
2026-12-14T17:00:00.913-08:00  INFO 8865 --- [bookshelf] [           main] o.apache.catalina.core.StandardEngine    : Starting Servlet engine: [Apache Tomcat/11.0.27]
2026-12-14T17:00:00.946-08:00  INFO 8865 --- [bookshelf] [           main] b.w.c.s.WebApplicationContextInitializer : Root WebApplicationContext: initialization completed in 1159 ms
2026-12-14T17:00:01.359-08:00  INFO 8865 --- [bookshelf] [           main] o.s.boot.tomcat.TomcatWebServer          : Tomcat started on port 8080 (http) with context path '/'
2026-12-14T17:00:01.385-08:00  INFO 8865 --- [bookshelf] [           main] c.e.bookshelf.BookshelfApplication       : Started BookshelfApplication in 2.281 seconds (process running for 2.877)
```

Each line has the Logback layout of lesson 30, with Boot's default pattern: timestamp, level, PID, `---`, the application name (`spring.application.name`), the thread, the logger name shortened to fit, and the message.

| Line | What happened |
| --- | --- |
| banner | `SpringApplication` started. The banner can be switched off (exercise 2). |
| `Starting BookshelfApplication ...` | Version, Java version, PID, and the jar it runs from. |
| `No active profile set ...` | Profiles select sets of settings (lesson 39). |
| `Tomcat initialized with port 8080` | Auto-configuration created an embedded Tomcat on the default port. |
| `Starting service` / `Starting Servlet engine: [Apache Tomcat/11.0.27]` | Tomcat's own log lines, through the same logging system. Tomcat is a *servlet container*: it runs Java web components called servlets (Jakarta Servlet API). |
| `Root WebApplicationContext: initialization completed` | The web part of the container is set up; the remaining beans (our controller among them) are created next. |
| `Tomcat started on port 8080` | The server is listening. |
| `Started BookshelfApplication in 2.281 seconds` | Startup is finished and `run` is about to return. The process keeps running because Tomcat's threads are alive. |

The first request adds three more lines, starting with `Initializing Spring DispatcherServlet 'dispatcherServlet'`. `DispatcherServlet` is Spring MVC's front controller, the role played by lesson 35's front controller (lesson 38 looks inside).

### Talking to it

```text
$ curl localhost:8080/hello
Hello from bookshelf!

$ curl -i localhost:8080/hello
HTTP/1.1 200 
Content-Type: text/plain;charset=UTF-8
Content-Length: 21
Date: Tue, 15 Dec 2026 01:00:01 GMT

Hello from bookshelf!

$ curl -i localhost:8080/nope
HTTP/1.1 404 
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:00:01 GMT

{"timestamp":"2026-12-15T01:00:01.708Z","status":404,"error":"Not Found","path":"/nope"}

$ curl -i -X POST localhost:8080/hello
HTTP/1.1 405 
Allow: GET
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:00:01 GMT

{"timestamp":"2026-12-15T01:00:01.750Z","status":405,"error":"Method Not Allowed","path":"/hello"}
```

Nothing in our code handles an unknown path or a wrong method, yet both get a correct status code, an `Allow` header for the 405, and a JSON body. Tomcat leaves the reason phrase after `200` empty, which HTTP/1.1 permits. Stopping the app with Ctrl+C (or `kill`) logs `Commencing graceful shutdown. Waiting for active requests to complete`, then `Graceful shutdown complete`.

---

## Auto-configuration: how Boot decides

Auto-configuration classes are ordinary Spring configuration classes shipped inside Boot's jars. Each jar lists its classes in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`; the one in `spring-boot-webmvc-4.2.0.jar`, for example, names `DispatcherServletAutoConfiguration`, `WebMvcAutoConfiguration`, `ErrorMvcAutoConfiguration` and three more. At startup, each class is applied **only if its conditions hold**:

| Condition | Applies when |
| --- | --- |
| `@ConditionalOnClass` | a class is on the classpath (Tomcat, Jackson, ...) |
| `@ConditionalOnMissingClass` | a class is *not* on the classpath |
| `@ConditionalOnMissingBean` | you have *not* defined such a bean yourself |
| `@ConditionalOnBooleanProperty` and similar | a setting in `application.properties` has a given value |

```mermaid
flowchart TB
    START["an auto-configuration class<br/>listed in a Boot jar"] --> Q1{"required classes<br/>on the classpath?"}
    Q1 -- "no" --> SKIP["skipped<br/>(negative match)"]
    Q1 -- "yes" --> Q2{"properties allow it?"}
    Q2 -- "no" --> SKIP
    Q2 -- "yes" --> Q3{"you already defined<br/>this bean?"}
    Q3 -- "yes" --> BACK["backs off:<br/>yours is used"]
    Q3 -- "no" --> MAKE["creates the default bean<br/>(positive match)"]
```

So *adding a jar* changes the application's behaviour (exercise 3 swaps Tomcat for Jetty this way), and *defining your own bean* replaces a default without any switch. Boot's defaults step aside instead of fighting you.

### The conditions evaluation report

Starting with `--debug` makes Boot log every decision. `java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --debug` printed a 430-line log; the report part, heavily trimmed:

```text
============================
CONDITIONS EVALUATION REPORT
============================


Positive matches:
-----------------
...
   DispatcherServletAutoConfiguration matched:
      - @ConditionalOnClass found required class 'org.springframework.web.servlet.DispatcherServlet' (OnClassCondition)
      - found 'session' scope (OnWebApplicationCondition)
...
   JacksonAutoConfiguration matched:
      - @ConditionalOnClass found required class 'tools.jackson.databind.json.JsonMapper' (OnClassCondition)

   JacksonAutoConfiguration#jacksonJsonMapper matched:
      - @ConditionalOnMissingBean (types: tools.jackson.databind.json.JsonMapper; SearchStrategy: all) did not find any beans (OnBeanCondition)
...
   TomcatServletWebServerAutoConfiguration matched:
      - @ConditionalOnClass found required classes 'jakarta.servlet.ServletRequest', 'org.apache.catalina.startup.Tomcat', 'org.apache.coyote.UpgradeProtocol', 'org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory' (OnClassCondition)
      - found 'session' scope (OnWebApplicationCondition)
...
Negative matches:
-----------------
...
   GsonHttpMessageConvertersConfiguration:
      Did not match:
         - @ConditionalOnClass did not find required class 'com.google.gson.Gson' (OnClassCondition)
...
```

It reads like a diary: Tomcat classes found, so a Tomcat server; Jackson's `JsonMapper` found and no `JsonMapper` bean of ours, so Boot makes one; Gson missing, so no Gson converter. The full report had 53 positive and 39 negative entries.

In Boot 4 the auto-configuration is split by technology: the Tomcat ones live in `spring-boot-tomcat`, the MVC ones in `spring-boot-webmvc`, and so on. A technology that is not on the classpath (a database, for example) brings no auto-configuration classes at all, so it does not even appear in the report.

---

## The executable jar

`target/bookshelf-0.0.1-SNAPSHOT.jar` is not a normal jar: the Boot plugin put the application *and its libraries* inside. Its `META-INF/MANIFEST.MF`:

```text
Manifest-Version: 1.0
Created-By: Maven JAR Plugin 3.5.1
Java-Version: 25
Build-Jdk-Spec: 25
Implementation-Title: bookshelf
Implementation-Version: 0.0.1-SNAPSHOT
Main-Class: org.springframework.boot.loader.launch.JarLauncher
Start-Class: com.example.bookshelf.BookshelfApplication
Spring-Boot-Version: 4.2.0
Spring-Boot-Classes: BOOT-INF/classes/
Spring-Boot-Lib: BOOT-INF/lib/
Spring-Boot-Classpath-Index: BOOT-INF/classpath.idx
Spring-Boot-Layers-Index: BOOT-INF/layers.idx
```

```mermaid
flowchart LR
    J["java -jar bookshelf.jar"] --> L["Main-Class: JarLauncher<br/>(Boot's loader, in org/springframework/boot/loader)"]
    L --> CP["classpath:<br/>BOOT-INF/classes plus<br/>the 34 jars in BOOT-INF/lib"]
    CP --> SC["Start-Class:<br/>BookshelfApplication.main"]
```

The JVM starts `JarLauncher`, which reads the nested jars and then calls our `main`. One file, one command, no server to install: that is what lesson 46 puts into a Docker image. Lesson 45 looks at the jar more closely.

---

## Exercises

Each exercise is its own small Maven project in [`code/part-3-spring-boot/36-what-spring-boot-is/`](../../code/part-3-spring-boot/36-what-spring-boot-is/). Exercises 1–4 are Spring Boot apps (package `com.example.boot`) built and run like bookshelf; exercise 5 has no Boot plugin and runs with `exec:java`:

```bash
cd code/part-3-spring-boot/36-what-spring-boot-is/ex1-no-web
mvn -q package
java -jar target/ex1-no-web-0.0.1-SNAPSHOT.jar
# ...the same in ex2-custom-port, ex3-jetty, ex4-exclude-auto-config
cd ../ex5-spring-without-boot && mvn -q compile exec:java
```

The web exercises were stopped with `kill` after the `curl` calls. Timestamps and PIDs differ on every run.

### 1. No web starter, no server: [`ex1-no-web/`](../../code/part-3-spring-boot/36-what-spring-boot-is/ex1-no-web/)

```text
 :: Spring Boot ::                (v4.2.0)

2026-12-14T17:02:53.071-08:00  INFO 14518 --- [ex1-no-web] [           main] com.example.boot.NoWebApp                : Starting NoWebApp v0.0.1-SNAPSHOT using Java 25.0.5.1 with PID 14518 (...)
2026-12-14T17:02:53.076-08:00  INFO 14518 --- [ex1-no-web] [           main] com.example.boot.NoWebApp                : No active profile set, falling back to 1 default profile: "default"
2026-12-14T17:02:53.853-08:00  INFO 14518 --- [ex1-no-web] [           main] com.example.boot.NoWebApp                : Started NoWebApp in 1.299 seconds (process running for 1.907)
context type: AnnotationConfigApplicationContext
still running? true
```

(Banner art trimmed.) The pom has only `spring-boot-starter`. With no Tomcat on the classpath, Boot builds a plain, non-web `ApplicationContext`. The context is still running when `main` ends, but no server thread keeps the JVM alive, so the program exits with code 0.

### 2. Changing a default: [`ex2-custom-port/`](../../code/part-3-spring-boot/36-what-spring-boot-is/ex2-custom-port/)

```text
$ curl -s localhost:9090/hello
Hello from ex2-custom-port!
$ curl -s localhost:8080/hello
curl exit code: 7
```

Same code as bookshelf; [`application.properties`](../../code/part-3-spring-boot/36-what-spring-boot-is/ex2-custom-port/src/main/resources/application.properties) adds `server.port=9090` and `spring.main.banner-mode=off`. The log has no banner and says `Tomcat started on port 9090 (http) with context path '/'`, and nothing answers on 8080 (curl's exit code 7 means it could not connect).

### 3. Swapping Tomcat for Jetty: [`ex3-jetty/`](../../code/part-3-spring-boot/36-what-spring-boot-is/ex3-jetty/)

```text
$ curl -si localhost:8080/hello
HTTP/1.1 200 OK
Date: Tue, 15 Dec 2026 01:03:24 GMT
Content-Type: text/plain;charset=utf-8
Content-Length: 21

Hello from ex3-jetty!
```

From the log:

```text
... org.eclipse.jetty.server.Server          : jetty-12.1.15; built: 2026-11-05T01:04:58.520Z; git: 770f5e4d1c39673d6356163118a1e6bf1117ced3; jvm 25.0.5.1+2-LTS
... o.s.boot.jetty.JettyWebServer            : Jetty started on port 8080 (http/1.1) with context path '/'
```

The [`pom.xml`](../../code/part-3-spring-boot/36-what-spring-boot-is/ex3-jetty/pom.xml) excludes `spring-boot-starter-tomcat` from the webmvc starter and adds `spring-boot-starter-jetty`; not a line of Java mentions either server. Auto-configuration found Jetty's classes instead of Tomcat's. Even the response differs slightly: Jetty sends the reason phrase `OK` and a lowercase `utf-8`.

### 4. Switching one auto-configuration off: [`ex4-exclude-auto-config/`](../../code/part-3-spring-boot/36-what-spring-boot-is/ex4-exclude-auto-config/)

```text
$ curl -s localhost:8080/hello
Hello from ex4-exclude-auto-config!
$ curl -si localhost:8080/nope
HTTP/1.1 404 
Content-Type: text/html;charset=utf-8
Content-Language: en
Content-Length: 431
Date: Tue, 15 Dec 2026 01:03:37 GMT

<!doctype html><html lang="en"><head><title>HTTP Status 404 – Not Found</title><style type="text/css">body {font-family:Tahoma,Arial,sans-serif;} h1, h2, h3, b {color:white;background-color:#525D76;} h1 {font-size:22px;} h2 {font-size:16px;} h3 {font-size:14px;} p {font-size:12px;} a {color:black;} .line {height:1px;background-color:#525D76;border:none;}</style></head><body><h1>HTTP Status 404 – Not Found</h1></body></html>
```

`@SpringBootApplication(exclude = ErrorMvcAutoConfiguration.class)` removes the auto-configuration that produced bookshelf's JSON error body. The 404 still happens, but now it is Tomcat's own HTML error page: the JSON errors were a Boot default, not something Tomcat or our code did.

### 5. Spring without Boot: [`ex5-spring-without-boot/`](../../code/part-3-spring-boot/36-what-spring-boot-is/ex5-spring-without-boot/)

```text
Hello, reader, from a plain Spring container
our beans:   [plainSpringApp, greeter]
all beans:   6
```

The pom has no Boot parent, only `org.springframework:spring-context:7.1.0`, with every version pinned by hand. [`PlainSpringApp`](../../code/part-3-spring-boot/36-what-spring-boot-is/ex5-spring-without-boot/src/main/java/com/example/plain/PlainSpringApp.java) creates an `AnnotationConfigApplicationContext` itself: the container still scans and injects, but there is no banner, no auto-configuration, no server, and only 6 beans (the other 4 are the framework's internal processors). Lesson 37 is all about this container.

## Recap

- **Spring Framework** is the core library (7.1.0 here): an IoC container (`ApplicationContext`) plus modules such as Spring MVC. The **ecosystem** adds Spring Boot, Spring Data, Spring Security and more.
- **Spring Boot** (4.2.0 here) sits on top: **starters**, **dependency management**, **auto-configuration**, an **embedded server**, **opinionated defaults** and an **executable jar**.
- **Spring Initializr** (start.spring.io) generates projects; `curl .../starter.zip -d dependencies=web ...` made `bookshelf/`, including the Maven Wrapper (`./mvnw`).
- The pom inherits from `spring-boot-starter-parent` → `spring-boot-dependencies` (a BOM), so Boot-managed dependencies have **no `<version>`**. The Boot 4 web starter is `spring-boot-starter-webmvc` (`spring-boot-starter-web` is deprecated).
- `@SpringBootApplication` = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan`; keep that class in the top package. `SpringApplication.run` creates the context, scans, auto-configures and starts Tomcat.
- The startup log shows Tomcat on port 8080 and `Started ... in N seconds`. Unknown paths and wrong methods already get JSON 404/405 responses.
- Auto-configuration applies only when its **conditions** hold (classes present, properties, no bean of yours). `--debug` prints the conditions evaluation report. Adding a jar (Jetty) or excluding a class changes behaviour without code.
- `mvn package` builds a fat jar: `JarLauncher` runs `Start-Class` with `BOOT-INF/classes` and `BOOT-INF/lib`. `java -jar` is all it needs.
- Next: lesson 37 opens the container and gives bookshelf its first beans.

---

<!-- nav -->
[← 35 — The MVC pattern (by hand)](35-the-mvc-pattern.md) · [📋 Roadmap](../ROADMAP.md) · [37 — The Spring container: beans & dependency injection →](37-the-spring-container-and-beans.md)
<!-- /nav -->
