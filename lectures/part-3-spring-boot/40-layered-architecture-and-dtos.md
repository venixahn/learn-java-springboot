# 40 — Layered architecture and DTOs

<!-- nav -->
[← 39 — Configuration & profiles](39-configuration-and-profiles.md) · [📋 Roadmap](../ROADMAP.md) · [41 — Databases: SQL & JDBC →](41-sql-and-jdbc.md)
<!-- /nav -->

> **Goal:** Split the bookshelf into a web layer, a service layer and a repository layer that depend on each other in one direction only, and put request and response DTOs between the HTTP world and the domain objects.

## Where we are

After [lesson 39](39-configuration-and-profiles.md) the bookshelf works, but two classes do almost everything:

- `BookController` reads HTTP input, **and** applies the rule "never return more than `max-limit` books".
- `BookCatalog` stores books in a map, **and** sends notifications, **and** seeds sample data, **and** logs its own lifecycle.
- `Book` is the stored object **and** the JSON format of the API **and** the type of the request body, so a client's `POST` body may carry an `id` that the code then has to remember to ignore.

None of that is wrong for a small demo. It stops scaling when a second controller needs the same rule, when the map should become a database (lessons 41 and 42), or when the stored object grows a field that clients must not see. This lesson gives each job a home.

---

## Three layers

A **layered architecture** groups classes by the kind of job they do. A typical Spring application has three layers:

```mermaid
flowchart TD
    C["client<br/>(curl, browser, another service)"] -- "HTTP + JSON" --> W
    W["web layer<br/>BookController, BookRequest, BookResponse"] -- "domain objects" --> S
    S["service layer<br/>BookService"] -- "domain objects" --> R
    R["repository layer<br/>BookRepository, InMemoryBookRepository"] --> D["storage<br/>(a map today, a database in lesson 42)"]
```

| Layer | Its job | It knows about | It does **not** know about | Spring stereotype |
| --- | --- | --- | --- | --- |
| web | translate HTTP to method calls and back | URLs, status codes, headers, DTOs | how books are stored | `@RestController` |
| service | the application's rules | domain objects, the repository *interface* | HTTP, JSON, SQL | `@Service` |
| repository | store and find domain objects | the storage (map, SQL, ...) | HTTP, rules | `@Repository` |

`@Service` and `@Repository` are both `@Component`s (lesson 37): component scan finds them the same way. The different names mainly document the layer. (`@Repository` also marks the class for Spring's translation of database exceptions into its own `DataAccessException` types; a map throws none.)

The **domain objects** are the ones that model what the application is about: here, `Book`. They carry the data the rules work on and depend on no other layer, so they can pass between all three. This sets them apart from the DTOs below, which are shaped for the JSON format. (In lesson 42, `Book` also becomes a JPA entity, mapped to a table.)

### Why each layer exists

- **Web layer.** HTTP details (paths, query parameters, `ResponseEntity`, 201 versus 404) stay in one place. A controller method should be short: read the input, call the service, map the result.
- **Service layer.** Rules such as "cap the list at `max-limit`", "a new book gets its id from the server" or "notify someone after a change" live here once. Any caller can use them: a controller, a `CommandLineRunner`, a scheduled job, a test (lesson 44 tests the service without starting a web server).
- **Repository layer.** Storage hides behind an interface. The service asks "find book 2" and doesn't care whether the answer comes from a map, a SQL query (lesson 41) or Hibernate (lesson 42).

---

## Dependencies point one way

The arrows in the diagram above are **dependencies**: a class on top calls, and so needs, the class below. The rule is that they only ever point down:

```mermaid
flowchart LR
    W["web"] -- "allowed" --> S["service"]
    S -- "allowed" --> R["repository"]
    W -- "allowed" --> DOM["domain: Book"]
    S -- "allowed" --> DOM
    R -- "allowed" --> DOM
    R -. "forbidden" .-> S
    S -. "forbidden" .-> W
```

So:

- the **repository** never calls the service or a controller;
- the **service** never uses `ResponseEntity`, `@RequestParam`, or a DTO class from the web package;
- the **domain** object (`Book`) depends on nothing of ours, so every layer may use it.

What this buys:

| Benefit | Example |
| --- | --- |
| a change stays local | replacing the map with JPA touches the repository layer only |
| lower layers are reusable | `BookService` works the same from a controller or from `BookSeeder` |
| no cycles | if the repository needed the service, and the service the repository, constructor injection couldn't create either one; Spring refuses to start ([exercise 4](#4-an-upward-dependency-makes-a-cycle-ex4-dependencies-point-down)) |
| a clear place for each new line of code | a new rule goes into the service, a new URL into a controller |

This is the same idea as lesson 34's "depend on interfaces", applied to whole groups of classes.

---

## The repository: an interface and one implementation

[`BookRepository`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/repository/BookRepository.java) states what the service may ask of storage:

```java
public interface BookRepository {
    List<Book> findAll();
    Optional<Book> findById(Long id);
    List<Book> findByAuthorContainingIgnoreCase(String author);
    Book save(Book book);           // id == null: new book, the repository assigns an id
    boolean existsById(Long id);
    void deleteById(Long id);
    long count();
}
```

The method names aren't random. `findAll`, `findById`, `save`, `existsById`, `deleteById` and `count` are the names Spring Data uses, and `findByAuthorContainingIgnoreCase` is a name Spring Data can turn into a query by itself. Lesson 42 will make `BookRepository` extend Spring Data's `JpaRepository` and delete the in-memory class; the service keeps calling almost the same methods (only the list queries gain a sort order).

[`InMemoryBookRepository`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/repository/InMemoryBookRepository.java) is the map from lesson 37's `BookCatalog`, and nothing else:

```java
@Repository
public class InMemoryBookRepository implements BookRepository {

    private final Map<Long, Book> books = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public Book save(Book book) {
        Book stored = book.id() == null
                ? new Book(nextId.getAndIncrement(), book.title(), book.author(), book.year())
                : book;
        books.put(stored.id(), stored);
        log.debug("stored {}", stored);
        return stored;
    }
    // findAll, findById, ... are one-liners over the map
}
```

```mermaid
flowchart LR
    SVC["BookService"] -- "depends on" --> IFACE["BookRepository<br/>(interface)"]
    MEM["InMemoryBookRepository<br/>(lesson 40)"] -. "implements" .-> IFACE
    JPA["Spring Data JPA<br/>(lesson 42)"] -. "will implement" .-> IFACE
```

[Exercise 3](#3-swapping-the-repository-ex3-swap-the-repository) shows the swap working today: the same service runs on a map or on H2 through plain JDBC, chosen by a profile.

---

## The service: the rules, in domain terms

[`BookService`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/service/BookService.java) gets the repository interface, the `@Primary` `Notifier` (lesson 37) and the settings (lesson 39) through its constructor. The `max-limit` rule moved here from the controller, and the notifications moved here from the old catalog:

```java
@Service
public class BookService {

    private final BookRepository repository;
    private final Notifier notifier;
    private final BookshelfProperties properties;

    // constructor omitted

    // Rule: never return more than bookshelf.max-limit books, whatever the caller asks for.
    public List<Book> list(String author, Integer limit) {
        List<Book> books = author == null
                ? repository.findAll()
                : repository.findByAuthorContainingIgnoreCase(author);
        int max = properties.maxLimit();
        int size = limit == null ? max : Math.clamp(limit, 0, max);
        return books.stream().limit(size).toList();
    }

    // Rule: a new book always gets its id from the repository.
    public Book add(String title, String author, int year) {
        Book saved = repository.save(new Book(null, title, author, year));
        notifier.send("added #" + saved.id() + " " + saved.title());
        return saved;
    }
    // find, update, delete, count
}
```

`find` returns `Optional<Book>`, `update` returns `Optional<Book>`, and `delete` returns `boolean`. The service reports "not found"; turning that into a 404 is the controller's job. (Lesson 43 replaces these return values with a `BookNotFoundException`.)

---

## DTOs: what crosses the HTTP boundary

A **DTO** (data transfer object) is a plain object whose only job is to carry data across a boundary, here between JSON and Java. Records are a natural fit. The bookshelf gets two:

```java
// What a client may send for POST and PUT: no id, because the server assigns it.
public record BookRequest(String title, String author, int year) { }

// What a client gets back.
public record BookResponse(Long id, String title, String author, int year) {
    public static BookResponse from(Book book) {
        return new BookResponse(book.id(), book.title(), book.author(), book.year());
    }
}
```

`BookResponse.from` is the **mapping** from domain object to DTO. Today it copies four fields one-to-one, so `BookResponse` and `Book` look like twins. They're separate on purpose: from now on, the JSON format and the domain object can change independently.

```mermaid
flowchart LR
    J1["request JSON"] -- "Jackson" --> RQ["BookRequest"]
    RQ -- "controller passes the fields" --> SV["BookService"]
    SV -- "returns" --> BK["Book<br/>(domain)"]
    BK -- "BookResponse.from" --> RS["BookResponse"]
    RS -- "Jackson" --> J2["response JSON"]
```

### What DTOs protect

| Problem without DTOs | How the DTO prevents it |
| --- | --- |
| **Over-posting** (also called mass assignment): the client sends fields it must not set, such as `id` or a `role` | `BookRequest` has no `id`, so the type can't carry one. Jackson 3 ignores unknown JSON properties by default, so `"id": 99` in the body is simply dropped. |
| **Leaking internal fields**: everything in the domain object is serialized, including fields added later, such as a password hash | `BookResponse` lists exactly the fields the API promises. A new field in `Book` stays private until someone adds it to the DTO. |
| **A domain change breaks clients**: renaming or restructuring a field changes the JSON | The mapping absorbs the change and the JSON stays the same ([exercise 5](#5-one-domain-object-several-shapes-ex5-shaping-responses)). |

In lesson 39 the controller protected `id` by discipline: it read `input.title()`, `input.author()` and `input.year()` and ignored `input.id()`. With `BookRequest` there's nothing to forget. [Exercise 2](#2-what-dtos-protect-ex2-what-dtos-protect) shows over-posting and leaking on a user account, where the stakes are higher.

### Where the mapping happens

The **controller** maps, and the service speaks only domain objects. The service then has no `import` from the web package, which keeps the dependency arrow pointing down. Larger projects often move mapping code into a separate mapper class or generate it with a library such as MapStruct. For four fields, a static `from` method is enough.

Lesson 43 will add validation annotations (`@NotBlank`, `@Min`) to `BookRequest`. That's another reason the request has its own type: rules for *input* don't belong on the domain object.

---

## The controller: before and after

Lesson 39's `create`, with the domain object as the request body:

```java
@PostMapping
public ResponseEntity<Book> create(@RequestBody Book input) {
    Book book = catalog.add(input.title(), input.author(), input.year());
    return ResponseEntity.created(URI.create("/books/" + book.id())).body(book);
}
```

Lesson 40's, in [`BookController`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/web/BookController.java):

```java
@PostMapping
public ResponseEntity<BookResponse> create(@RequestBody BookRequest request) {
    BookResponse created = BookResponse.from(
            service.add(request.title(), request.author(), request.year()));
    return ResponseEntity.created(URI.create("/books/" + created.id())).body(created);
}
```

The list method lost its rule; only HTTP-to-Java work remains:

```java
@GetMapping
public List<BookResponse> list(@RequestParam(required = false) String author,
        @RequestParam(required = false) Integer limit) {
    return service.list(author, limit).stream()
            .map(BookResponse::from)
            .toList();
}
```

The controller's only dependency is `BookService`. It no longer needs `BookshelfProperties`.

One `POST /books` through the layers:

```mermaid
sequenceDiagram
    participant C as client
    participant W as BookController
    participant S as BookService
    participant R as InMemoryBookRepository
    C->>W: POST /books with a JSON body
    Note over W: Jackson builds a BookRequest
    W->>S: add(Refactoring, Martin Fowler, 2018)
    S->>R: save(Book with id null)
    R-->>S: Book with id 4
    S->>S: notifier.send(added 4 Refactoring)
    S-->>W: Book with id 4
    Note over W: BookResponse.from(book)
    W-->>C: 201 Created, Location /books/4, JSON
```

---

## Full example: the bookshelf in layers

[`bookshelf/`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/) starts as a copy of lesson 39's project. The pom, the settings files and the HTTP API are unchanged. The classes moved into one package per layer under `com.example.bookshelf`: `web`, `service`, `repository` and `domain`, with the application class, the settings record and the two startup runners left in the root package.

| File | Change |
| --- | --- |
| `BookCatalog` | **gone**: split into `BookService` (rules, notifications) and `InMemoryBookRepository` (the map) |
| [`BookRepository`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/repository/BookRepository.java), [`InMemoryBookRepository`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/repository/InMemoryBookRepository.java) | new: the repository layer |
| [`BookService`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/service/BookService.java) | new: the service layer, with the `max-limit` rule |
| [`BookRequest`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/web/BookRequest.java), [`BookResponse`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/web/BookResponse.java) | new: the DTOs |
| [`BookController`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/web/BookController.java), [`HelloController`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/web/HelloController.java) | talk to `BookService` only; DTOs in and out |
| [`BookSeeder`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/BookSeeder.java) | new: a `CommandLineRunner` that saves the three sample books through `BookRepository` if `bookshelf.seed-data` is true (this used to be the catalog's `@PostConstruct`) |
| [`StartupReport`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf/src/main/java/com/example/bookshelf/StartupReport.java) | lists our beans with their package |
| `AppConfig` | **gone**: the `Clock` bean was only used by the old catalog's log line |

`BookSeeder` talks to the `BookRepository` interface, so it doesn't care which implementation sits behind it. Both runners carry `@Order(1)` and `@Order(2)`: lower numbers run first, so the books exist before `StartupReport` counts them. One small difference from lesson 39: runners run once the context has started, and Tomcat starts with it, so the seeding now happens a moment *after* the server is listening (lesson 39 seeded in `@PostConstruct`, before).

### Running it

```bash
cd code/part-3-spring-boot/40-layered-architecture-and-dtos/bookshelf
mvn -q package
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar                              # no profile
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev  # dev
```

The startup with the `dev` profile, trimmed (`...` replaces the timestamp, PID and thread and some lines; the level is kept). The `DEBUG` lines now come from the repository's logger, `c.e.b.repository.InMemoryBookRepository`: `logging.level.com.example.bookshelf=DEBUG` covers the subpackages too. The bean list shows the layers:

```text
... DEBUG c.e.bookshelf.BookshelfApplication       : Running with Spring Boot v4.2.0, Spring v7.1.0
... INFO c.e.bookshelf.BookshelfApplication       : The following 1 profile is active: "dev"
...
... DEBUG c.e.b.repository.InMemoryBookRepository  : stored Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
... DEBUG c.e.b.repository.InMemoryBookRepository  : stored Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
... DEBUG c.e.b.repository.InMemoryBookRepository  : stored Book[id=3, title=Head First Design Patterns, author=Eric Freeman, year=2004]
... INFO com.example.bookshelf.BookSeeder         : seeded 3 books
--- CommandLineRunner: the context is ready
active profiles: [dev]
settings: BookshelfProperties[welcomeMessage=Hello from bookshelf (dev)!, maxLimit=2, seedData=true]
  (root): bookSeeder
  (root): bookshelf-com.example.bookshelf.BookshelfProperties
  (root): bookshelfApplication
  (root): startupReport
  repository: inMemoryBookRepository
  service: bookService
  service: consoleNotifier
  service: emailNotifier
  web: bookController
  web: helloController
[email to librarian@example.com] bookshelf started with 3 books
```

The `dev` rule still works, now enforced by the service:

```text
$ curl -s 'localhost:8080/books?limit=3'
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008}]
```

With no profile, the API answers exactly as in lessons 38 and 39. The JSON is the same because `BookResponse` has the same four fields:

```text
$ curl -s localhost:8080/hello
Hello from bookshelf! 3 books on the shelf.
$ curl -s 'localhost:8080/books?author=bloch'
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}]
$ curl -i -s localhost:8080/books/2
HTTP/1.1 200 
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:39:06 GMT

{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008}
```

A client that tries to choose the id, first on create and then on update:

```text
$ curl -i -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"id":99,"title":"Refactoring","author":"Martin Fowler","year":2018}'
HTTP/1.1 201 
Location: /books/4
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:39:06 GMT

{"id":4,"title":"Refactoring","author":"Martin Fowler","year":2018}
$ curl -s localhost:8080/books/99 -o /dev/null -w '%{http_code}\n'
404
$ curl -s -X PUT localhost:8080/books/4 -H 'Content-Type: application/json' -d '{"id":1,"title":"Refactoring (2nd ed.)","author":"Martin Fowler","year":2018}'
{"id":4,"title":"Refactoring (2nd ed.)","author":"Martin Fowler","year":2018}
$ curl -s localhost:8080/books/1
{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}
$ curl -s -X DELETE localhost:8080/books/4 -o /dev/null -w '%{http_code}\n'
204
$ curl -s -X DELETE localhost:8080/books/4 -o /dev/null -w '%{http_code}\n'
404
```

The server's log for those requests:

```text
[notify] added #4 Refactoring
[notify] updated #4 Refactoring (2nd ed.)
[notify] removed #4 Refactoring (2nd ed.)
```

Reading it:

- **`"id":99` was dropped** on the way in: `BookRequest` has no `id`, and the repository assigned 4. There is no book 99.
- **`"id":1` in the PUT body** didn't touch book 1. The id comes from the path only.
- **Same API, new inside.** Clients can't tell that the code was reorganised.

---

## Exercises

Each exercise is its own small Spring Boot 4.2.0 project in [`code/part-3-spring-boot/40-layered-architecture-and-dtos/`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/), with the banner and startup info lines turned off. Exercise 1 is a web app on port 8080. The others have no web server (`spring-boot-starter-jackson` in ex2 and ex5, `spring-boot-starter` in ex3 and ex4, plus `h2` in ex3), so they print and exit.

```bash
cd code/part-3-spring-boot/40-layered-architecture-and-dtos/ex1-follow-a-request
mvn -q package
java -jar target/ex1-follow-a-request-0.0.1-SNAPSHOT.jar
# ...the same in ex2 to ex5, with the arguments shown below
```

### 1. Following one request through the layers: [`ex1-follow-a-request/`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/ex1-follow-a-request/)

Each layer prints what it receives and returns, indented by depth. The response DTO has an `ageInYears` field that `Book` doesn't have; the service computes it from the current year (2026 when captured). The curl side:

```text
$ curl -s localhost:8080/books/1
{"id":1,"title":"Clean Code","year":2008,"ageInYears":18}
$ curl -s -o /dev/null -w '%{http_code}\n' localhost:8080/books/7
404
$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Refactoring","year":2018}'
{"id":2,"title":"Refactoring","year":2018,"ageInYears":8}
$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Time Travel","year":2999}'
{"timestamp":"2026-12-15T01:40:41.824Z","status":500,"error":"Internal Server Error","path":"/books"}
```

The server's console (the stack trace is trimmed):

```text
controller: GET /books/1
   service.find(1)
      repository.findById(1) -> Optional[Book[id=1, title=Clean Code, year=2008]]
controller: -> 200 OK Response[id=1, title=Clean Code, year=2008, ageInYears=18]
controller: GET /books/7
   service.find(7)
      repository.findById(7) -> Optional.empty
controller: -> 404 NOT_FOUND null
controller: POST /books Request[title=Refactoring, year=2018]
   service.add("Refactoring", 2018)
      repository.save(Book[id=null, title=Refactoring, year=2018]) -> Book[id=2, title=Refactoring, year=2018]
controller: -> 201 Response[id=2, title=Refactoring, year=2018, ageInYears=8]
controller: POST /books Request[title=Time Travel, year=2999]
   service.add("Time Travel", 2999)
... ERROR ... : Servlet.service() for servlet [dispatcherServlet] in context with path [] threw exception [Request processing failed: java.lang.IllegalArgumentException: year 2999 is in the future] with root cause

java.lang.IllegalArgumentException: year 2999 is in the future
	at com.example.trace.BookService.add(BookService.java:27) ~[!/:0.0.1-SNAPSHOT]
	at com.example.trace.BookController.create(BookController.java:38) ~[!/:0.0.1-SNAPSHOT]
...
```

Calls go down and results come back up, never sideways. The "no future books" rule throws a plain `IllegalArgumentException` from the service, which knows nothing about HTTP. Nothing maps that exception to a status yet, so the client gets a 500; lesson 43 shows how to turn such a rule into a proper 400.

### 2. What DTOs protect: [`ex2-what-dtos-protect/`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/ex2-what-dtos-protect/)

An `Account(id, username, passwordHash, role)` domain record, a `SignUpRequest(username, password)` and an `AccountResponse(id, username)`. The program uses Spring Boot's `JsonMapper` (the one `@RequestBody` uses in a web app) to play both directions of a request:

```text
$ java -jar target/ex2-what-dtos-protect-0.0.1-SNAPSHOT.jar
--- 1. GET /accounts/1, answered with the domain object
{"id":1,"username":"admin","passwordHash":"4104d36f8da2c254","role":"ADMIN"}
--- 1. GET /accounts/1, answered with AccountResponse
{"id":1,"username":"admin"}

--- 2. POST /accounts with {"id":1,"username":"eve","password":"s3cret","role":"ADMIN"}
read into Account:       Account[id=1, username=eve, passwordHash=null, role=ADMIN]
read into SignUpRequest: SignUpRequest[username=eve, password=s3cret]
service.signUp(...):     Account[id=2, username=eve, passwordHash=1ec1c26b50d5d3c5, role=USER]
response:                {"id":2,"username":"eve"}

FAIL_ON_UNKNOWN_PROPERTIES enabled? false
```

Returning the domain object leaks the password hash. Binding the body into it lets the client make itself an `ADMIN` with the admin's id. With the DTOs, the server picks the id and the role, and the extra JSON properties are silently ignored (the last line shows why).

### 3. Swapping the repository: [`ex3-swap-the-repository/`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/ex3-swap-the-repository/)

One `BookService`, two `BookRepository` implementations: `InMemoryBookRepository` with `@Profile("!jdbc")` and `JdbcBookRepository` with `@Profile("jdbc")`. The JDBC one writes plain JDBC against H2, as in lesson 41, including the `published_year` column:

```text
$ java -jar target/ex3-swap-the-repository-0.0.1-SNAPSHOT.jar
BookService uses: InMemoryBookRepository
  Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
  Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
$ java -jar target/ex3-swap-the-repository-0.0.1-SNAPSHOT.jar --spring.profiles.active=jdbc
BookService uses: JdbcBookRepository
  [jdbc] INSERT INTO book (title, author, published_year) VALUES (?, ?, ?)
  [jdbc] INSERT INTO book (title, author, published_year) VALUES (?, ?, ?)
  [jdbc] SELECT id, title, author, published_year FROM book ORDER BY id
  Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
  Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
```

The storage changed completely and `BookService` didn't change at all. Lesson 42 makes the same move in the bookshelf, with Spring Data JPA instead of hand-written JDBC.

### 4. An upward dependency makes a cycle: [`ex4-dependencies-point-down/`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/ex4-dependencies-point-down/)

`BookService` needs a `BookRepository`. Under the `upward` profile the repository is `UpwardBookRepository`, which takes a `BookService` in its constructor so that it can call the service's `normalize(title)` rule:

```text
$ java -jar target/ex4-dependencies-point-down-0.0.1-SNAPSHOT.jar
titles: [Clean Code, Effective Java]
$ java -jar target/ex4-dependencies-point-down-0.0.1-SNAPSHOT.jar --spring.profiles.active=upward
...
***************************
APPLICATION FAILED TO START
***************************

Description:

The dependencies of some of the beans in the application context form a cycle:

┌─────┐
|  bookService defined in URL [jar:nested:/.../ex4-dependencies-point-down-0.0.1-SNAPSHOT.jar/!BOOT-INF/classes/!/com/example/oneway/BookService.class]
↑     ↓
|  upwardBookRepository defined in URL [jar:nested:/.../ex4-dependencies-point-down-0.0.1-SNAPSHOT.jar/!BOOT-INF/classes/!/com/example/oneway/UpwardBookRepository.class]
└─────┘


Action:

Relying upon circular references is discouraged and they are prohibited by default. Update your application to remove the dependency cycle between beans. As a last resort, it may be possible to break the cycle automatically by setting spring.main.allow-circular-references to true.
```

To build `BookService` Spring needs the repository, and to build the repository it needs `BookService`, so neither can be created first. The "last resort" setting doesn't even help here: with `--spring.main.allow-circular-references=true` the app still fails, now with `Despite circular references being allowed, the dependency cycle between beans could not be broken.` (the setting can only break cycles through field or setter injection, not through constructors). The fix is to respect the direction: the default `InMemoryBookRepository` knows nothing above it, and the service applies `normalize` *before* calling `save`.

### 5. One domain object, several shapes: [`ex5-shaping-responses/`](../../code/part-3-spring-boot/40-layered-architecture-and-dtos/ex5-shaping-responses/)

The domain `Book` was refactored: `author` is now an `Author(firstName, lastName)` record instead of a `String`. `BookResponse` keeps the old JSON, and a smaller `BookSummary(id, title)` serves lists:

```text
$ java -jar target/ex5-shaping-responses-0.0.1-SNAPSHOT.jar
GET /books/1 if the domain object were returned:
  {"id":1,"title":"Effective Java","author":{"firstName":"Joshua","lastName":"Bloch"},"year":2018}
GET /books/1 with BookResponse (same JSON as before the refactoring):
  {"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}
GET /books with BookSummary:
  [{"id":1,"title":"Effective Java"},{"id":2,"title":"Clean Code"}]
```

Without a DTO, an internal refactoring would have changed `"author"` from a string to an object and broken every client. The mapping method absorbs the change instead. Several DTOs per domain object are normal: one shape per use.

---

## Recap

- A **layered architecture** gives each job one home: the **web layer** (`@RestController`, DTOs) translates HTTP, the **service layer** (`@Service`) holds the rules, and the **repository layer** (`@Repository`) stores and finds domain objects.
- **Dependencies point one way**: web → service → repository, and all of them → domain. An upward dependency creates a cycle that Spring refuses to start with.
- The service depends on the **`BookRepository` interface**, not on `InMemoryBookRepository`. Its Spring Data-style method names prepare lesson 42, where JPA replaces the in-memory class and the service keeps calling (almost) the same repository methods.
- The service speaks **domain objects** and knows nothing of `ResponseEntity`, JSON or DTOs; "not found" comes back as an empty `Optional` or `false`, and the controller turns it into a 404.
- **DTOs** (`BookRequest`, `BookResponse`) are records that define the API's JSON. They block over-posting (no `id` in the request; Jackson 3 ignores unknown properties by default), hide internal fields, and keep the JSON stable when the domain changes.
- The **controller does the mapping** (`BookResponse.from(book)`), so the service has no imports from the web package.
- The bookshelf's HTTP API, settings and profiles behave exactly as in lesson 39; only the inside was reorganised.

---

<!-- nav -->
[← 39 — Configuration & profiles](39-configuration-and-profiles.md) · [📋 Roadmap](../ROADMAP.md) · [41 — Databases: SQL & JDBC →](41-sql-and-jdbc.md)
<!-- /nav -->
