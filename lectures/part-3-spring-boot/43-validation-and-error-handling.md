# 43 — Validation and Error Handling

<!-- nav -->
[← 42 — ORM & Spring Data JPA](42-orm-and-spring-data-jpa.md) · [📋 Roadmap](../ROADMAP.md) · [44 — Testing Spring Boot apps →](44-testing-spring-boot-apps.md)
<!-- /nav -->

> **Goal:** Reject bad input with Bean Validation (`@NotBlank`, `@Size`, `@Min`/`@Max`, `@Valid`), replace "not found" return values with a `BookNotFoundException`, and turn every error into one consistent, safe JSON format: `ProblemDetail` (RFC 9457), written by a `@RestControllerAdvice`.

## Where we are

[Lesson 42](42-orm-and-spring-data-jpa.md) put the bookshelf on a database, but the API still trusts its clients. [Lesson 38](38-spring-mvc-and-rest-controllers.md) noted that a missing title is accepted as `null`, and [lesson 40](40-layered-architecture-and-dtos.md) promised validation annotations on `BookRequest`. Here is what lesson 42's bookshelf does with bad requests (captured from its jar; `LONG` holds 300 `x` characters, made with `LONG=$(printf 'x%.0s' $(seq 1 300))`):

```text
$ curl -i -s localhost:8080/books/99
HTTP/1.1 404 
Content-Length: 0
Date: Tue, 15 Dec 2026 01:59:05 GMT

$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"","author":"  ","year":-5}'
{"id":4,"title":"","author":"  ","year":-5}

$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d "{\"title\":\"$LONG\",\"author\":\"Anon\",\"year\":2020}"
{"timestamp":"2026-12-15T01:59:05.141Z","status":500,"error":"Internal Server Error","path":"/books"}

$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Refactoring","author":"Martin Fowler"}'
{"timestamp":"2026-12-15T01:59:05.162Z","status":400,"error":"Bad Request","path":"/books"}
```

Four problems:

1. **A 404 with an empty body.** No explanation, and a different format from every other error.
2. **Garbage is stored.** A book with an empty title, a blank author and year -5 is now book 4.
3. **A client mistake becomes a 500.** The 300-character title reached the database, which refused it (`VARCHAR(200)`); the log shows `DataIntegrityViolationException: ... Value too long for column "TITLE CHARACTER VARYING(200)"`. A 500 says "the server is broken", which is wrong here.
4. **A 400 that doesn't say what's wrong.** The missing `year` was rejected by Jackson (a missing `int`), but the body only says "Bad Request".

---

## Bean Validation: the idea

Checking input by hand means a wall of `if (title == null || title.isBlank()) ...` in every controller. **Bean Validation** puts the rules on the fields as annotations instead, and one engine checks them all.

It's the same specification/implementation split as JPA and Hibernate in lesson 42:

```mermaid
flowchart TB
    APP["BookRequest<br/>with @NotBlank, @Size, @Min"] --> SPEC["Jakarta Validation API<br/>jakarta.validation, the specification"]
    SPEC --> HV["Hibernate Validator<br/>the implementation"]
    HV --> EL["Expression Language<br/>for message templates"]
    SPRING["Spring MVC @Valid,<br/>@Validated beans and settings"] --> SPEC
```

One starter brings it in. Its version comes from the Spring Boot 4.2.0 parent:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

The jar files it adds to the bookshelf's `BOOT-INF/lib`: `jakarta.validation-api-3.1.1.jar` (the specification), `hibernate-validator-9.1.6.Final.jar` (the implementation), its helper `classmate-1.8.0.jar` and `spring-boot-validation-4.2.0.jar` (Boot's auto-configuration). The Expression Language jar, `tomcat-embed-el-11.0.27.jar`, used to fill in messages such as `size must be between 0 and 200`, was already there through the web starter. Despite the name, Hibernate Validator needs neither a database nor Hibernate ORM.

---

## Constraints on the request DTO

The rules go on `BookRequest`, the type that describes *input* (lesson 40):

```java
public record BookRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 100) String author,
        @NotNull @Min(1450) @Max(2100) Integer year) {
}
```

`200` and `100` match the column lengths of lesson 42's `@Column`, so a title the database would refuse is now refused at the door. 1450 is roughly when printing with movable type began in Europe; 2100 is a generous upper bound.

`year` changed from `int` to `Integer`. An `int` can't be *missing*: depending on the JSON library's settings it would be rejected before validation, or silently become `0`. An `Integer` is `null` when the property is absent, and `@NotNull` reports that with a clear message. The controller still passes `request.year()` to the service's `int` parameter; validation guarantees it's not `null` by then.

The constraints used most, all in `jakarta.validation.constraints`:

| Constraint | Valid when | Typical use |
| --- | --- | --- |
| `@NotNull` | not `null` | any required field |
| `@NotEmpty` | not `null` and length/size above 0 | strings, collections |
| `@NotBlank` | not `null` and contains a non-whitespace character | names, titles |
| `@Size(min, max)` | length (or size) in range | strings, collections |
| `@Min`, `@Max` | number at least / at most the value | counts, years |
| `@Positive`, `@DecimalMin`, `@DecimalMax` | above 0; bounds for `BigDecimal` | amounts, prices |
| `@Pattern(regexp)` | the whole string matches the regex | codes, ISBNs |
| `@Email` | looks like an e-mail address | contact fields |
| `@Past`, `@Future` | date or time before / after now | birthdays, deadlines |

One rule surprises everyone: **only `@NotNull`, `@NotEmpty` and `@NotBlank` reject `null`**. All the others treat `null` as valid, so "optional, but if present then 13 digits" is just `@Pattern(...)`, and "required, 13 digits" is `@NotNull @Pattern(...)`. [Exercise 1](#1-the-built-in-constraints-ex1-constraints) shows both cases, and the difference between the three "not missing" constraints.

---

## `@Valid`: when the check happens

Annotations alone do nothing. Spring MVC validates a `@RequestBody` only when the parameter is marked **`@Valid`**:

```java
@PostMapping
public ResponseEntity<BookResponse> create(@Valid @RequestBody BookRequest request) { ... }
```

`PUT /books/{id}` gets the same `@Valid`.

The check runs after Jackson has built the record and before the method is called:

```mermaid
sequenceDiagram
    participant C as client
    participant DS as DispatcherServlet
    participant J as Jackson
    participant V as Validator
    participant BC as BookController
    C->>DS: POST /books + JSON
    DS->>J: JSON to BookRequest
    J-->>DS: BookRequest, or 400 for unreadable JSON
    DS->>V: check the constraints (@Valid)
    alt some constraint fails
        V-->>DS: MethodArgumentNotValidException
        DS-->>C: 400 + list of field errors
    else all valid
        DS->>BC: create(request)
        BC-->>C: 201 Created
    end
```

So when validation fails, the service is never called: there's no `INSERT` in the log for the rejected requests. Forgetting `@Valid` is the classic bug, because nothing complains: the request is simply not checked ([exercise 3](#3-where-validation-runs-ex3-where-validation-runs) shows it).

Validation is not the only place where rules live. Bean Validation is for checks that need nothing but the request itself (required, length, range, format). Rules that need data, such as "the title must be unique on the shelf", belong in the service.

---

## Not found: an exception instead of a return value

Lesson 40's `BookService` reported "not found" through its return types: `Optional<Book> find`, `Optional<Book> update`, `boolean delete`. Every controller method then had the same `.orElse(ResponseEntity.notFound().build())`. Now the service throws its own exception:

```java
public class BookNotFoundException extends RuntimeException {
    private final long id;

    public BookNotFoundException(long id) {
        super("no book with id " + id);
        this.id = id;
    }

    public long id() { return id; }
}
```

```java
// BookService
public Book find(long id) {
    return repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
}
// update and delete start with find(id), so they throw for an unknown id too
```

It's **unchecked** (a `RuntimeException`, [lesson 12](../part-1-core-java/12-exceptions.md)), so the methods in between don't need `throws` clauses, and it lives in the `service` package with **no HTTP in it**: the service says *what* went wrong, the web layer decides *which status* that is. The controller methods shrink to the happy path:

```java
@GetMapping("/{id}")
public BookResponse get(@PathVariable long id) {
    return BookResponse.from(service.find(id));
}
```

```mermaid
flowchart LR
    REPO["BookRepository<br/>findById: empty"] --> SVC["BookService.find<br/>throws BookNotFoundException"]
    SVC -- "exception passes through" --> CTRL["BookController.get<br/>no catch"]
    CTRL -- "exception passes through" --> DS["DispatcherServlet"]
    DS -- "looks for a handler" --> ADV["ApiExceptionHandler<br/>@ExceptionHandler"]
    ADV --> RESP["404 + problem JSON"]
```

---

## `@RestControllerAdvice` and `@ExceptionHandler`

An **`@ExceptionHandler`** method says "when this exception type escapes a controller, call me and send what I return". Put such methods in a class marked **`@RestControllerAdvice`** and they apply to *every* controller: one place for all error responses. This is the bookshelf's [`ApiExceptionHandler`](../../code/part-3-spring-boot/43-validation-and-error-handling/bookshelf/src/main/java/com/example/bookshelf/web/ApiExceptionHandler.java), trimmed to the handlers:

```java
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BookNotFoundException.class)
    public ProblemDetail bookNotFound(BookNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Book not found");
        return problem;
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> errors.merge(
                error.getField(), error.getDefaultMessage(), (first, second) -> first + "; " + second));
        ProblemDetail problem = ex.getBody();
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail unexpected(Exception ex) {
        log.error("unexpected error", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Something went wrong on our side.");
    }
}
```

Three kinds of handler:

- **Our own exception** → 404. Its message is safe to show: we wrote it, and it contains only the id the client sent.
- **Spring MVC's own exceptions** come from the base class **`ResponseEntityExceptionHandler`**. It already has a handler for each of them (unreadable JSON, wrong parameter type, missing parameter, unknown path, wrong method, failed `@Valid`, ...), and each answers with a `ProblemDetail`. We override only the `@Valid` one to add the list of field errors. (`@Nullable` is JSpecify's `org.jspecify.annotations.Nullable`, which Spring 7 uses to mark values that may be `null`.)
- **Everything else** → 500 with a fixed message and the full exception in the *log*. More on that below.

When an exception escapes, Spring picks the handler like this:

```mermaid
flowchart TD
    EX["exception escapes a controller method"] --> LOCAL{"@ExceptionHandler for it<br/>in that controller?"}
    LOCAL -- "yes" --> USE1["use it"]
    LOCAL -- "no" --> ADV{"@ExceptionHandler for it<br/>in an advice?"}
    ADV -- "yes" --> USE2["use the one with the closest<br/>exception type"]
    ADV -- "no" --> REST["@ResponseStatus on the class, or<br/>Spring's defaults, then Boot's /error"]
```

"Closest" means the most specific match: a `BookNotFoundException` goes to `bookNotFound`, not to `unexpected(Exception)`, although both would fit. [Exercise 4](#4-four-ways-from-exception-to-status-ex4-exceptions-to-statuses) shows a controller-local handler winning over the advice, and other ways to attach a status to an exception.

---

## `ProblemDetail`: one format for every error (RFC 9457)

Lesson 38's error bodies (`timestamp`, `status`, `error`, `path`) are a Spring Boot convention. **RFC 9457**, "Problem Details for HTTP APIs", is an IETF specification for the same job, and Spring models it as the class **`ProblemDetail`**. The response's `Content-Type` is `application/problem+json`, so a client can tell an error body from a normal one before reading it.

| Member | Meaning | In our responses |
| --- | --- | --- |
| `type` | a URI identifying the kind of problem | not set, so left out of the JSON; RFC 9457 reads a missing `type` as `about:blank`: "nothing beyond the HTTP status" |
| `title` | a short, human-readable summary of the problem type | `"Book not found"`, `"Bad Request"` |
| `status` | the HTTP status code, repeated in the body | `404`, `400` |
| `detail` | an explanation of *this* occurrence | `"no book with id 99"` |
| `instance` | a URI identifying this occurrence | not set |
| anything else | extension members, added with `setProperty` | `"errors": {...}` |

Strictly, RFC 9457 says that with `about:blank` the `title` should be the status phrase (`Not Found`); a custom title like `"Book not found"` is a sign the problem deserves its own `type` URI. `ProblemDetail.forStatusAndDetail(status, detail)` creates a `ProblemDetail`; returning it from an `@ExceptionHandler` sets the response status from it, too. [Exercise 4](#4-four-ways-from-exception-to-status-ex4-exceptions-to-statuses) sets `type` to a documentation URL and adds a `limit` member.

Without writing any advice, Boot can also produce `ProblemDetail` bodies for Spring MVC's own exceptions: `spring.mvc.problemdetails.enabled=true` registers a `ResponseEntityExceptionHandler` for you. The bookshelf doesn't need the property, because its own advice extends that class (and Boot's backs off when one exists).

---

## Don't leak internals

The 500 from the lesson 42 bookshelf had no message and no stack trace in the body, but the *log* line had the SQL, the table and the column. That split is right: the log is for the people who run the service, the response is for anyone on the internet who sends a request.

```mermaid
flowchart LR
    EX["unexpected exception<br/>message: SQL, host names, secrets"] --> H["catch-all<br/>@ExceptionHandler"]
    H -- "full exception + stack trace" --> LOG["server log<br/>for the team"]
    H -- "generic message, status 500" --> CL["HTTP response<br/>for any client"]
```

What a stack trace or exception message can tell an attacker: the frameworks and their versions (for known vulnerabilities), class and package names, SQL and table names (for crafting injection attempts), file paths, internal host names, and sometimes credentials. So:

- **Never** put `ex.getMessage()` of an unexpected exception into a response. A catch-all handler that does `detail = ex.getMessage()` turns every bug into a leak.
- Write your own messages for your own exceptions (`"no book with id 99"`), where you know exactly what they contain.
- Boot's settings `spring.web.error.include-message` and `spring.web.error.include-stacktrace` default to `never`; keep it that way outside development. (In Boot 4 they are under `spring.web.error.*`; the Boot 3 names `server.error.*` have no effect any more, and nothing warns about them at startup.)
- Log the full exception on the server. To connect a user's complaint to a log entry, return an error id and log it with the exception ([exercise 5](#5-dont-leak-the-exception-ex5-dont-leak)).

Bean Validation messages are safe to return: they describe the rule, not the server. They are also translated: Spring passes the request's `Accept-Language` to the validator, so the same invalid book sent with `-H 'Accept-Language: fr'` came back with `"title":"ne doit pas être vide","year":"doit être supérieur ou égal à 1450"`. Without that header, the messages follow the server's default locale (English on the machine used here).

---

## Validating configuration too

[Lesson 39](39-configuration-and-profiles.md) deferred "max-limit must be at least 1" to this lesson. The same annotations work on `@ConfigurationProperties`, with `@Validated` on the class:

```java
@ConfigurationProperties("bookshelf")
@Validated
public record BookshelfProperties(
        @DefaultValue("Hello from bookshelf!") @NotBlank String welcomeMessage,
        @DefaultValue("20") @Min(1) int maxLimit,
        @DefaultValue("true") boolean seedData) {
}
```

A bad value now stops the application at startup, so a misconfigured server is noticed at deploy time, not by the first unlucky user:

```text
$ java -jar target/bookshelf-0.0.1-SNAPSHOT.jar --bookshelf.max-limit=0
...
***************************
APPLICATION FAILED TO START
***************************

Description:

Binding to target com.example.bookshelf.BookshelfProperties failed:

    Property: bookshelf.maxLimit
    Value: "0"
    Origin: "bookshelf.max-limit" from property source "commandLineArgs"
    Reason: must be greater than or equal to 1

...
```

---

## Full example: the bookshelf with validation and problem details

[`bookshelf/`](../../code/part-3-spring-boot/43-validation-and-error-handling/bookshelf/) starts as a copy of lesson 42's project. The URLs, the JSON of successful responses and the seed data are unchanged.

| File | Change |
| --- | --- |
| `pom.xml` | `+ spring-boot-starter-validation` |
| [`BookRequest`](../../code/part-3-spring-boot/43-validation-and-error-handling/bookshelf/src/main/java/com/example/bookshelf/web/BookRequest.java) | constraints; `year` is `Integer` |
| [`BookNotFoundException`](../../code/part-3-spring-boot/43-validation-and-error-handling/bookshelf/src/main/java/com/example/bookshelf/service/BookNotFoundException.java) | **new**, in `service` |
| [`BookService`](../../code/part-3-spring-boot/43-validation-and-error-handling/bookshelf/src/main/java/com/example/bookshelf/service/BookService.java) | `find` and `update` return `Book`, `delete` returns `void`; all three throw for an unknown id |
| [`BookController`](../../code/part-3-spring-boot/43-validation-and-error-handling/bookshelf/src/main/java/com/example/bookshelf/web/BookController.java) | `@Valid` on both request bodies; no more `notFound()` branches |
| [`ApiExceptionHandler`](../../code/part-3-spring-boot/43-validation-and-error-handling/bookshelf/src/main/java/com/example/bookshelf/web/ApiExceptionHandler.java) | **new**, in `web` |
| [`BookshelfProperties`](../../code/part-3-spring-boot/43-validation-and-error-handling/bookshelf/src/main/java/com/example/bookshelf/BookshelfProperties.java) | `@Validated`, `@NotBlank`, `@Min(1)` |

### Running it

```bash
cd code/part-3-spring-boot/43-validation-and-error-handling/bookshelf
mvn -q package
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar
```

`StartupReport` now lists `web: apiExceptionHandler` among the beans. The four requests from the start of the lesson, against the new jar:

```text
$ curl -i -s localhost:8080/books/99
HTTP/1.1 404 
Content-Type: application/problem+json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 02:00:55 GMT

{"detail":"no book with id 99","status":404,"title":"Book not found"}

$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"","author":"  ","year":-5}'
{"detail":"Invalid request content.","status":400,"title":"Bad Request","errors":{"author":"must not be blank","title":"must not be blank","year":"must be greater than or equal to 1450"}}

$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d "{\"title\":\"$LONG\",\"author\":\"Anon\",\"year\":2020}"
{"detail":"Invalid request content.","status":400,"title":"Bad Request","errors":{"title":"size must be between 0 and 200"}}

$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Refactoring","author":"Martin Fowler"}'
{"detail":"Invalid request content.","status":400,"title":"Bad Request","errors":{"year":"must not be null"}}
```

Errors that Spring MVC raises itself now use the same format, through the inherited handlers:

```text
$ curl -s localhost:8080/books/abc
{"detail":"Failed to convert 'id' with value: 'abc'","status":400,"title":"Bad Request"}

$ curl -s localhost:8080/books/search
{"detail":"Required parameter 'title' is not present.","status":400,"title":"Bad Request"}

$ curl -s localhost:8080/authors
{"detail":"No static resource authors.","status":404,"title":"Not Found"}
```

Valid requests behave as in lesson 42 (`POST` still answers `201` with `Location: /books/4`). After that `POST`:

```text
$ curl -s -X PUT localhost:8080/books/4 -H 'Content-Type: application/json' -d '{"title":"Refactoring","author":"","year":1200}'
{"detail":"Invalid request content.","status":400,"title":"Bad Request","errors":{"author":"must not be blank","year":"must be greater than or equal to 1450"}}

$ curl -s -X DELETE localhost:8080/books/4 -w '%{http_code}'
204

$ curl -s -X DELETE localhost:8080/books/4
{"detail":"no book with id 4","status":404,"title":"Book not found"}
```

Reading it:

| Request | Lesson 42 | Lesson 43 |
| --- | --- | --- |
| unknown id | 404, empty body | 404, problem with `detail` |
| empty title, blank author, year -5 | **201, stored** | 400, three field errors |
| 300-character title | **500** (database error) | 400, `title` error |
| missing `year` | 400, no reason given | 400, `year` error |
| `/books/abc`, missing parameter, unknown path | Boot's `timestamp`/`error` JSON | problem JSON |

The invalid requests never reached the service: the server log shows no `INSERT` for them. And the lesson 38 `WARN` lines from `DefaultHandlerExceptionResolver` are gone too, since our advice now handles those exceptions (and doesn't log client mistakes).

---

## Exercises

Each exercise is its own small Spring Boot 4.2.0 project in [`code/part-3-spring-boot/43-validation-and-error-handling/`](../../code/part-3-spring-boot/43-validation-and-error-handling/). Exercises 1 and 2 have only `spring-boot-starter-validation` and print from a `CommandLineRunner`; 3 to 5 are web apps on port 8080, called with `curl` from a second terminal.

```bash
cd code/part-3-spring-boot/43-validation-and-error-handling/ex1-constraints
mvn -q package
java -jar target/ex1-constraints-0.0.1-SNAPSHOT.jar
# ...the same in ex2-custom-constraint, ex3-where-validation-runs, ex4-exceptions-to-statuses, ex5-dont-leak
```

### 1. The built-in constraints: [`ex1-constraints/`](../../code/part-3-spring-boot/43-validation-and-error-handling/ex1-constraints/)

An `Edition` record with constraints on nine fields, including a nested `@Valid Publisher` and `List<@NotBlank String> tags`, checked by calling the injected `Validator` directly:

```text
validator: org.springframework.validation.beanvalidation.LocalValidatorFactoryBean
-- @NotNull vs @NotEmpty vs @NotBlank
null    fails: [notBlank, notEmpty, notNull]
""      fails: [notBlank, notEmpty]
"   "   fails: [notBlank]
"Dune"  fails: []
-- a valid edition
   no violations
-- only the required fields, everything else null
   no violations
-- a bad edition
   contact                  must be a well-formed email address      (was not-an-email)
   isbn                     must be exactly 13 digits                (was 978-0134685991)
   pages                    must be greater than or equal to 1       (was 0)
   price                    must be less than or equal to 999.99     (was 1000.00)
   printRun                 must be greater than 0                   (was -3)
   publishedOn              must be a past date                      (was 2999-01-01)
   publisher.country        size must be between 2 and 2             (was USA)
   publisher.name           must not be blank                        (was )
   tags                     size must be between 0 and 3             (was [java,  , a, b])
   tags[1].<list element>   must not be blank                        (was  )
   title                    size must be between 2 and 40            (was X)
```

The sparse edition passes although `isbn`, `contact` and `publishedOn` are `null`: only the "not missing" constraints reject `null`. Paths such as `publisher.name` and `tags[1]` show `@Valid` cascading into the nested record and the constraint inside `List<...>` checking each element.

### 2. A custom constraint: [`ex2-custom-constraint/`](../../code/part-3-spring-boot/43-validation-and-error-handling/ex2-custom-constraint/)

`@Isbn13` is a constraint annotation (lesson 19) with `@Constraint(validatedBy = Isbn13Validator.class)`; the validator checks the ISBN check digit, something a regex can't do. `@NotInFuture` gets a `Clock` bean injected into its validator's constructor (fixed to 2026 here). The title uses a message template with `{min}`, `{max}` and `${validatedValue}`:

```text
NewBook[title=Effective Java, isbn=9780134685991, year=2018]
   valid
NewBook[title=Effective Java, isbn=9780134685992, year=2018]
   isbn: is not a valid ISBN-13
NewBook[title=Unknown ISBN, isbn=null, year=2026]
   valid
NewBook[title=X, isbn=978013468599, year=2027]
   isbn: is not a valid ISBN-13
   title: must have 2 to 40 characters, 'X' has not
   year: must not be after the current year
```

One wrong digit is enough to fail `@Isbn13`. Its validator returns `true` for `null`, following the convention from exercise 1. Because Spring creates the validators, they can use any bean, like the `Clock` here.

### 3. Where validation runs: [`ex3-where-validation-runs/`](../../code/part-3-spring-boot/43-validation-and-error-handling/ex3-where-validation-runs/)

No advice class, only `spring.mvc.problemdetails.enabled=true`. The endpoints show a body without `@Valid`, one with it, constraints directly on `@RequestParam` and `@PathVariable`, and a `@Validated` service:

```text
$ curl -s -w ' %{http_code}\n' -X POST localhost:8080/without-valid -H 'Content-Type: application/json' -d '{"title":" "}'
{"title":" "} 201

$ curl -s -w ' %{http_code}\n' -X POST localhost:8080/with-valid -H 'Content-Type: application/json' -d '{"title":" "}'
{"detail":"Invalid request content.","status":400,"title":"Bad Request"} 400

$ curl -s -w ' %{http_code}\n' 'localhost:8080/books?limit=500'
{"detail":"Validation failure","status":400,"title":"Bad Request"} 400

$ curl -s -w ' %{http_code}\n' localhost:8080/books/-1
{"detail":"Validation failure","status":400,"title":"Bad Request"} 400

$ curl -s -w ' %{http_code}\n' localhost:8080/shelves/A1
shelf A1 200

$ curl -s -w ' %{http_code}\n' localhost:8080/shelves/BASEMENT
{"timestamp":"2026-12-15T02:03:32.940Z","status":500,"error":"Internal Server Error","path":"/shelves/BASEMENT"} 500
```

Without `@Valid` the blank title is accepted. Constraints on simple parameters (`@Min(1) @Max(50) int limit`, `@Positive long id`) are checked by Spring MVC's built-in method validation, with a `HandlerMethodValidationException`. The service-level check works but throws `jakarta.validation.ConstraintViolationException: label.code: size must be between 0 and 5`, which nothing maps, so it becomes a 500: a reason the bookshelf validates at the web boundary.

### 4. Four ways from exception to status: [`ex4-exceptions-to-statuses/`](../../code/part-3-spring-boot/43-validation-and-error-handling/ex4-exceptions-to-statuses/)

`@ResponseStatus(CONFLICT)` on an exception class; `ResponseStatusException(FORBIDDEN, "members only")`; `LoanLimitException extends ErrorResponseException` carrying a full `ProblemDetail`; and a plain exception handled by an advice that does *not* extend `ResponseEntityExceptionHandler`. `/search` throws an `IllegalArgumentException`, for which both the advice and the controller have a handler. First run without, then with `--spring.mvc.problemdetails.enabled=true`:

```text
### (no arguments)
$ curl -s -w ' %{http_code} %{content_type}\n' localhost:8080/shelf
{"timestamp":"2026-12-15T02:04:08.476Z","status":409,"error":"Conflict","path":"/shelf"} 409 application/json
$ curl -s -w ' %{http_code} %{content_type}\n' localhost:8080/vault
{"timestamp":"2026-12-15T02:04:08.488Z","status":403,"error":"Forbidden","path":"/vault"} 403 application/json
$ curl -s -w ' %{http_code} %{content_type}\n' localhost:8080/loan
{"timestamp":"2026-12-15T02:04:08.505Z","status":422,"error":"Unprocessable Content","path":"/loan"} 422 application/json
$ curl -s -w ' %{http_code} %{content_type}\n' localhost:8080/books/7
{"detail":"no book with id 7","status":404,"title":"Book not found"} 404 application/problem+json
$ curl -s -w ' %{http_code} %{content_type}\n' localhost:8080/search
{"detail":"controller: empty search","status":400,"title":"Bad Request"} 400 application/problem+json
### --spring.mvc.problemdetails.enabled=true
$ curl -s -w ' %{http_code} %{content_type}\n' localhost:8080/shelf
{"timestamp":"2026-12-15T02:04:11.831Z","status":409,"error":"Conflict","path":"/shelf"} 409 application/json
$ curl -s -w ' %{http_code} %{content_type}\n' localhost:8080/vault
{"detail":"members only","status":403,"title":"Forbidden"} 403 application/problem+json
$ curl -s -w ' %{http_code} %{content_type}\n' localhost:8080/loan
{"detail":"a member may borrow at most 5 books","status":422,"title":"Loan limit reached","type":"https://example.com/problems/loan-limit","limit":5} 422 application/problem+json
...
```

The last two requests are unchanged in the second run and cut. (422 Unprocessable Content means "understood, but breaks a rule"; some APIs also use it for validation errors, while Spring's `@Valid` failures are 400.) All four ways set the right status, but the bodies differ: without a `ResponseEntityExceptionHandler`, `ResponseStatusException` and even `ErrorResponseException` end at Boot's `/error`, and the carefully built `ProblemDetail` is lost. `@ResponseStatus` on a class goes to `/error` in both runs. The controller's own handler wins over the advice (`controller: empty search`). One advice that extends `ResponseEntityExceptionHandler`, as in the bookshelf, avoids such a mix of formats.

### 5. Don't leak the exception: [`ex5-dont-leak/`](../../code/part-3-spring-boot/43-validation-and-error-handling/ex5-dont-leak/)

`GET /report` throws an `IllegalStateException` whose message contains a database URL, a user and a password. Three runs: Boot's defaults; the two "include" settings switched on; and the `safe` profile, which activates a catch-all advice that returns an error id:

```text
### (no arguments)
$ curl -s localhost:8080/report
{"timestamp":"2026-12-15T02:04:38.239Z","status":500,"error":"Internal Server Error","path":"/report"}
### --spring.web.error.include-message=always --spring.web.error.include-stacktrace=always
$ curl -s localhost:8080/report
{"timestamp":"2026-12-15T02:04:58.856Z","status":500,"error":"Internal Server Error","trace":"java.lang.IllegalStateException: cannot connect to jdbc:postgresql://db-internal.example.com:5432/shop as admin/hunter2\n\tat com.example.leak.ReportController.report(ReportController.java:13)\n\tat java.base/jdk.internal.reflect.DirectMethodHandleAccessor.invoke(DirectMethodHandleAccessor.java:104)\n...\tat java.base/java.lang.Thread.run(Thread.java:1474)\n","message":"cannot connect to jdbc:postgresql://db-internal.example.com:5432/shop as admin/hunter2","path":"/report"}
### --spring.profiles.active=safe
$ curl -s localhost:8080/report
{"detail":"Something went wrong on our side. Please quote error id 4dddaf76-79c5-4528-ade3-4e2ec5bd4172.","status":500,"title":"Internal Server Error","errorId":"4dddaf76-79c5-4528-ade3-4e2ec5bd4172"}
```

The server log of the third run, trimmed:

```text
... ERROR 79354 --- [ex5-dont-leak] [nio-8080-exec-2] com.example.leak.SafeErrorAdvice         : error id 4dddaf76-79c5-4528-ade3-4e2ec5bd4172

java.lang.IllegalStateException: cannot connect to jdbc:postgresql://db-internal.example.com:5432/shop as admin/hunter2
	at com.example.leak.ReportController.report(ReportController.java:13) ~[!/:0.0.1-SNAPSHOT]
...
```

The second body (4520 bytes; cut at `...`) hands the password, the internal host name and the framework's call stack to any client. The third keeps all of it in the log, and the error id in both places lets support find the entry. Run with the old Boot 3 names (`--server.error.include-message=always ...`), the body was the same as in the first run: they are ignored in Boot 4.

## Recap

- **Bean Validation** (`jakarta.validation`, implemented by Hibernate Validator) puts input rules on fields: `@NotNull`, `@NotEmpty`, `@NotBlank`, `@Size`, `@Min`/`@Max`, `@Pattern`, `@Email`, `@Past`, ... Add `spring-boot-starter-validation`.
- Only the "not missing" constraints reject `null`; combine `@NotNull` with others for required fields. Use wrapper types (`Integer`) when "missing" must be detectable.
- **`@Valid`** on a `@RequestBody` triggers the check before the method runs; a failure is a `MethodArgumentNotValidException` and a 400. Without `@Valid` nothing is checked. `@Valid` on a field cascades into nested objects.
- Constraints on `@RequestParam`/`@PathVariable` are checked by Spring MVC's method validation; `@Validated` does the same for other beans and for `@ConfigurationProperties` (a bad setting stops startup).
- The service signals failures with its own unchecked exceptions (`BookNotFoundException`) that know nothing about HTTP; the web layer maps them to statuses.
- **`@RestControllerAdvice`** + **`@ExceptionHandler`** handle exceptions from all controllers in one place; the most specific handler wins, and a controller's own handler beats the advice. Extending **`ResponseEntityExceptionHandler`** covers Spring MVC's own exceptions.
- **`ProblemDetail`** (RFC 9457, `application/problem+json`) gives every error the same shape: `type`, `title`, `status`, `detail`, `instance`, plus extension members such as `errors`. `spring.mvc.problemdetails.enabled=true` enables it for Spring's exceptions without an advice.
- **Don't leak**: unexpected exceptions get a generic 500 body and a full log entry, ideally linked by an error id. Keep `spring.web.error.include-message`/`include-stacktrace` at `never`; never return `ex.getMessage()` of an exception you didn't write.

---

<!-- nav -->
[← 42 — ORM & Spring Data JPA](42-orm-and-spring-data-jpa.md) · [📋 Roadmap](../ROADMAP.md) · [44 — Testing Spring Boot apps →](44-testing-spring-boot-apps.md)
<!-- /nav -->
