# 34 — Inversion of Control & dependency injection (by hand)

<!-- nav -->
[← 33 — A web server in plain Java (`HttpServer`)](33-a-web-server-in-plain-java.md) · [📋 Roadmap](../ROADMAP.md) · [35 — The MVC pattern (by hand) →](35-the-mvc-pattern.md)
<!-- /nav -->

> **Goal:** See why a class that builds its own collaborators with `new` is hard to change and to test, fix it with interfaces and constructor injection, and then build a tiny container that creates and wires the objects for you, the same job Spring's container does from lesson 37 on.

## The bookshelf, one more time

Lesson 33 kept its books in a map inside the server. Real applications split that work into objects with one job each:

| Object | Its job |
| --- | --- |
| `BookService` | the rules: list books, find one, add one and announce it |
| `BookRepository` | keep books somewhere (here: in memory) |
| `Notifier` | tell someone that something happened (console, e-mail, ...) |

`BookService` cannot do its job alone: it **depends on** a repository and a notifier. Those are its **dependencies**. This whole lesson is about one question: *who creates those dependencies, and who decides which ones `BookService` gets?*

The two names follow common conventions. A **service** holds the application's rules. A **repository** stores objects and finds them again, and hides where they actually live: a map here, a database in lessons 41 and 42. Lesson 40 turns both into layers.

Every program here is a console program; no server is involved. The domain is the course's bookshelf: `Book(Long id, String title, String author, int year)`, seeded with "Effective Java", "Clean Code" and "Head First Design Patterns".

---

## Step 1: tight coupling with `new`

The obvious first version lets `BookService` build what it needs ([Exercise 1](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/ex1-tight-coupling/)):

```java
public class BookService {
    private final InMemoryBookRepository repository = new InMemoryBookRepository();
    private final EmailNotifier notifier = new EmailNotifier();

    public Book addBook(String title, String author, int year) {
        Book saved = repository.save(new Book(null, title, author, year));
        notifier.send("added #" + saved.id() + " " + saved.title());
        return saved;
    }
}
```

It compiles and works. The trouble shows up as soon as the program grows:

- **Every `BookService` gets its own repository.** Two parts of the app that each write `new BookService()` see different books.
- **It can't be tested quietly.** Any check of `addBook` sends a real e-mail, because the e-mail notifier is baked in.
- **It can't be reconfigured.** Moving to a database repository, or to a Slack notifier, means editing `BookService` itself.
- **Its needs are hidden.** Nothing in the class's public API says it talks to a mail server.

The class is **tightly coupled**: it names concrete classes and decides their lifetime.

```mermaid
flowchart LR
    S["BookService"] -- "new" --> R["InMemoryBookRepository"]
    S -- "new" --> E["EmailNotifier"]
    X["any caller"] -- "new" --> S
    T["a test"] -. "cannot replace" .-> E
```

---

## Step 2: depend on interfaces

The first fix is to make `BookService` talk to **interfaces** (lesson 10), not concrete classes:

```java
public interface BookRepository {
    List<Book> findAll();
    Optional<Book> findById(long id);
    Book save(Book book);
}

public interface Notifier {
    void send(String message);
}
```

`InMemoryBookRepository implements BookRepository`; `ConsoleNotifier` and `EmailNotifier` both implement `Notifier`. `BookService` now needs *a* repository and *a* notifier, not particular ones. The arrows in the picture change direction: the concrete classes point at the interfaces, and `BookService` no longer points at any of them.

```mermaid
flowchart TB
    S["BookService"] --> RI["BookRepository<br/>(interface)"]
    S --> NI["Notifier<br/>(interface)"]
    IM["InMemoryBookRepository"] -. "implements" .-> RI
    CN["ConsoleNotifier"] -. "implements" .-> NI
    EN["EmailNotifier"] -. "implements" .-> NI
```

But if `BookService` still wrote `new InMemoryBookRepository()` in a field, nothing would be gained. Someone else has to choose.

---

## Step 3: constructor injection

**Dependency injection** (DI) means: an object receives its dependencies from the outside instead of creating them. The most common and clearest form is **constructor injection**:

```java
public class BookService {
    private final BookRepository repository;
    private final Notifier notifier;

    public BookService(BookRepository repository, Notifier notifier) {
        this.repository = repository;
        this.notifier = notifier;
    }
    // listBooks, findBook, addBook use the two fields, as before
}
```

That's all "injection" is: a constructor parameter. Why the constructor, and not a setter?

- The constructor **lists the needs**: it is impossible to create a `BookService` without a repository and a notifier.
- The fields can be **`final`**: once built, the object is complete and never changes its collaborators.
- The class has **no idea** which implementations it gets. It contains no `new` for a dependency.

Two other forms exist. **Setter injection** passes a dependency through a `setNotifier(...)` method after construction; **field injection** lets a framework write straight into a (often private) field by reflection. Both allow a half-built object to exist for a moment, and field injection also hides the needs from the constructor. Spring supports all three; its own documentation recommends constructors for required dependencies.

### Wiring by hand: the composition root

The objects still have to be created somewhere. That place is called the **composition root**: usually `main`, the one spot that knows the concrete classes ([Exercise 2](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/ex2-constructor-injection/)):

```java
BookRepository shared = new InMemoryBookRepository();
Notifier console = new ConsoleNotifier();
BookService forAdmin   = new BookService(shared, console);
BookService forReaders = new BookService(shared, console);       // same books
BookService withEmail  = new BookService(shared, new EmailNotifier());
BookService withLambda = new BookService(shared, msg -> System.out.println("[lambda] " + msg.toUpperCase()));
```

The same `BookService` code now runs with a shared repository and three different notifiers. `Notifier` has a single abstract method, so a lambda (lesson 15) is a perfectly good notifier.

```mermaid
flowchart LR
    M["main<br/>(composition root)"] -- "new (first)" --> R["InMemoryBookRepository"]
    M -- "new (second)" --> N["ConsoleNotifier"]
    M -- "new (last), passing both" --> S["BookService"]
    R -. "injected into" .-> S
    N -. "injected into" .-> S
```

Note the order: dependencies first, then the object that needs them. With three classes that's easy. With fifty, each needing several others, the composition root becomes a long, fragile list of `new` calls in exactly the right order. That is the job a container takes over.

### The payoff: testing with a fake

With constructor injection, a test can pass in its own small implementations, called **fakes** ([Exercise 3](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/ex3-fake-in-a-test/), a JUnit project as in lesson 29):

```java
class RecordingNotifier implements Notifier {      // in src/test/java
    final List<String> messages = new ArrayList<>();
    @Override public void send(String message) { messages.add(message); }
}

// in BookServiceTest, before each test:
notifier = new RecordingNotifier();
service = new BookService(new FakeBookRepository(), notifier);   // the test does the wiring

@Test
void addBookSendsExactlyOneNotification() {
    service.addBook("Clean Code", "Robert C. Martin", 2008);
    assertEquals(List.of("added #1 Clean Code"), notifier.messages);
}
```

No e-mail is sent, the repository starts empty and predictable, and the test checks exactly what `BookService` did. Libraries such as Mockito generate such stand-ins automatically (lesson 44); a hand-written fake is the same idea without the magic.

---

## Inversion of Control

Look at what happened to `BookService`. It used to be in charge of creating its collaborators; now it gives that control away and simply receives them. That general move, **giving up control of something to the code around you**, is called **Inversion of Control** (IoC).

IoC is broader than DI. The classic example is the difference between a **library** and a **framework** ([Exercise 4](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/ex4-hollywood-principle/)):

- With a **library**, your code is in charge: you call `list.sort(...)` when you choose.
- With a **framework**, the framework is in charge: it owns the main flow and calls *your* code at the right moments. JUnit calls your `@Test` methods (lesson 29); lesson 33's `HttpServer` calls your handler when a request arrives.

This is nicknamed the **Hollywood principle**: "don't call us, we'll call you".

```mermaid
sequenceDiagram
    participant Y as your code
    participant F as framework
    Y->>F: run(plugin)
    F->>Y: onStart()
    F->>Y: handle(count)
    Y-->>F: 3 books
    F->>Y: onStop()
    Note over Y,F: your code only reacts,<br/>the framework decides when
```

So **IoC** is the principle (control moves to the surrounding code), and **DI** is one specific application of it (control over *creating and choosing dependencies* moves out of the class). A **DI container** (also called an **IoC container**) is a framework that does that creating and choosing for you.

| Term | Means |
| --- | --- |
| dependency | an object another object needs to do its job |
| dependency injection | handing those objects in from outside (here: through the constructor) |
| composition root | the one place that creates and wires the objects |
| Inversion of Control | the general idea: surrounding code, not your class, is in charge |
| DI / IoC container | a framework that acts as the composition root automatically |

---

## A toy DI container

A container needs to answer three questions, and lessons 19 and 20 already have the tools for all of them:

1. **Which classes may I create?** The ones marked with an annotation, `@Component` ([lesson 19](../part-1-core-java/19-annotations.md)).
2. **What does a class need?** The parameter types of its constructor ([lesson 20](../part-1-core-java/20-reflection.md)).
3. **How do I create it?** `Constructor.newInstance(arguments)` (lesson 20 again).

### The annotation

```java
@Retention(RetentionPolicy.RUNTIME)   // visible to reflection while the program runs
@Target(ElementType.TYPE)             // allowed on classes
public @interface Component {
}
```

Without `RUNTIME`, `isAnnotationPresent` would return `false` and the container would see no components at all (lesson 19).

### The container

[`ToyContainer`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/bookshelf-di/src/main/java/com/example/di/container/ToyContainer.java) is about 100 lines. It is given a list of candidate classes and keeps those marked `@Component`. Real containers find the classes themselves by scanning packages on the classpath; a list keeps the toy short. The objects a container creates and manages are called **beans**, hence the method name. The heart is `getBean` (shown without its logging):

```java
public <T> T getBean(Class<T> type) {
    Class<?> impl = findImplementation(type);          // the one @Component that "is a" type
    Object existing = singletons.get(impl);
    if (existing != null) return type.cast(existing);  // created before: reuse it
    if (inCreation.contains(impl)) throw new IllegalStateException("dependency cycle: " + ...);
    inCreation.add(impl);
    try {
        Object created = create(impl);
        singletons.put(impl, created);
        return type.cast(created);
    } finally {
        inCreation.remove(impl);
    }
}
```

`findImplementation` loops over the components and keeps every `c` for which `type.isAssignableFrom(c)` is true, meaning "`c` is `type`, implements it, or extends it". Asking for the interface `BookRepository` therefore finds `InMemoryBookRepository`. Zero matches or more than one is an error.

`create` does the reflection (the logging lines are left out here):

```java
private Object create(Class<?> impl) {
    Constructor<?>[] constructors = impl.getConstructors();      // public ones only
    if (constructors.length != 1) throw new IllegalStateException(...);
    Constructor<?> constructor = constructors[0];
    Class<?>[] parameterTypes = constructor.getParameterTypes();  // e.g. [BookRepository, Notifier]

    Object[] arguments = new Object[parameterTypes.length];
    for (int i = 0; i < parameterTypes.length; i++) {
        arguments[i] = getBean(parameterTypes[i]);                // recursion: dependencies first
    }
    try {
        return constructor.newInstance(arguments);
    } catch (ReflectiveOperationException e) {
        throw new IllegalStateException("could not create " + impl.getSimpleName(), e);
    }
}
```

`getBean` and `create` call each other: to create `BookService`, the container first gets a `BookRepository` and a `Notifier`, which may need their own dependencies, and so on down to classes with no parameters. That recursion is exactly the "dependencies first" order the composition root had to get right by hand.

```mermaid
flowchart TD
    G["getBean(type)"] --> F["find the one @Component<br/>assignable to type"]
    F --> Z{"how many?"}
    Z -- "none or several" --> ERR["throw IllegalStateException"]
    Z -- "one" --> C{"already created?"}
    C -- "yes" --> RET["return the same instance"]
    C -- "no" --> CY{"already being created?"}
    CY -- "yes" --> ERR
    CY -- "no" --> K["take the only public constructor,<br/>read its parameter types"]
    K --> P["getBean(...) for each parameter<br/>(recursion)"]
    P --> N["constructor.newInstance(arguments)"]
    N --> S["remember it, return it"]
```

Each component is created **at most once** and then shared: a **singleton**, in the container's sense (one instance per container, not the "singleton pattern" with a static field). That solves Step 1's "every service has its own repository" without any code in `BookService`. Spring's default works the same way (lesson 37).

---

## Full example: the bookshelf, wired by the container

[`bookshelf-di/`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/bookshelf-di/) has two packages:

- `com.example.di.container`: [`Component`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/bookshelf-di/src/main/java/com/example/di/container/Component.java) and [`ToyContainer`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/bookshelf-di/src/main/java/com/example/di/container/ToyContainer.java). They know nothing about books.
- `com.example.di.bookshelf`: `Book`, the `BookRepository` and `Notifier` interfaces, `@Component` classes [`BookService`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/bookshelf-di/src/main/java/com/example/di/bookshelf/BookService.java), [`InMemoryBookRepository`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/bookshelf-di/src/main/java/com/example/di/bookshelf/InMemoryBookRepository.java) and `ConsoleNotifier`, plus an `EmailNotifier` **without** `@Component`.

[`BookshelfApp`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/bookshelf-di/src/main/java/com/example/di/BookshelfApp.java) contains no `new` for any bookshelf class:

```java
ToyContainer container = new ToyContainer(
        BookService.class, InMemoryBookRepository.class,
        ConsoleNotifier.class, EmailNotifier.class);
BookService service = container.getBean(BookService.class);
service.listBooks().forEach(b -> System.out.println("  " + b));
service.addBook("Refactoring", "Martin Fowler", 2018);
```

The project has no dependencies; the pom only pins the plugins and names the main class for `exec:java` (as in lesson 30).

```bash
cd code/part-3-spring-boot/34-ioc-and-dependency-injection/bookshelf-di
mvn -q compile exec:java
```

```text
[container] registered BookService
[container] registered InMemoryBookRepository
[container] registered ConsoleNotifier
[container] skipped    EmailNotifier (no @Component)
--- getBean(BookService)
[container]   create     BookService, needs [BookRepository, Notifier]
[container]     create     InMemoryBookRepository, needs []
[container]     created    InMemoryBookRepository
[container]     create     ConsoleNotifier, needs []
[container]     created    ConsoleNotifier
[container]   created    BookService
--- using the service
  Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
  Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
  Book[id=3, title=Head First Design Patterns, author=Eric Freeman, year=2004]
[notify] added #4 Refactoring
  find 4: Refactoring
--- asking again
[container] reuse      BookService
[container] reuse      InMemoryBookRepository
  same BookService?  true
  books in the repository the service uses: 4
```

Reading it from the top:

- `EmailNotifier` was passed in but **skipped**: without the annotation it is not a component. Because only one `Notifier` remains, the choice is unambiguous.
- `getBean(BookService)` starts creating `BookService`, sees it needs a `BookRepository` and a `Notifier`, and creates those **first** (the deeper indentation). `BookService` is finished last.
- Asking again **reuses** the existing objects. The repository the app gets directly is the very one inside the service, which is why it holds the fourth book.

```mermaid
sequenceDiagram
    participant A as BookshelfApp
    participant C as ToyContainer
    participant R as InMemoryBookRepository
    participant N as ConsoleNotifier
    participant S as BookService
    A->>C: getBean(BookService)
    C->>C: constructor needs BookRepository, Notifier
    C->>R: newInstance()
    C->>N: newInstance()
    C->>S: newInstance(repository, notifier)
    C-->>A: the BookService
    A->>S: addBook(...)
    S->>R: save(book)
    S->>N: send(message)
```

### What the toy leaves out

Spring's container (lesson 37) does the same core job and much more. The main differences:

| Toy container | Spring |
| --- | --- |
| a list of classes passed to the constructor | scans packages for `@Component`, `@Service`, `@Repository`, ... |
| exactly one public constructor | rules for choosing a constructor, `@Autowired` to point at one |
| two matches is an error | usually an error too, settled with `@Primary` or `@Qualifier` |
| every component is a singleton | singleton by default, other scopes such as prototype |
| create, nothing else | lifecycle callbacks, configuration classes with `@Bean` methods, proxies |

---

## Exercises

Each exercise is its own small Maven project in [`code/part-3-spring-boot/34-ioc-and-dependency-injection/`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/), with no dependencies except JUnit in Exercise 3. Run each from inside its folder:

```bash
cd code/part-3-spring-boot/34-ioc-and-dependency-injection/ex1-tight-coupling
mvn -q compile exec:java
# ...and the same in ex2-constructor-injection, ex4-hollywood-principle, ex5-container-errors
cd ../ex3-fake-in-a-test
mvn test
```

### 1. Tight coupling: [`ex1-tight-coupling/`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/ex1-tight-coupling/)

```text
1) two parts of the app each create a BookService:
  (new InMemoryBookRepository created)
  (new InMemoryBookRepository created)
2) the admin side adds a book:
  EMAIL to librarian@example.com: added #4 Refactoring
3) what each side sees:
  admin sees   4 books
  readers see  3 books
4) a 'quick check' of addBook, as a test would do it:
  (new InMemoryBookRepository created)
  EMAIL to librarian@example.com: added #4 Test Title
  check passed: true, but a real email went out on the way
```

`BookService` creates its repository and notifier in field initializers. Each service gets a private repository, so the readers never see the admin's book, and even a quick check sends an "e-mail".

### 2. Constructor injection, wired by hand: [`ex2-constructor-injection/`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/ex2-constructor-injection/)

```text
1) one shared repository, two services:
[notify] added #4 Refactoring
  admin sees   4 books
  readers see  4 books
2) same BookService code, different notifier:
[email to librarian@example.com] added #5 The Pragmatic Programmer
3) Notifier has one method, so a lambda is a notifier too:
[lambda] ADDED #6 DOMAIN-DRIVEN DESIGN
4) all three services wrote to the same repository:
  total books now: 6
```

`ManualWiring.main` is the composition root. Because the repository is passed in, both services share it; the notifier changes per service without a single edit to `BookService`.

### 3. Testing with fakes: [`ex3-fake-in-a-test/`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/ex3-fake-in-a-test/)

```text
$ mvn test
...
[INFO] --- surefire:3.6.1:test (default-test) @ ex3-fake-in-a-test ---
[INFO] Using auto detected provider org.apache.maven.surefire.junitplatform.JUnitPlatformProvider
...
[INFO] Running com.example.di.BookServiceTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.099 s -- in com.example.di.BookServiceTest
...
[INFO] BUILD SUCCESS
```

(Maven output trimmed to the relevant lines, marked `...`.) `FakeBookRepository` and `RecordingNotifier` live only in `src/test/java`. The four tests check what was stored, which message was sent, that a failed lookup sends nothing, and that `sent::add` works as a one-line fake notifier.

### 4. IoC without DI, the Hollywood principle: [`ex4-hollywood-principle/`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/ex4-hollywood-principle/)

```text
== a library: your code is in charge and calls it
sorted by length: [Clean Code, Effective Java, Head First Design Patterns]

== a framework: it is in charge and calls your code
framework: starting up
  your code: loaded 3 books
framework: received 'count'
  your code: handling count
framework: replying '3 books'
framework: received 'first'
  your code: handling first
framework: replying 'Effective Java'
framework: received 'delete'
  your code: handling delete
framework: replying 'unknown command'
  your code: cleaning up
framework: shut down
```

`main` calls `list.sort` itself, then hands control to `TinyFramework.run`, which calls `BookshelfPlugin`'s `onStart`, `handle` and `onStop` when it decides. Nothing is injected here; control is still inverted.

### 5. When the container can't decide: [`ex5-container-errors/`](../../code/part-3-spring-boot/34-ioc-and-dependency-injection/ex5-container-errors/)

```text
1) missing
[container] registered ReportService
[container]   create     ReportService, needs [Printer]
  throws IllegalStateException: no @Component found for Printer
2) ambiguous
[container] registered AlertService
[container] registered ConsoleNotifier
[container] registered EmailNotifier
[container]   create     AlertService, needs [Notifier]
  throws IllegalStateException: Notifier is ambiguous: [ConsoleNotifier, EmailNotifier]
3) cycle
[container] registered Library
[container] registered Librarian
[container]   create     Library, needs [Librarian]
[container]     create     Librarian, needs [Library]
  throws IllegalStateException: dependency cycle: Library -> Librarian -> Library
4) two constructors
[container] registered Shelf
  throws IllegalStateException: Shelf needs exactly one public constructor, found 2
5) ambiguity fixed by registering one notifier only
[container] registered AlertService
[container] registered EmailNotifier
[container]   create     AlertService, needs [Notifier]
[container]     create     EmailNotifier, needs []
[container]     created    EmailNotifier
[container]   created    AlertService
  [email] the shelf is full
```

The same `ToyContainer`, fed broken setups (the classes are public static nested classes, lesson 21). A cycle of constructor dependencies can never be built, by a container or by hand, because each object must exist before the other. Spring's container fails on the first three problems too (the fourth it resolves, see lesson 37); for its ordinary (singleton) beans it reports them while the application starts, not later on first use (lesson 37).

## Recap

- A **dependency** is an object another object needs. Creating it with `new` inside the class **couples** the two tightly: no sharing, no swapping, no quiet testing.
- Depend on **interfaces** and receive the implementations through the **constructor**: that is **dependency injection**. The constructor lists the needs, and the fields can be `final`.
- The **composition root** (usually `main`) creates the objects, dependencies first, and passes them in. Different wiring, same class.
- Tests pass in **fakes** (a recording notifier, an empty repository), or even a lambda, instead of the real thing.
- **Inversion of Control**: surrounding code, not your class, is in charge. Frameworks call your code (the Hollywood principle); DI is IoC applied to creating dependencies.
- A **DI container** is an automatic composition root. The toy one finds `@Component` classes (a `RUNTIME` annotation, lesson 19), reads constructor parameter types and calls `newInstance` (reflection, lesson 20), resolving dependencies recursively.
- It creates each component **once** and shares it (singleton), and it fails clearly on missing, ambiguous and circular dependencies.
- Lesson 37 replaces the toy with Spring's `ApplicationContext`: same idea, with package scanning, `@Primary`/`@Qualifier`, scopes and lifecycle.

---

<!-- nav -->
[← 33 — A web server in plain Java (`HttpServer`)](33-a-web-server-in-plain-java.md) · [📋 Roadmap](../ROADMAP.md) · [35 — The MVC pattern (by hand) →](35-the-mvc-pattern.md)
<!-- /nav -->
