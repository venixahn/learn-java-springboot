# 37 — The Spring container: beans & dependency injection

<!-- nav -->
[← 36 — What Spring & Spring Boot are (Spring Initializr, starters, auto-configuration)](36-what-spring-boot-is.md) · [📋 Roadmap](../ROADMAP.md) · [38 — Spring MVC & REST controllers →](38-spring-mvc-and-rest-controllers.md)
<!-- /nav -->

> **Goal:** Understand Spring's `ApplicationContext` as the grown-up version of lesson 34's toy container: how classes become beans (`@Component`, `@Service`, `@Configuration` + `@Bean`), how constructor injection picks among several candidates (`@Primary`, `@Qualifier`), what scopes and lifecycle callbacks are, and how `CommandLineRunner` runs code at startup.

## From the toy container to Spring's

Lesson 34 ended with a [`ToyContainer`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/bookshelf-di/src/main/java/com/example/di/container/ToyContainer.java) of about 100 lines. It found classes marked with its own `@Component`, read their constructor parameters by reflection, created the dependencies first and kept one instance of each. Lesson 36 then started a Spring Boot app that, in its log, quietly created an `ApplicationContext`.

That `ApplicationContext` **is** a DI container, built on the same idea. Every name from lesson 34 has a counterpart:

| Lesson 34's toy | Spring |
| --- | --- |
| our own `@Component` annotation | `@Component`, and its specialisations `@Service`, `@Repository`, `@Controller` |
| `new ToyContainer(BookService.class, ...)`: a list of classes | **component scan**: every annotated class in the application's package and below |
| `container.getBean(BookService.class)` | `context.getBean(BookCatalog.class)` (also by name) |
| the `singletons` map: one instance per class | **singleton scope**, the default |
| `create()`: the only public constructor, `getBean` for each parameter | **constructor injection**, resolved the same way, dependencies first |
| two matching classes: `IllegalStateException` | an error too (`NoUniqueBeanDefinitionException`), unless `@Primary` or `@Qualifier` decides |
| `inCreation` list: "dependency cycle" | "Requested bean is currently in creation" |
| a JDK class can't carry our annotation | `@Configuration` classes with `@Bean` methods |
| created, and that's it | lifecycle callbacks: `@PostConstruct`, `@PreDestroy` |
| created lazily, on the first `getBean` | all singletons created **at startup** |

The last row matters most in practice. The toy only noticed a missing dependency when someone asked for the bean. Spring creates every singleton while the application starts, so a wiring mistake stops the application before it serves a single request (exercise 6).

```mermaid
flowchart LR
    subgraph TOY["lesson 34: ToyContainer"]
        T1["list of classes"] --> T2["keep @Component ones"]
        T2 --> T3["getBean: constructor<br/>parameters, recursion"]
        T3 --> T4["singletons map"]
    end
    subgraph SPRING["lesson 37: ApplicationContext"]
        S1["component scan<br/>plus @Bean methods<br/>plus auto-configuration"] --> S2["bean definitions"]
        S2 --> S3["create every singleton,<br/>dependencies first"]
        S3 --> S4["callbacks, then ready"]
    end
    T4 -. "same idea, grown up" .-> S4
```

---

## Beans and the ApplicationContext

A **bean** is simply an object that the Spring container creates and manages. The container is an `ApplicationContext`; `SpringApplication.run(...)` builds it and returns it:

```java
ConfigurableApplicationContext context = SpringApplication.run(BeansApp.class, args);
ShelfRepository byType = context.getBean(ShelfRepository.class);       // by type
Object byName          = context.getBean("shelfRepository");           // by name
ShelfRepository both   = context.getBean("shelfRepository", ShelfRepository.class);
```

All three calls return the same object ([exercise 1](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex1-beans-and-the-context/)). Every bean has a **name**. For a scanned class it is the class name with a lower-case first letter (`ShelfRepository` becomes `shelfRepository`; a name starting with two capitals, such as `URLParser`, stays as it is), unless the annotation gives one: `@Component("formatter")`.

Calling `getBean` by hand is rare in real code, just as lesson 34's `BookshelfApp` needed it only to get the `BookService` (its other two calls just checked the singletons). Usually beans receive each other through their constructors, and nobody asks the container directly.

Before creating anything, the container collects **bean definitions**: recipes saying which class to create, with which scope, from which `@Bean` method, and so on. Only then does it create the objects, in dependency order. Beans come from three sources:

```mermaid
flowchart LR
    SC["@Component classes<br/>found by component scan"] --> BD["bean definitions"]
    BM["@Bean methods in<br/>@Configuration classes"] --> BD
    AC["auto-configuration<br/>(lesson 36)"] --> BD
    BD --> CTX["ApplicationContext<br/>creates and wires the beans"]
    CTX --> USE["beans receive each other<br/>through constructors"]
```

---

## `@Component` and its stereotypes

`@SpringBootApplication` includes `@ComponentScan` (lesson 36), so Spring scans the application class's package and every package below it. Any class there carrying one of these annotations becomes a bean:

| Annotation | Meant for |
| --- | --- |
| `@Component` | any bean |
| `@Service` | business logic |
| `@Repository` | data access (Spring also translates database exceptions for these; lesson 42) |
| `@Controller` / `@RestController` | web request handlers (lesson 38) |

The last three are **stereotypes**: their own declaration is annotated with `@Component`, a meta-annotation in lesson 19's terms. To the container they are all components; the name tells the *reader* what role the class plays. Exercise 1 checks it with reflection: `Service.class.isAnnotationPresent(Component.class)` is `true`.

A class without any of them is not a bean, exactly like lesson 34's `EmailNotifier` without `@Component`. Asking for it throws `NoSuchBeanDefinitionException: No qualifying bean of type 'com.example.beans.NotABean' available`.

---

## Constructor injection

A bean declares what it needs in its constructor, as in lesson 34, and Spring supplies it:

```java
@Service
public class BookCatalog {
	private final Notifier notifier;
	private final Clock clock;

	public BookCatalog(Notifier notifier, Clock clock) {
		this.notifier = notifier;
		this.clock = clock;
	}
}
```

There is no `@Autowired` in sight. When a class has **exactly one constructor**, Spring uses it. With several, Spring takes the one marked `@Autowired`, or else a no-argument constructor; lesson 34's toy simply refused that case.

Spring can also inject into fields (`@Autowired private Notifier notifier;`) and through setters. Lesson 34 explained why constructors are the better default: the needs are visible, the fields can be `final`, and a test can call the constructor with fakes and no container at all. This course uses constructor injection throughout.

---

## `@Configuration` and `@Bean`

Component scanning only works for classes we can annotate. `java.time.Clock` is a JDK class, and a library class is just as closed. For those, a **configuration class** holds methods that create beans by hand:

```java
@Configuration
public class AppConfig {

	@Bean
	public Clock clock() {
		return Clock.system(ZoneOffset.UTC);
	}
}
```

The container calls `clock()` once, and the returned object becomes a bean named after the method, `clock`. `BookCatalog` above asks for a `Clock` and gets it. A `@Bean` method can have parameters too; they are resolved exactly like constructor parameters ([exercise 2](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex2-configuration-and-bean/)).

A `@Configuration` class is itself a bean, and Spring replaces it with a generated subclass (a CGLIB proxy, class name `ProxiedConfig$$SpringCGLIB$$0` in exercise 2). The subclass makes a direct call to `clock()` return the existing bean instead of creating a second clock. With `@Configuration(proxyBeanMethods = false)` there is no proxy, and calling a `@Bean` method yourself is an ordinary method call that creates a new object.

| Use | When |
| --- | --- |
| `@Component` / `@Service` on the class | your own classes |
| `@Bean` method in a `@Configuration` class | classes you can't or don't want to annotate (JDK, libraries), or when creation needs code |

`@Configuration` + `@Bean` is the modern form of the composition root from lesson 34: the `new` calls are back, but in one dedicated class, and the container still decides when to call them.

---

## Several candidates: `@Primary` and `@Qualifier`

Bookshelf now has two `Notifier` beans, `ConsoleNotifier` and `EmailNotifier`. A constructor that asks for "a `Notifier`" is ambiguous, the case lesson 34's toy rejected. Spring rejects it too ([exercise 6](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex6-startup-failures/)), but gives two ways to decide:

```java
@Component
@Primary                                 // the default choice
public class ConsoleNotifier implements Notifier { ... }

public StartupReport(ApplicationContext context, BookCatalog catalog,
		@Qualifier("emailNotifier") Notifier notifier) { ... }   // this one, by name
```

- **`@Primary`** on a bean makes it the winner whenever one bean of that type is wanted and nothing more specific is said.
- **`@Qualifier("...")`** on the injection point names the bean wanted. The value matches the bean name, or a qualifier value the bean declares with its own `@Qualifier` (exercise 3 marks `SmsNotifier` as `@Qualifier("urgent")`).
- A parameter of type **`List<Notifier>`** or **`Map<String, Notifier>`** receives *all* of them.

```mermaid
flowchart TD
    Q["constructor needs<br/>one Notifier"] --> N{"how many<br/>Notifier beans?"}
    N -- "none" --> E1["startup fails:<br/>could not be found"]
    N -- "one" --> OK["inject it"]
    N -- "several" --> QL{"@Qualifier on<br/>the parameter?"}
    QL -- "yes" --> QM["inject the bean<br/>with that qualifier or name"]
    QL -- "no" --> P{"exactly one<br/>@Primary?"}
    P -- "yes" --> PM["inject the @Primary bean"]
    P -- "no" --> PN{"parameter name<br/>equals a bean name?"}
    PN -- "yes" --> NM["inject that bean"]
    PN -- "no" --> E2["startup fails:<br/>2 were found"]
```

The last fallback, matching the parameter name, works because the Boot parent compiles with `-parameters` so the names survive into the class files. Relying on it is fragile (renaming a parameter changes the wiring); `@Primary` and `@Qualifier` say it explicitly.

---

## Scopes: singleton and prototype

A bean's **scope** says how many instances the container makes:

| Scope | Instances | Created |
| --- | --- | --- |
| **singleton** (default) | one per application context | at startup |
| **prototype** (`@Scope("prototype")`) | a new one for every request to the container | each time it is injected or fetched |

Web applications add `request` and `session` scopes (one per HTTP request or user session); they are not needed in this course.

Singleton is right for almost everything: services, repositories and controllers hold no per-user state, so one shared object serves all callers. That is also why `BookCatalog` uses a `ConcurrentHashMap`: Tomcat serves requests on many threads at once (lesson 33), and they all share this one object.

```mermaid
flowchart LR
    subgraph SING["singleton"]
        G1["getBean(Catalog)"] --> C1["Catalog no. 1"]
        G2["getBean(Catalog)"] --> C1
    end
    subgraph PROTO["prototype"]
        P1["getBean(ShoppingCart)"] --> S2["ShoppingCart no. 2"]
        P2["getBean(ShoppingCart)"] --> S3["ShoppingCart no. 3"]
    end
```

A trap shows up in [exercise 4](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex4-scopes/): a prototype injected into a singleton's constructor is created *once*, because the singleton's constructor runs once. Injecting an `ObjectProvider<ShoppingCart>` instead and calling its `getObject()` fetches a fresh one on every call.

---

## Lifecycle: `@PostConstruct`, `@PreDestroy` and runners

The container doesn't just create beans; it also tells them when they are ready and when the application is shutting down:

- **`@PostConstruct`** (from `jakarta.annotation`, brought in by `spring-boot-starter`) marks a method that runs once, right after the bean is created and all its dependencies are in place. `BookCatalog` seeds its three books there.
- **`@PreDestroy`** marks a method that runs once when the context closes: on `context.close()`, or when the JVM is stopped with Ctrl+C or `kill` (Boot registers a shutdown hook).
- For classes you can't annotate, `@Bean(initMethod = "open", destroyMethod = "close")` names the methods instead ([exercise 5](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex5-lifecycle/)).

Spring calls no destroy callbacks for prototypes: a prototype is handed over and forgotten, so its `@PreDestroy` never runs.

Two Spring Boot interfaces run code once the whole context is up. A bean implementing **`CommandLineRunner`** gets `run(String... args)` with the command-line arguments; **`ApplicationRunner`** gets them parsed into an `ApplicationArguments`. Both are called after every bean has been created, just before `SpringApplication.run` returns. This is the Hollywood principle of lesson 34 again: the bean doesn't decide when to run, Boot calls it.

```mermaid
flowchart TD
    A["SpringApplication.run"] --> B["collect bean definitions"]
    B --> C["for each singleton, dependencies first:<br/>constructor, then @PostConstruct"]
    C --> D["start Tomcat (web apps)"]
    D --> E["call CommandLineRunner<br/>and ApplicationRunner beans"]
    E --> F["run returns: the app is running"]
    F --> G["close: Ctrl+C, kill, context.close()"]
    G --> H["@PreDestroy on singletons,<br/>dependents first"]
```

---

## Full example: bookshelf gains a catalog

[`bookshelf/`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf/) starts as a copy of lesson 36's project. The pom is unchanged; the new classes, all in `com.example.bookshelf`:

| Class | Kind of bean | Role |
| --- | --- | --- |
| [`Book`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf/src/main/java/com/example/bookshelf/Book.java) | not a bean | `record Book(Long id, String title, String author, int year)` |
| [`BookCatalog`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf/src/main/java/com/example/bookshelf/BookCatalog.java) | `@Service` | the in-memory books, seeded in `@PostConstruct` |
| [`Notifier`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf/src/main/java/com/example/bookshelf/Notifier.java) | interface | as in lesson 34 |
| [`ConsoleNotifier`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf/src/main/java/com/example/bookshelf/ConsoleNotifier.java) | `@Component @Primary` | the default `Notifier` |
| [`EmailNotifier`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf/src/main/java/com/example/bookshelf/EmailNotifier.java) | `@Component` | a second `Notifier` |
| [`AppConfig`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf/src/main/java/com/example/bookshelf/AppConfig.java) | `@Configuration` | a `@Bean` `Clock` in UTC |
| [`StartupReport`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf/src/main/java/com/example/bookshelf/StartupReport.java) | `@Component`, `CommandLineRunner` | prints the beans and books at startup |
| [`HelloController`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf/src/main/java/com/example/bookshelf/HelloController.java) | `@RestController` | `/hello` now reports the book count |

The heart of `BookCatalog` (the log lines are numbered to make the order visible):

```java
@PostConstruct
void seed() {
	add("Effective Java", "Joshua Bloch", 2018);
	add("Clean Code", "Robert C. Martin", 2008);
	add("Head First Design Patterns", "Eric Freeman", 2004);
	log.info("2. @PostConstruct: seeded {} books at {} UTC", books.size(),
			LocalTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
}

public Book add(String title, String author, int year) {
	Book book = new Book(nextId.getAndIncrement(), title, author, year);
	books.put(book.id(), book);
	notifier.send("added #" + book.id() + " " + book.title());
	return book;
}
```

`findAll`, `findById` and `count` complete it. Lesson 38 puts a REST API in front of these methods (adding `update` and `delete`). The controller receives the catalog the same way any bean does:

```java
@RestController
public class HelloController {
	private final BookCatalog catalog;

	public HelloController(BookCatalog catalog) {
		this.catalog = catalog;
	}

	@GetMapping("/hello")
	public String hello() {
		return "Hello from bookshelf! " + catalog.count() + " books on the shelf.";
	}
}
```

Who gets what:

```mermaid
flowchart LR
    CFG["AppConfig<br/>@Bean clock()"] --> CLK["clock"]
    CN["consoleNotifier<br/>@Primary"]
    EN["emailNotifier"]
    CLK --> CAT["bookCatalog"]
    CN -- "plain Notifier" --> CAT
    CAT --> HC["helloController"]
    CAT --> SR["startupReport"]
    EN -- "@Qualifier" --> SR
```

### Running it

```bash
cd code/part-3-spring-boot/37-the-spring-container-and-beans/bookshelf
mvn -q package
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar
```

The real log (trimmed: the banner and the Tomcat lines already explained in lesson 36 are replaced by `...`, and so is the path in the first line):

```text
2026-12-14T17:10:16.495-08:00  INFO 26845 --- [bookshelf] [           main] c.e.bookshelf.BookshelfApplication       : Starting BookshelfApplication v0.0.1-SNAPSHOT using Java 25.0.5.1 with PID 26845 (...)
...
2026-12-14T17:10:18.461-08:00  INFO 26845 --- [bookshelf] [           main] b.w.c.s.WebApplicationContextInitializer : Root WebApplicationContext: initialization completed in 1864 ms
2026-12-14T17:10:18.569-08:00  INFO 26845 --- [bookshelf] [           main] com.example.bookshelf.BookCatalog        : 1. constructor: notifier=ConsoleNotifier, clock=Z
[notify] added #1 Effective Java
[notify] added #2 Clean Code
[notify] added #3 Head First Design Patterns
2026-12-14T17:10:18.575-08:00  INFO 26845 --- [bookshelf] [           main] com.example.bookshelf.BookCatalog        : 2. @PostConstruct: seeded 3 books at 01:10:18 UTC
2026-12-14T17:10:19.200-08:00  INFO 26845 --- [bookshelf] [           main] o.s.boot.tomcat.TomcatWebServer          : Tomcat started on port 8080 (http) with context path '/'
2026-12-14T17:10:19.230-08:00  INFO 26845 --- [bookshelf] [           main] c.e.bookshelf.BookshelfApplication       : Started BookshelfApplication in 3.588 seconds (process running for 4.345)
--- 3. CommandLineRunner: the context is ready
beans in the context: 155
our beans: [appConfig, bookCatalog, bookshelfApplication, consoleNotifier, emailNotifier, helloController, startupReport]
  Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
  Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
  Book[id=3, title=Head First Design Patterns, author=Eric Freeman, year=2004]
getBean(BookCatalog.class) is the injected one? true
[email to librarian@example.com] bookshelf started with 3 books
```

```text
$ curl localhost:8080/hello
Hello from bookshelf! 3 books on the shelf.
```

Stopping it with `kill` printed, after Boot's two graceful-shutdown lines from lesson 36:

```text
2026-12-14T17:10:19.661-08:00  INFO 26845 --- [bookshelf] [ionShutdownHook] com.example.bookshelf.BookCatalog        : @PreDestroy: closing the catalog with 3 books
```

Reading it from the top:

- **1 → 2 → 3** is the lifecycle: constructor (with the `@Primary` notifier and the UTC clock, `Z`, already injected), then `@PostConstruct` seeding through the console notifier, then the runner once `Started ...` is logged.
- **155 beans**, of which 8 are ours: the 6 annotated classes, `bookshelfApplication` itself (a configuration class), and the `clock` from `AppConfig` (missing from the printed list because its type lives in `java.time`, not in our package). The other 147 come from Spring and auto-configuration: Tomcat, Jackson, Spring MVC and their helpers.
- `getBean` returned the **same** catalog the runner received: a singleton, like the toy container's "reuse".
- The runner's notifier is the **e-mail** one, because of `@Qualifier`, while the catalog got the console one.
- `@PreDestroy` ran on the shutdown hook's thread, `ionShutdownHook` (the thread name shortened to fit).

`mvn -q package` also runs the generated test, which starts the context once, so the numbered lines and the runner's output appear during the build too.

---

## Exercises

Each exercise is its own small Spring Boot project (parent 4.2.0) in [`code/part-3-spring-boot/37-the-spring-container-and-beans/`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/). They depend only on `spring-boot-starter`, so there is no web server: each is a console program that starts a context, prints, and exits. Each `application.properties` sets `spring.main.banner-mode=off` and `spring.main.log-startup-info=false` to keep the output short (settings are lesson 39).

```bash
cd code/part-3-spring-boot/37-the-spring-container-and-beans/ex1-beans-and-the-context
mvn -q package
java -jar target/ex1-beans-and-the-context-0.0.1-SNAPSHOT.jar
# ...the same in ex2 to ex6; ex5 was run with extra arguments:
java -jar target/ex5-lifecycle-0.0.1-SNAPSHOT.jar --verbose shelf=3
```

### 1. Beans and the context: [`ex1-beans-and-the-context/`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex1-beans-and-the-context/)

```text
1) our beans and their names
  beansApp               BeansApp
  formatter              TitleFormatter
  shelfController        ShelfController
  shelfRepository        ShelfRepository
  shelfService           ShelfService
2) three ways to ask for a bean
  all the same object? true
  ShelfService sees 3 titles
3) a class without an annotation is not a bean
  containsBean("notABean")? false
  throws NoSuchBeanDefinitionException: No qualifying bean of type 'com.example.beans.NotABean' available
4) the stereotypes are all @Component underneath (meta-annotation, lesson 19)
  @Service annotated with @Component? true
  @Repository annotated with @Component? true
  @Controller annotated with @Component? true
5) and the container itself
  type: AnnotationConfigApplicationContext
  bean definitions in total: 57
```

Default bean names follow the class name, `@Component("formatter")` overrides it, and the unannotated `NotABean` is skipped. Without the web starter the context is a plain `AnnotationConfigApplicationContext` with 57 bean definitions instead of bookshelf's 155.

### 2. `@Configuration` and `@Bean`: [`ex2-configuration-and-bean/`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex2-configuration-and-bean/)

```text
1) @Bean methods made beans out of JDK classes
  clock:     FixedClock[2026-12-14T09:00:00Z,Z]
  formatter: Value(Year,4,10,EXCEEDS_PAD)'-'Value(MonthOfYear,2)'-'Value(DayOfMonth,2)
2) a bean built from other beans (method parameters are injected)
  LibraryCard[holder=reader, issued=2026-12-14]
3) @Configuration classes are proxied, so calling a @Bean method returns the bean
  class: ProxiedConfig$$SpringCGLIB$$0
  proxied.clock() twice, same object? true
  and it is the bean in the context? true
  class: LiteConfig
  lite.counter() twice, same object? false
```

A fixed `Clock`, a `DateTimeFormatter` named `isoDate` with `@Bean("isoDate")`, and a `LibraryCard` record whose `@Bean` method receives the other two as parameters. The proxied configuration class hands back the existing bean; the `proxyBeanMethods = false` one creates a new object on each direct call.

### 3. Choosing among implementations: [`ex3-primary-and-qualifier/`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex3-primary-and-qualifier/)

```text
plain Notifier parameter    -> [console] shelf is full
@Qualifier("emailNotifier") -> [email] shelf is full
@Qualifier("urgent")        -> [sms] shelf is on fire
List<Notifier>, by @Order:
  [email] hello
  [console] hello
  [sms] hello
Map<String, Notifier> keys: [consoleNotifier, emailNotifier, smsNotifier]
getBean(Notifier.class)     -> [console] hi
```

Three `Notifier` beans, one constructor in `Alerts` with five parameters. A plain parameter and `getBean` get the `@Primary` console notifier; `@Qualifier` selects by bean name or by the custom qualifier `urgent`; the `List` holds all three in `@Order` order (1, 2, 3) and the `Map` is keyed by bean name.

### 4. Singleton and prototype scopes: [`ex4-scopes/`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex4-scopes/)

```text
1) singleton: every getBean returns the same object
  Catalog#1 and Catalog#1, same? true
2) prototype: every getBean creates a new object
  ShoppingCart#2[Clean Code] and ShoppingCart#3[], same? false
3) a prototype injected into a singleton is created only once
  injected cart: ShoppingCart#1[], asked again: ShoppingCart#1[]
4) ObjectProvider gets a fresh one on each call
  ShoppingCart#4[], ShoppingCart#5[]
instances created: Catalog=1, ShoppingCart=5
```

Each class counts its instances. Cart #1 was made at startup, while the singleton `Checkout` was being created, and stays inside it forever; `ObjectProvider.getObject()` asks the container again each time.

### 5. Lifecycle callbacks and runners: [`ex5-lifecycle/`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex5-lifecycle/)

```text
== SpringApplication.run starts
  ConnectionPool: constructor
  ConnectionPool: open() (initMethod)
  Catalog: constructor (pool open? true)
  Catalog: @PostConstruct, loading books through the pool
  CommandLineRunner: args = --verbose shelf=3
  ApplicationRunner: option names = [verbose]
== run returned; asking for a prototype
  Receipt: @PostConstruct
== closing the context
  Catalog: @PreDestroy, saving books (pool open? true)
  ConnectionPool: close() (destroyMethod)
== closed
```

`ConnectionPool` has no Spring annotations; `@Bean(initMethod = "open", destroyMethod = "close")` gives it a lifecycle. `Catalog` needs the pool, so the pool is created and opened first and closed last. The runners see the same arguments, but `ApplicationRunner` parses `--verbose` as an option. The prototype `Receipt` gets `@PostConstruct` but its `@PreDestroy` never runs.

### 6. When the container can't wire: [`ex6-startup-failures/`](../../code/part-3-spring-boot/37-the-spring-container-and-beans/ex6-startup-failures/)

The first three mistakes of lesson 34's exercise 5 (missing, ambiguous, cycle), each in its own sub-package with a setup class (`@Configuration @ComponentScan`) that scans only that package. For each one Boot logs a WARN line with the full exception and then a failure report. The first case in full, with the long jar paths replaced by `...`:

```text
1) missing
2026-12-14T17:13:10.529-08:00  WARN 31178 --- [ex6-startup-failures] [           main] s.c.a.AnnotationConfigApplicationContext : Exception encountered during context initialization - cancelling refresh attempt: org.springframework.beans.factory.UnsatisfiedDependencyException: Error creating bean with name 'reportService' defined in URL [...]: Unsatisfied dependency expressed through constructor parameter 0: No qualifying bean of type 'com.example.failures.missing.Printer' available: expected at least 1 bean which qualifies as autowire candidate. Dependency annotations: {}
2026-12-14T17:13:10.571-08:00 ERROR 31178 --- [ex6-startup-failures] [           main] o.s.b.d.LoggingFailureAnalysisReporter   : 

***************************
APPLICATION FAILED TO START
***************************

Description:

Parameter 0 of constructor in com.example.failures.missing.ReportService required a bean of type 'com.example.failures.missing.Printer' that could not be found.


Action:

Consider defining a bean of type 'com.example.failures.missing.Printer' in your configuration.

  throws UnsatisfiedDependencyException
```

For the other two, only the description parts of the report:

```text
2) ambiguous
...
Parameter 0 of constructor in com.example.failures.ambiguous.AlertService required a single bean, but 2 were found:
	- consoleNotifier: defined in URL [...]
	- emailNotifier: defined in URL [...]
...
Consider marking one of the beans as @Primary, updating the consumer to accept multiple beans, or using @Qualifier to identify the bean that should be consumed
...
  throws UnsatisfiedDependencyException
3) cycle
...
The dependencies of some of the beans in the application context form a cycle:

┌─────┐
|  librarian defined in URL [...]
↑     ↓
|  library defined in URL [...]
└─────┘
...
  throws UnsatisfiedDependencyException
```

Spring's messages name the constructor parameter, the missing type or the competing beans, and the suggested fix (`@Primary`, `@Qualifier`). The ambiguous report also adds a hint about the `-parameters` compiler flag, which the Boot parent already sets. The cycle's WARN line contains `Requested bean is currently in creation`, Spring's version of the toy's `inCreation` check. All three fail at startup, before any request could arrive.

## Recap

- Spring's **`ApplicationContext`** is a DI container: lesson 34's toy, with package scanning, scopes, lifecycle and clear error reports. `SpringApplication.run` returns it.
- A **bean** is an object the container creates and manages. Each has a name (by default the class name with a lower-case first letter) and can be fetched by type or name, though beans normally receive each other through constructors.
- **`@Component`**, **`@Service`**, **`@Repository`** and **`@Controller`** mark classes for component scanning; the last three are `@Component` underneath and describe the role.
- **Constructor injection** needs no annotation when there is one constructor. Fields can be `final` and tests need no container.
- **`@Configuration`** classes with **`@Bean`** methods create beans from classes you can't annotate, such as `Clock`; `@Bean` method parameters are injected too, and the proxy makes repeated calls return the same bean.
- With several candidates, **`@Primary`** sets the default and **`@Qualifier`** picks one by name or qualifier; `List<T>` and `Map<String, T>` receive all of them.
- **Singleton** (default) means one shared instance, created at startup; **prototype** means a new one per request to the container. `ObjectProvider` fetches fresh prototypes.
- **`@PostConstruct`** runs after injection, **`@PreDestroy`** on shutdown (never for prototypes); `@Bean(initMethod, destroyMethod)` does the same for library classes. **`CommandLineRunner`** and **`ApplicationRunner`** run once the context is ready.
- Missing, ambiguous and circular dependencies **stop the application at startup**.
- Bookshelf now has a singleton **`BookCatalog`** seeded with three books. Lesson 38 builds the `/books` REST API on top of it.

---

<!-- nav -->
[← 36 — What Spring & Spring Boot are (Spring Initializr, starters, auto-configuration)](36-what-spring-boot-is.md) · [📋 Roadmap](../ROADMAP.md) · [38 — Spring MVC & REST controllers →](38-spring-mvc-and-rest-controllers.md)
<!-- /nav -->
