# 44 — Testing Spring Boot Apps

<!-- nav -->
[← 43 — Validation & error handling](43-validation-and-error-handling.md) · [📋 Roadmap](../ROADMAP.md) · [45 — Getting ready for production (Actuator, executable jar, prod config) →](45-getting-ready-for-production.md)
<!-- /nav -->

> **Goal:** Give the bookshelf a real test suite, and know which kind of test to write: a plain unit test with Mockito for the service, a `@WebMvcTest` slice for the controller, a `@DataJpaTest` slice for the repository, and one `@SpringBootTest` that starts the whole app on a random port and calls it over real HTTP.

## Where we are

[Lesson 29](../part-2-ecosystem/29-unit-testing-with-junit.md) taught JUnit and AssertJ on plain classes, and [lesson 34](34-ioc-and-dependency-injection.md) showed the payoff of constructor injection: a test can hand `BookService` a hand-written **fake** instead of the real repository. Since lesson 36, the bookshelf has had exactly one test, the one Spring Initializr generated: `BookshelfApplicationTests`, a `@SpringBootTest` class with one empty `contextLoads()` method. It starts the whole application and checks nothing else. This lesson replaces it with 14 tests in four classes, each testing one layer the cheapest way that still tells the truth.

---

## The test pyramid

Tests differ in what they run. A unit test of `BookService` runs a few methods in memory; an end-to-end test starts Tomcat, Hibernate and H2 and sends HTTP requests. The more real parts a test uses, the more bugs it can catch, but the slower it is and the harder it is to tell *where* a failure comes from. The usual advice is a pyramid: many small tests at the bottom, few big ones at the top.

```mermaid
flowchart TB
    E2E["end-to-end: @SpringBootTest + random port<br/>whole app, real HTTP, real database<br/>few, seconds to start"]
    SLICE["slice tests: @WebMvcTest, @DataJpaTest<br/>one layer with real Spring parts<br/>some, under a second each"]
    UNIT["unit tests: plain JUnit + Mockito<br/>one class, no Spring at all<br/>many, milliseconds"]
    E2E --- SLICE --- UNIT
```

For the bookshelf, that means:

| Layer | What could go wrong | Test | Spring started? |
| --- | --- | --- | --- |
| `BookService` | the rules: max-limit, not found, notifications | unit test + Mockito | no |
| `BookController` + `ApiExceptionHandler` | URLs, status codes, JSON, validation, problem details | `@WebMvcTest` | the MVC part only |
| `BookRepository` | the derived query and the `@Query` | `@DataJpaTest` | the JPA part only |
| all of it together | wiring, configuration, real HTTP | `@SpringBootTest(RANDOM_PORT)` | everything |

---

## The test dependencies in Boot 4

Spring Boot 4 moved the test slices out of its big `spring-boot-test-autoconfigure` jar into one test module per technology, with a matching **test starter** for each main starter. The bookshelf's `pom.xml` now has two test starters, both with versions from the 4.2.0 parent:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId> <artifactId>spring-boot-starter-webmvc-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId> <artifactId>spring-boot-starter-data-jpa-test</artifactId>
    <scope>test</scope>
</dependency>
```

The first was already there from Initializr. `mvn dependency:tree` shows what they bring (trimmed):

```text
[INFO] +- org.springframework.boot:spring-boot-starter-webmvc-test:jar:4.2.0:test
[INFO] |  +- org.springframework.boot:spring-boot-starter-jackson-test:jar:4.2.0:test
[INFO] |  +- org.springframework.boot:spring-boot-starter-test:jar:4.2.0:test
...
[INFO] |  |  +- org.assertj:assertj-core:jar:3.27.7:test
...
[INFO] |  |  +- org.junit.jupiter:junit-jupiter:jar:6.1.3:test
...
[INFO] |  |  +- org.mockito:mockito-core:jar:5.24.0:test
...
[INFO] |  |  +- org.springframework:spring-test:jar:7.1.0:test
[INFO] |  +- org.springframework.boot:spring-boot-webmvc-test:jar:4.2.0:test
[INFO] |  \- org.springframework.boot:spring-boot-resttestclient:jar:4.2.0:test
[INFO] \- org.springframework.boot:spring-boot-starter-data-jpa-test:jar:4.2.0:test
...
[INFO]    \- org.springframework.boot:spring-boot-data-jpa-test:jar:4.2.0:test
[INFO]       \- org.springframework.boot:spring-boot-jpa-test:jar:4.2.0:test
```

`spring-boot-starter-test` is the common base: JUnit 6, AssertJ, Mockito, JsonPath and Spring's own `spring-test`. The packages moved with the modules, so imports from Boot 3 tutorials no longer compile:

| What | Boot 4.2 (this course) | Boot 3 |
| --- | --- | --- |
| `@WebMvcTest`, `@AutoConfigureMockMvc` | `org.springframework.boot.webmvc.test.autoconfigure` | `org.springframework.boot.test.autoconfigure.web.servlet` |
| `@DataJpaTest` | `org.springframework.boot.data.jpa.test.autoconfigure` | `org.springframework.boot.test.autoconfigure.orm.jpa` |
| `TestEntityManager` | `org.springframework.boot.jpa.test.autoconfigure` | `org.springframework.boot.test.autoconfigure.orm.jpa` |
| replace a bean with a mock | `@MockitoBean` (`org.springframework.test.context.bean.override.mockito`, from Spring Framework) | `@MockBean` (Boot; deprecated in 3.4, gone in 4) |
| HTTP client for tests | `RestTestClient` (Spring Framework 7) | `TestRestTemplate` (deprecated for removal since Boot 4.2.0) |

`@SpringBootTest` itself stays in `org.springframework.boot.test.context`.

### One more pom change: Mockito as an agent

On JDK 25, the first `mvn test` printed this before the first mock was created:

```text
Mockito is currently self-attaching to enable the inline-mock-maker. This will no longer work in future releases of the JDK. Please add Mockito as an agent to your build as described in Mockito's documentation: https://javadoc.io/doc/org.mockito/mockito-core/latest/org.mockito/org/mockito/Mockito.html#0.3
...
WARNING: Dynamic loading of agents will be disallowed by default in a future release
```

Mockito's default mock maker rewrites classes that are already loaded (that's how it can mock even final classes), which needs a **Java agent**. Since JDK 21, loading an agent into a running JVM prints this warning and is being phased out, so the pom follows Mockito's documentation and passes the agent on the test JVM's command line, before anything runs. The `properties` goal of `maven-dependency-plugin` sets a property named `org.mockito:mockito-core:jar` to the jar's path; surefire uses it. `-Xshare:off` is cosmetic: it turns off class-data sharing, which hides one more harmless line (`OpenJDK 64-Bit Server VM warning: Sharing is only supported for boot loader classes because bootstrap classpath has been appended`). Both plugin versions come from the parent:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId> <artifactId>maven-dependency-plugin</artifactId>
    <executions><execution><goals><goal>properties</goal></goals></execution></executions>
</plugin>
<plugin>
    <groupId>org.apache.maven.plugins</groupId> <artifactId>maven-surefire-plugin</artifactId>
    <configuration><argLine>-javaagent:${org.mockito:mockito-core:jar} -Xshare:off</argLine></configuration>
</plugin>
```

---

## Unit tests with Mockito

`BookService` needs a `BookRepository`, a `Notifier` and `BookshelfProperties`, all through its constructor. A unit test creates them itself, with no Spring at all. Lesson 34's way is a hand-written fake per dependency. That works well for the tiny `Notifier` interface, but `BookRepository` extends `JpaRepository`, which declares dozens of methods; a fake would have to implement all of them.

**Mockito** creates such stand-ins at runtime. A **mock** implements the interface, answers every call with a default (`null`, `0`, `false`, an empty list) until told otherwise, and records every call, so the test can check them afterwards. The three verbs:

| Mockito | Meaning |
| --- | --- |
| `@Mock BookRepository repository;` | create a mock (with `@ExtendWith(MockitoExtension.class)`) |
| `when(repository.findById(99L)).thenReturn(Optional.empty());` | **stub**: "if called like this, answer that" |
| `verify(repository).save(any(Book.class));` | **verify**: "this call must have happened" |

[`BookServiceTest`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/service/BookServiceTest.java) uses both kinds of stand-in: a Mockito mock for the repository and lesson 34's [`RecordingNotifier`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/service/RecordingNotifier.java) fake for the notifier:

```java
@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    BookRepository repository;

    RecordingNotifier notifier;
    BookService service;

    @BeforeEach
    void setUp() {
        notifier = new RecordingNotifier();
        BookshelfProperties properties = new BookshelfProperties("hi", 2, false); // max-limit 2
        service = new BookService(repository, notifier, properties);
    }

    @Test
    void addSavesABookWithoutIdAndNotifies() {
        when(repository.save(any(Book.class))).thenReturn(new Book(7L, "Refactoring", "Martin Fowler", 2018));

        Book saved = service.add("Refactoring", "Martin Fowler", 2018);

        ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().id()).isNull(); // the database assigns the id, not the caller
        assertThat(saved.id()).isEqualTo(7L);
        assertThat(notifier.messages).containsExactly("added #7 Refactoring");
    }
}
```

An **`ArgumentCaptor`** catches the argument of a recorded call, here the `Book` handed to `save`, so the test can check it. The other three tests check the max-limit rule (`list(null, 50)` returns 2 books), the `BookNotFoundException` message, and that deleting an unknown id calls neither `delete` (`verify(repository, never()).delete(any())`) nor the notifier. `BookshelfProperties` is a record, so the test simply creates one with `new`.

Mock or fake? A fake is plain code anyone can read, best for small interfaces you use in many tests. A mock is quicker for big interfaces and for checking *that* something was called (`verify`, `never()`). Avoid mocking complex types you don't own (mocking Hibernate's `EntityManager` mostly tests your guesses about Hibernate); test that with the real thing, in a slice. [Exercise 1](#1-mockito-on-its-own-ex1-mockito) shows more of Mockito, including what a failed `verify` reports.

## Slices: only part of the application

A unit test can't tell whether `/books/99` really becomes a 404 with `application/problem+json`: that's Spring MVC's routing, Jackson and `ApiExceptionHandler` working together. Starting the whole application for that is slow and drags in the database. A **test slice** starts a Spring context with only the beans one layer needs.

```mermaid
flowchart LR
    subgraph WEB["@WebMvcTest"]
        W1["controllers"]
        W2["@ControllerAdvice"]
        W3["MVC + Jackson"]
        W4["MockMvc / MockMvcTester"]
    end
    subgraph JPA["@DataJpaTest"]
        J1["entities"]
        J2["Spring Data repositories"]
        J3["Hibernate + DataSource"]
        J4["TestEntityManager"]
    end
    subgraph FULL["@SpringBootTest"]
        F1["every bean of the app"]
    end
    NOT["not in a slice:<br/>@Service, @Component,<br/>CommandLineRunner beans"]
    WEB -.- NOT
    JPA -.- NOT
```

[Exercise 3](#3-what-each-slice-loads-ex3-slices) prints which beans each kind of test really gets: the web slice had 127 beans, the JPA slice 80 and the full context 225.

### `@WebMvcTest`: the web layer

[`BookControllerTest`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/web/BookControllerTest.java) loads `BookController` plus every `@ControllerAdvice` (so `ApiExceptionHandler` is there), but no `BookService`. The controller's constructor needs one, so the test supplies a mock with **`@MockitoBean`**: a Mockito mock registered as a bean in the test's context.

```java
@WebMvcTest(BookController.class)
class BookControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    BookService service;

    @Test
    void unknownIdIsA404Problem() {
        when(service.find(99)).thenThrow(new BookNotFoundException(99));

        assertThat(mvc.get().uri("/books/99"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().isLenientlyEqualTo("""
                        {"title":"Book not found","status":404,"detail":"no book with id 99"}""");
    }

    @Test
    void invalidBookIsA400WithFieldErrorsAndNeverReachesTheService() {
        assertThat(mvc.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"","author":"Martin Fowler","year":1200}"""))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().isLenientlyEqualTo("""
                        {"status":400,"errors":{"title":"must not be blank",
                         "year":"must be greater than or equal to 1450"}}""");

        verifyNoInteractions(service);
    }
}
```

**`MockMvcTester`** (Spring Framework 6.2+) sends a request straight to the `DispatcherServlet`, without Tomcat and without a network, and checks the response with AssertJ. `isLenientlyEqualTo` compares JSON but ignores members the expected text leaves out, like `detail` in the 400 case. `verifyNoInteractions(service)` proves lesson 43's claim that an invalid body never reaches the service. Three more tests cover a 200 with JSON, `201` with `Location: /books/4`, and `204` for `DELETE`. The older `MockMvc` API (`perform(...).andExpect(...)`) does the same; [exercise 2](#2-mockmvc-and-mockmvctester-ex2-mockmvc) shows both.

Without `@MockitoBean`, the slice fails to start, because nothing provides the controller's dependency. In exercise 3's project it said:

```text
Caused by: org.springframework.beans.factory.NoSuchBeanDefinitionException: No qualifying bean of type 'com.example.slices.NoteService' available: expected at least 1 bean which qualifies as autowire candidate. Dependency annotations: {}
```

### `@DataJpaTest`: the repository

[`BookRepositoryTest`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/repository/BookRepositoryTest.java) gets the real `BookRepository` that Spring Data generates, Hibernate, and an in-memory database. No `BookSeeder` runs, so the table starts empty and each test puts in exactly the rows it needs, with **`TestEntityManager`** (a small helper around JPA's `EntityManager`):

```java
@DataJpaTest
class BookRepositoryTest {

    @Autowired
    BookRepository repository;

    @Autowired
    TestEntityManager entityManager;

    @BeforeEach
    void insertBooks() {
        entityManager.persist(new Book(null, "Effective Java", "Joshua Bloch", 2018));
        entityManager.persist(new Book(null, "Java Puzzlers", "Joshua Bloch", 2005));
        entityManager.persist(new Book(null, "Clean Code", "Robert C. Martin", 2008));
        entityManager.persist(new Book(null, "Clean Architecture", "Robert C. Martin", 2017));
        entityManager.flush(); // send the INSERTs now
    }

    @Test
    void derivedQueryFindsByAuthorIgnoringCase() {
        assertThat(repository.findByAuthorContainingIgnoreCaseOrderById("BLOCH"))
                .extracting(Book::title)
                .containsExactly("Effective Java", "Java Puzzlers");
    }
}
```

A second test checks the `@Query` method (`searchByTitle("clean")` gives `Clean Architecture`, `Clean Code`), and a third that `count()` is 4 in every test. That holds because **`@DataJpaTest` is `@Transactional`**: each test method runs in a transaction that is rolled back at the end, so no test sees another's rows.

```mermaid
sequenceDiagram
    participant J as JUnit
    participant TX as test transaction
    participant DB as in-memory H2
    J->>TX: begin (before @BeforeEach)
    J->>DB: @BeforeEach: 4 INSERTs
    J->>DB: test: SELECT ... where upper(author) like ...
    J->>TX: rollback (after the test)
    Note over DB: table empty again for the next test
```

The test log shows two more things the slice does: it swaps the application's `DataSource` for a fresh embedded one, and it turns SQL logging on (`@DataJpaTest(showSql = ...)` defaults to `true`):

```text
... INFO ... beddedDataSourceBeanFactoryPostProcessor : Replacing 'dataSource' DataSource bean with embedded version
...
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where lower(b1_0.title) like lower(('%'||?||'%')) escape '' order by b1_0.title
```

So the `@Query` from lesson 42 is checked against a real database with real SQL, which a mock never could. [Exercise 4](#4-the-jpa-slice-up-close-ex4-data-jpa) shows the rollback, a unique-constraint error and loading rows from an SQL script.

## `@SpringBootTest`: the whole application

At the top of the pyramid, **`@SpringBootTest`** starts the same context as `java -jar`: every bean, `BookSeeder` with its 3 books, the real H2 database. By default the web environment is `MOCK`: no server; add `@AutoConfigureMockMvc` to send requests with MockMvc (exercise 5 does). With **`webEnvironment = RANDOM_PORT`**, Boot starts the embedded Tomcat on a free port, so the test is a real HTTP client and never collides with anything on 8080.

[`BookApiEndToEndTest`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/BookApiEndToEndTest.java) uses **`RestTestClient`**, new in Spring Framework 7: a test client with built-in expectations, which here sends real requests over the network. `@AutoConfigureRestTestClient` creates one already pointed at `http://localhost:<port>` (without it, injecting the field fails with `No qualifying bean of type 'org.springframework.test.web.servlet.client.RestTestClient' available`):

```java
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class BookApiEndToEndTest {

    @Autowired
    RestTestClient client;

    @Test
    void createReadDelete() {
        BookResponse created = client.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new BookRequest("Refactoring", "Martin Fowler", 2018))
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().valueEquals("Location", "/books/4")
                .expectBody(BookResponse.class)
                .returnResult().getResponseBody();
        assertThat(created.title()).isEqualTo("Refactoring");

        client.get().uri("/books/{id}", created.id()).exchange().expectStatus().isOk();
        client.delete().uri("/books/{id}", created.id()).exchange().expectStatus().isNoContent();
        client.get().uri("/books/{id}", created.id()).exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
                .expectBody().jsonPath("$.detail").isEqualTo("no book with id 4");
    }
}
```

`BookRequest` goes out as JSON and `BookResponse` comes back from JSON, both through Jackson, as for any client. The second test prints the port (injected with `@LocalServerPort int port`), reads seeded book 1 and compares it with `new BookResponse(1L, "Effective Java", "Joshua Bloch", 2018)`.

```mermaid
flowchart LR
    MT["MockMvcTester<br/>(@WebMvcTest)"] -- "method call,<br/>no network" --> DS["DispatcherServlet"]
    RT["RestTestClient<br/>(RANDOM_PORT)"] -- "real HTTP on<br/>localhost:random" --> TC["Tomcat"]
    TC --> DS
    DS --> C["BookController"]
    C --> SV["BookService: mock in the slice,<br/>real in the full test"]
```

This test is the only one that proves the pieces fit: the real service with the real repository, transactions, configuration and the seed data. It's also the slowest, and a failure only says *something* broke. Hence few of them.

### Spring reuses contexts

Starting a context is the expensive part, so Spring's test framework **caches** contexts: a test class with exactly the same configuration (annotations, properties, mocked beans, profiles) as an earlier one in the same `mvn test` run gets the same context back, server included. A different set of `@MockitoBean` fields, properties or profiles makes a new one. [Exercise 5](#5-the-full-context-ex5-full-context) shows two classes sharing one Tomcat on the same port.

---

## Full example: the bookshelf's test suite

[`bookshelf/`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/) starts as a copy of lesson 43's project. `src/main` is unchanged; all new code is in `src/test/java`.

| File | Change |
| --- | --- |
| [`pom.xml`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/pom.xml) | `+ spring-boot-starter-data-jpa-test`; Mockito agent for surefire |
| `BookshelfApplicationTests` | removed (the end-to-end test starts the context too) |
| [`service/BookServiceTest`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/service/BookServiceTest.java), [`RecordingNotifier`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/service/RecordingNotifier.java) | **new**: 4 unit tests |
| [`web/BookControllerTest`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/web/BookControllerTest.java) | **new**: 5 web-slice tests |
| [`repository/BookRepositoryTest`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/repository/BookRepositoryTest.java) | **new**: 3 JPA-slice tests |
| [`BookApiEndToEndTest`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf/src/test/java/com/example/bookshelf/BookApiEndToEndTest.java) | **new**: 2 end-to-end tests |

### Running it

```bash
cd code/part-3-spring-boot/44-testing-spring-boot-apps/bookshelf
mvn test
```

(`mvn test -Dtest=BookControllerTest` runs one class only.) The output of `mvn test` (here and in the exercises, Maven output is trimmed to the relevant lines, marked `...`):

```text
[INFO] --- surefire:3.6.1:test (default-test) @ bookshelf ---
...
[INFO] Running com.example.bookshelf.BookApiEndToEndTest
... INFO ... o.s.boot.tomcat.TomcatWebServer          : Tomcat started on port 36401 (http) with context path '/'
... INFO ... c.example.bookshelf.BookApiEndToEndTest  : Started BookApiEndToEndTest in 6.156 seconds (process running for 7.73)
... INFO ... com.example.bookshelf.BookSeeder         : seeded 3 books
...
end-to-end test against port 36401
...
[notify] added #4 Refactoring
[notify] removed #4 Refactoring
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 7.543 s -- in com.example.bookshelf.BookApiEndToEndTest
[INFO] Running com.example.bookshelf.service.BookServiceTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.313 s -- in com.example.bookshelf.service.BookServiceTest
[INFO] Running com.example.bookshelf.repository.BookRepositoryTest
...
... INFO ... c.e.b.repository.BookRepositoryTest      : Started BookRepositoryTest in 0.372 seconds (process running for 9.295)
...
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.550 s -- in com.example.bookshelf.repository.BookRepositoryTest
[INFO] Running com.example.bookshelf.web.BookControllerTest
...
... INFO ... c.e.bookshelf.web.BookControllerTest     : Started BookControllerTest in 0.69 seconds (process running for 10.168)
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.041 s -- in com.example.bookshelf.web.BookControllerTest
...
[INFO] Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
...
[INFO] BUILD SUCCESS
...
[INFO] Total time:  15.388 s
```

Reading it:

- **Three Spring contexts** were started, one per Spring test class. The first took 6.2 seconds (it also paid for loading Hibernate and Tomcat classes into the JVM); the slices took under a second each. **`BookServiceTest`** started none: 4 tests in 0.31 seconds.
- The port (36401) is different in every run. The `[notify]` lines come from the real `ConsoleNotifier`: in the end-to-end test nothing is mocked. The web slice has no `Tomcat started` line.
- `mvn package` runs the same tests before building the jar, and stops if one fails (lesson 28's lifecycle).

---

## Exercises

Each exercise is its own small Spring Boot 4.2.0 project in [`code/part-3-spring-boot/44-testing-spring-boot-apps/`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/), with the same Mockito agent setup as the bookshelf. They only have tests; nothing listens on a fixed port.

```bash
cd code/part-3-spring-boot/44-testing-spring-boot-apps/ex1-mockito
mvn test
# ...the same in ex2-mockmvc, ex3-slices, ex4-data-jpa, ex5-full-context
```

### 1. Mockito on its own: [`ex1-mockito/`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/ex1-mockito/)

A `CheckoutService` with two interfaces, `Inventory` and `PaymentGateway`, tested with `@Mock` and `@InjectMocks` (Mockito calls the constructor). The only dependency is `spring-boot-starter-test`; no Spring context starts. Tests cover stubbing, `thenThrow`, `verify` with `times(2)` and `never()`, `verifyNoInteractions`, the call order with `InOrder`, and an `ArgumentCaptor`:

```text
[INFO] Running com.example.shop.CheckoutServiceTest
mock:              inventory
stock("any"):      0
charge("ann", 5):  null
captured amount:   6000
failed verify says:
Wanted but not invoked:
payments.charge("dee", 5000);
-> at com.example.shop.CheckoutServiceTest.lambda$whatAFailedVerifyLooksLike$0(CheckoutServiceTest.java:105)

However, there was exactly 1 interaction with this mock:
payments.charge("dee", 4500);
-> at com.example.shop.CheckoutService.buy(CheckoutService.java:20)
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.832 s -- in com.example.shop.CheckoutServiceTest
```

An unstubbed mock answers `0` and `null`, and prints as its field name. The last test catches a failing `verify` on purpose to print its message: the expected call, and the call that really happened with its line number.

### 2. MockMvc and MockMvcTester: [`ex2-mockmvc/`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/ex2-mockmvc/)

The same `GET /greet?name=Ann` tested twice: `ClassicMockMvcTest` with `MockMvc`, `perform(get(...))`, `andExpect(status().isOk())` and `jsonPath("$.name").value("Ann")`; `MockMvcTesterTest` with `assertThat(mvc.get()...)` and `isStrictlyEqualTo`. The classic test also calls `andDo(print())`, which writes the whole exchange:

```text
MockHttpServletRequest:
      HTTP Method = GET
...
MockHttpServletResponse:
           Status = 200
...
          Headers = [Content-Type:"application/json"]
     Content type = application/json
             Body = {"name":"Ann","text":"Hi Ann (from a mock)"}
...
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 3.246 s -- in com.example.greet.ClassicMockMvcTest
[INFO] Running com.example.greet.MockMvcTesterTest
failed check says:
expected: "Hello, Ann!"
 but was: "Hi Ann"
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.198 s -- in com.example.greet.MockMvcTesterTest
```

`Hi Ann (from a mock)` proves the controller got the `@MockitoBean`, not the real `GreetingService`. Both styles also check that a missing `name` is a 400. The failure message comes from AssertJ, as in lesson 29.

### 3. What each slice loads: [`ex3-slices/`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/ex3-slices/)

An app with one bean of each kind (controller, service, Spring Data repository, `CommandLineRunner`). Three test classes ask their context which of them exist, and whether the service is a mock:

```text
[INFO] Running com.example.slices.JpaSliceTest
...
@DataJpaTest
    NoteController  -
    NoteService     -
    NoteRepository  loaded
    WelcomeRunner   -
    beans in total: 80
...
[INFO] Running com.example.slices.FullContextTest
    (WelcomeRunner ran)
@SpringBootTest
    NoteController  loaded
    NoteService     loaded
    NoteRepository  loaded
    WelcomeRunner   loaded
    beans in total: 225
...
[INFO] Running com.example.slices.WebSliceTest
@WebMvcTest
    NoteController  loaded
    NoteService     mock
    NoteRepository  -
    WelcomeRunner   -
    beans in total: 127
```

Only the full context runs the `CommandLineRunner`, which is why the bookshelf's slices have no seed data. The `NoSuchBeanDefinitionException` shown in the `@WebMvcTest` section came from a scratch copy of `WebSliceTest` without its `@MockitoBean`.

### 4. The JPA slice up close: [`ex4-data-jpa/`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/ex4-data-jpa/)

An `Author` entity with a unique `name`. The four tests run in a fixed order (`@TestMethodOrder` with `@Order`) so that each can show what the previous one left behind; `showSql = false` keeps the output short:

```text
[INFO] Running com.example.authors.AuthorRepositoryTest
test 1: saved id 1, count 1
test 2: count at start 0
test 2: saved id 2
... WARN ... org.hibernate.orm.jdbc.error             : HHH000247: ErrorCode: 23505, SQLState: 23505
... WARN ... org.hibernate.orm.jdbc.error             : Unique index or primary key violation: "PUBLIC.CONSTRAINT_7 INDEX PUBLIC.CONSTRAINT_INDEX_7 ON PUBLIC.AUTHOR(NAME NULLS FIRST) VALUES ( /* 3 */ 'Brian Goetz' )"; SQL statement:
insert into author (name,id) values (?,default) [23505-252]
test 3: DataIntegrityViolationException, caused by org.hibernate.exception.ConstraintViolationException
test 4: count 3
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 5.000 s -- in com.example.authors.AuthorRepositoryTest
```

Test 1's row is gone in test 2 (rolled back), but the id went on to 2: the database doesn't hand out an identity value twice, even after a rollback. A duplicate name surfaces as Spring's `DataIntegrityViolationException`. Test 4 loads its rows with `@Sql("/three-authors.sql")`, which runs inside the test's transaction and is rolled back too.

### 5. The full context: [`ex5-full-context/`](../../code/part-3-spring-boot/44-testing-spring-boot-apps/ex5-full-context/)

`GET /today` returns a greeting from `app.greeting` and the date from a `Clock` bean. `FixedClockTest` uses the full context without a server (`@SpringBootTest` + `@AutoConfigureMockMvc`), sets `app.greeting` with `properties = ...`, and replaces the `Clock` with **`@TestBean`** (Spring Framework 6.2+; the bean comes from a static method of the same name). `RandomPortTest` and `RandomPortAgainTest` have identical annotations: `RANDOM_PORT`, `@ActiveProfiles("test")` (which loads `src/test/resources/application-test.properties`), and the JDK's `HttpClient` from lesson 32:

```text
[INFO] Running com.example.today.RandomPortTest
RandomPortTest      context 10afe71a, port 37185
    200 Hello from the test profile. Today is 2026-12-14.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 3.350 s -- in com.example.today.RandomPortTest
[INFO] Running com.example.today.RandomPortAgainTest
RandomPortAgainTest context 10afe71a, port 37185
    200 Hello from the test profile. Today is 2026-12-14.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.041 s -- in com.example.today.RandomPortAgainTest
[INFO] Running com.example.today.FixedClockTest
FixedClockTest      context 69ab2d6a
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.571 s -- in com.example.today.FixedClockTest
```

The second class got the same context (same identity hash) and the same server on the same port, in 0.04 seconds instead of 3.4. `FixedClockTest` has other properties and a replaced bean, so it got a new context; it asserts `Hi from a test. Today is 2026-01-01.`, which holds on any day. The random-port tests print the real date of the run, in the machine's time zone.

## Recap

- **Test pyramid**: many fast unit tests, some slice tests, few end-to-end tests. Each layer is tested the cheapest way that still tells the truth.
- **Unit tests** need no Spring: construct the class yourself. **Mockito** makes stand-ins: `@Mock`, `when(...).thenReturn/thenThrow`, `verify(...)`, `never()`, `ArgumentCaptor`. Hand-written **fakes** (lesson 34) stay fine for small interfaces.
- **Boot 4 test starters**: `spring-boot-starter-test` (JUnit 6, AssertJ, Mockito, spring-test) plus one per technology, such as `spring-boot-starter-webmvc-test` and `spring-boot-starter-data-jpa-test`. Packages moved, e.g. `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`.
- On JDK 21+, load Mockito as a `-javaagent` in surefire's `argLine` instead of letting it attach itself.
- **`@WebMvcTest`**: controllers, advice and MVC only; dependencies come from **`@MockitoBean`** (`@MockBean` is gone). Test with **`MockMvcTester`** (AssertJ) or `MockMvc`; no server, no network.
- **`@DataJpaTest`**: entities, repositories, Hibernate and an embedded database; each test is rolled back; `TestEntityManager` and `@Sql` set up rows. Real SQL, so `@Query` methods are really checked.
- **`@SpringBootTest`** starts everything; `RANDOM_PORT` adds a real Tomcat on a free port, `@LocalServerPort` tells the test which. Call it with **`RestTestClient`** (`@AutoConfigureRestTestClient`) or any HTTP client; `TestRestTemplate` is deprecated in Boot 4.2.
- Test contexts are **cached** by configuration; every different property, profile or `@MockitoBean` costs a new context.

---

<!-- nav -->
[← 43 — Validation & error handling](43-validation-and-error-handling.md) · [📋 Roadmap](../ROADMAP.md) · [45 — Getting ready for production (Actuator, executable jar, prod config) →](45-getting-ready-for-production.md)
<!-- /nav -->
