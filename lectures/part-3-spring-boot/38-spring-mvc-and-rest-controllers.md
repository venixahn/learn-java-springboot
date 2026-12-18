# 38 — Spring MVC: REST controllers

<!-- nav -->
[← 37 — The Spring container: beans & dependency injection](37-the-spring-container-and-beans.md) · [📋 Roadmap](../ROADMAP.md) · [39 — Configuration & profiles →](39-configuration-and-profiles.md)
<!-- /nav -->

> **Goal:** Build the full `/books` REST API with Spring MVC: see the `DispatcherServlet` play the front controller from lesson 35, map requests with `@GetMapping` and friends, take input with `@PathVariable`, `@RequestParam` and `@RequestBody`, let Jackson handle the JSON, and choose status codes and headers with `ResponseEntity`.

## Where we are

[Lesson 35](35-the-mvc-pattern.md) built MVC by hand: a `FrontController` registered on `/`, a `Router` filled with rows like `.get("/books/{id}", books::get)`, a `Request` with `pathLong("id")` and `jsonBody()`, a `Result` with a status, and a `JsonView`. Lesson 37 gave the Spring bookshelf a singleton `BookCatalog` bean, but the only URL it answers is `/hello`.

This lesson connects the two. Spring MVC already ships every piece of lesson 35's `web` package, and the only class we write is the controller:

| Lesson 35, by hand | Spring MVC |
| --- | --- |
| `FrontController` on context `/` | `DispatcherServlet`, registered by Boot on `/` |
| `Router` rows built in `main` | `RequestMappingHandlerMapping`, built from `@GetMapping`, `@PostMapping`... |
| `request.pathLong("id")` | `@PathVariable long id` |
| `request.jsonBody()` + `BookInput.from(...)` | `@RequestBody Book input` |
| `Result.created(book, "/books/4")` | `ResponseEntity.created(uri).body(book)` |
| `JsonView` | Jackson, through an HTTP message converter |
| `catch` to 400, 404 for no route, 405 + `Allow` | built in, with Boot's `/error` JSON body |

---

## The DispatcherServlet: Spring's front controller

Lesson 36 said Tomcat is a *servlet container*. A **servlet** is the Jakarta standard for "a Java object that handles HTTP requests", the role `HttpHandler` played in lesson 33. Spring Boot's auto-configuration registers exactly one servlet for all of Spring MVC, the `DispatcherServlet`, on the path `/`, so it sees every request. That's the front controller.

It is initialized lazily: the first request to bookshelf logs these lines:

```text
... o.a.c.c.C.[Tomcat].[localhost].[/]       : Initializing Spring DispatcherServlet 'dispatcherServlet'
... o.s.web.servlet.DispatcherServlet        : Initializing Servlet 'dispatcherServlet'
... o.s.web.servlet.DispatcherServlet        : Completed initialization in 2 ms
```

(Log lines in this lesson are trimmed: `...` replaces the timestamp, PID and thread columns.) For every request after that, it does the same steps as lesson 35's `dispatch`:

```mermaid
sequenceDiagram
    participant C as client
    participant T as Tomcat
    participant D as DispatcherServlet
    participant M as HandlerMapping
    participant A as HandlerAdapter
    participant B as BookController
    participant J as Jackson converter
    C->>T: GET /books/2
    T->>D: service(request, response)
    D->>M: which method handles GET /books/2?
    M-->>D: BookController.get, with id = "2"
    D->>A: call it
    A->>A: convert "2" to long 2
    A->>B: get(2)
    B-->>A: ResponseEntity 200 + Book 2
    A->>J: write Book 2 as JSON
    J-->>T: the JSON text
    T->>C: 200 + Content-Type + body
```

- The **handler mapping** is the route table. Spring builds it at startup by scanning beans for mapping annotations ([exercise 4](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex4-the-dispatcher-at-work/) prints it).
- The **handler adapter** calls the method: it works out each parameter (from the path, the query, the body...), converts it to the declared type, and calls the method by reflection (lesson 20), just as lesson 34's toy container called constructors.
- The **message converter** turns the return value into bytes; for objects that's JSON, written by Jackson.

The controller is just a bean in the `ApplicationContext` (lesson 37). It is created at startup, receives the `BookCatalog` through its constructor, and is shared by all requests.

---

## `@RestController` and the mapping annotations

Three kinds of annotation turn a class into request handlers (the full `BookController` is in the example below):

- **`@RestController`** marks a controller bean (it is `@Controller`, so component scanning finds it) whose return values **are the response body**. It is a shortcut for `@Controller` + `@ResponseBody`. A plain `@Controller` would instead return the *name of a view template* to render as HTML, which is the classic server-side MVC style (not covered in this course).
- **`@RequestMapping("/books")`** on the class is a prefix for every method in it.
- **`@GetMapping`**, **`@PostMapping`**, **`@PutMapping`**, **`@DeleteMapping`** (and `@PatchMapping`) map one HTTP method plus a path. `@GetMapping("/{id}")` under the class prefix becomes `GET /books/{id}`; `@GetMapping` with no path is `GET /books` itself.

The five rows of the books API:

```mermaid
flowchart LR
    CLS["@RequestMapping(#quot;/books#quot;)<br/>on BookController"] --> L["@GetMapping<br/>GET /books"]
    CLS --> G["@GetMapping(#quot;/{id}#quot;)<br/>GET /books/{id}"]
    CLS --> P["@PostMapping<br/>POST /books"]
    CLS --> U["@PutMapping(#quot;/{id}#quot;)<br/>PUT /books/{id}"]
    CLS --> D["@DeleteMapping(#quot;/{id}#quot;)<br/>DELETE /books/{id}"]
```

Together these cover **CRUD**: create, read, update and delete, the four basic operations on stored data. A REST API maps them to `POST`, `GET`, `PUT` and `DELETE`; lesson 41 meets the same four in SQL.

As with lesson 35's router, a path that matches but a method that doesn't gives **405** with an `Allow` header, and a path that matches nothing gives **404**. No code needed for either.

---

## Taking input: path, query, body

Each method parameter says where its value comes from:

```mermaid
flowchart LR
    REQ["PUT /books/4?notify=true<br/>Content-Type: application/json<br/>body: a book as JSON"]
    REQ -- "path segment" --> PV["@PathVariable long id"]
    REQ -- "query string" --> RP["@RequestParam boolean notify"]
    REQ -- "body, via Jackson" --> RB["@RequestBody Book input"]
    REQ -- "a header" --> RH["@RequestHeader(#quot;User-Agent#quot;) String agent"]
```

**`@PathVariable`** fills a parameter from a `{...}` segment of the path. The parameter name must match the segment name. That works without repeating the name (`@PathVariable("id")`) because the Boot parent compiles with `-parameters`, so the names survive into the class file (lesson 37).

**`@RequestParam`** reads the query string. It is *required* by default; `required = false` makes it `null` when missing, and `defaultValue = "1"` supplies a value. Bookshelf's `GET /books` takes an optional `author` filter this way.

**Conversion is automatic**: `"2"` becomes a `long`, `"2026-12-14"` a `LocalDate`, `"NOVELS"` an enum, `?tag=a&tag=b` a `List<String>`. When the text doesn't fit, the method is never called; the answer is **400 Bad Request**, and the log says why:

```text
$ curl -si localhost:8080/books/abc
HTTP/1.1 400 
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:24:05 GMT
Connection: close

{"timestamp":"2026-12-15T01:24:05.526Z","status":400,"error":"Bad Request","path":"/books/abc"}
```

```text
... .w.s.m.s.DefaultHandlerExceptionResolver : Resolved [org.springframework.web.method.annotation.MethodArgumentTypeMismatchException: Method parameter 'id': Failed to convert value of type 'java.lang.String' to required type 'long'; For input string: "abc"]
```

The status line reads `400 ` with no "Bad Request" after it: Tomcat leaves out the optional reason phrase, which HTTP/1.1 allows. Clients go by the number. [Exercise 1](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex1-path-and-query-params/) tries each kind of parameter and conversion.

**`@RequestBody`** reads the whole request body and hands it to Jackson, which builds a `Book`. For now bookshelf reuses `Book` as the input type and ignores any `id` in it; lesson 40 introduces separate request and response types (DTOs).

---

## JSON with Jackson

Nothing in bookshelf writes JSON. The web starter brings **Jackson 3** (`tools.jackson`, version 3.1.8 with Boot 4.2.0), and Boot configures a `JsonMapper` bean that Spring MVC's JSON message converter uses. For a record, Jackson writes one JSON property per accessor and reads JSON back through the canonical constructor: `record Book(Long id, String title, String author, int year)` becomes `{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008}`.

Lists become arrays, maps become objects, enums their names, `LocalDate` an ISO string like `"1990-05-01"`, and `null` stays `null`. A plain `String` return value is not turned into JSON: it is sent as-is, with `text/plain` for a client that accepts anything (as `curl` and browsers do), which is why `/hello` still answers with a sentence.

Reading is forgiving in some ways and strict in others. These came from the real runs (bookshelf and [exercise 2](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex2-json-with-jackson/)):

| JSON sent | Result |
| --- | --- |
| an unknown property, `"color":"red"` | ignored |
| a missing `String` property | the field is `null`; no error |
| a missing or `null` `int` property | **400** (`FAIL_ON_NULL_FOR_PRIMITIVES` in the log) |
| `"days":"14"` (a number in a string) | accepted as `14` |
| `"days":14.5` | accepted as `14` (the fraction is dropped) |
| `"days":"two weeks"`, or broken JSON | **400** |

A missing title is accepted as `null`, so bookshelf would store a book without a title. Rejecting that is **validation**, lesson 43.

Which converter is used depends on two headers. The request's `Content-Type` picks the reader for `@RequestBody`, and the `Accept` header picks the writer for the response:

```mermaid
flowchart TD
    IN["request body arrives"] --> CT{"a converter that reads<br/>this Content-Type?"}
    CT -- "application/json" --> READ["Jackson reads it"]
    CT -- "text/plain, application/xml..." --> E415["415 Unsupported Media Type"]
    READ --> CALL["controller method runs"]
    CALL --> AC{"a converter that writes<br/>a type the client accepts?"}
    AC -- "application/json or */*" --> WRITE["Jackson writes it"]
    AC -- "only text/html, application/xml..." --> E406["406 Not Acceptable"]
```

---

## Responses: `ResponseEntity`

A method that returns a `Book` or a `List<Book>` always answers **200 OK**. To choose the status or add headers, return a **`ResponseEntity<T>`**: status + headers + body, the same idea as lesson 35's `Result`. Its builder methods cover the common cases:

| Call | Status | Used for |
| --- | --- | --- |
| `ResponseEntity.ok(body)` | 200 OK | found it |
| `ResponseEntity.created(uri).body(body)` | 201 Created + `Location` | `POST` made something new |
| `ResponseEntity.noContent().build()` | 204 No Content | `DELETE` worked; nothing to send |
| `ResponseEntity.notFound().build()` | 404 Not Found, empty body | no such id |
| `ResponseEntity.status(...).header(...).body(...)` | anything | full control |

`ResponseEntity<Void>` declares "no body". For a method that always uses the same non-200 status, `@ResponseStatus(HttpStatus.CREATED)` on the method is a shorter alternative ([exercise 3](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex3-response-entity/)).

An `Optional` from the catalog maps straight onto 200-or-404 with `.map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build())`, as the full example below does; `ResponseEntity.of(optional)` is a built-in shortcut for the same thing.

---

## Errors you get for free

Lesson 33 wrote every error response by hand. Here a group of Spring MVC components called **exception resolvers** turns the common failures into a status code, then the servlet container forwards the request to the path `/error`, which Boot maps to its `BasicErrorController`. That controller has only two ways to write the body: the JSON seen above, or an HTML "Whitelabel Error Page" when the client asks for `text/html` (as a browser does). A client that accepts neither (say, only `application/xml`) gets the status code with an empty body:

```mermaid
flowchart TD
    REQ["request"] --> DS["DispatcherServlet"]
    DS --> PROB{"what went wrong?"}
    PROB --> CODES["no route: 404<br/>wrong method: 405 + Allow<br/>bad id, bad JSON, missing parameter: 400<br/>uncaught exception: 500"]
    CODES --> ERR["#quot;ERROR#quot; dispatch to /error"]
    ERR --> BEC["BasicErrorController"]
    BEC -- "Accept: text/html" --> HTML["Whitelabel Error Page"]
    BEC -- "application/json or */*" --> JSON["timestamp, status,<br/>error, path"]
    BEC -- "only other types" --> EMPTY["status only, empty body"]
```

The body has `timestamp`, `status`, `error` and `path`, and deliberately **no exception message or stack trace**: a message like `database password is hunter2` stays in the server log ([exercise 5](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex5-errors-for-free/)). Our own `notFound().build()` is different: it is a normal response with an empty body, not an error dispatch. Lesson 43 replaces both with consistent, informative error bodies (`ProblemDetail`).

---

## Full example: bookshelf gets a REST API

[`bookshelf/`](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/bookshelf/) starts as a copy of lesson 37's project. The pom is unchanged. Two classes change:

| Class | Change |
| --- | --- |
| [`BookCatalog`](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/bookshelf/src/main/java/com/example/bookshelf/BookCatalog.java) | gains `findByAuthor`, `update` (returns `Optional<Book>`) and `delete` (returns `boolean`) |
| [`BookController`](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/bookshelf/src/main/java/com/example/bookshelf/BookController.java) | new: the five endpoints |

The controller without its imports and comments; every method is one call to the catalog plus a choice of response:

```java
@RestController
@RequestMapping("/books")
public class BookController {

    private final BookCatalog catalog;

    public BookController(BookCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<Book> list(@RequestParam(required = false) String author) {
        return author == null ? catalog.findAll() : catalog.findByAuthor(author);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Book> get(@PathVariable long id) {
        return catalog.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Book> create(@RequestBody Book input) {
        Book book = catalog.add(input.title(), input.author(), input.year());
        return ResponseEntity.created(URI.create("/books/" + book.id())).body(book);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Book> update(@PathVariable long id, @RequestBody Book input) {
        return catalog.update(id, input.title(), input.author(), input.year())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        if (catalog.delete(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
```

Compare it with [lesson 33](33-a-web-server-in-plain-java.md)'s `BooksHandler`: no path parsing, no `Long.parseLong` in a `try`, no JSON strings, no `sendResponseHeaders`, no `switch` on the method.

### Running it

```bash
cd code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/bookshelf
mvn -q package
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar
```

The startup log is lesson 37's, except that `StartupReport` now counts 156 beans and lists one more of ours, `bookController`. The whole API, in one session:

```text
$ curl -s localhost:8080/books
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008},{"id":3,"title":"Head First Design Patterns","author":"Eric Freeman","year":2004}]

$ curl -s 'localhost:8080/books?author=bloch'
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}]

$ curl -s localhost:8080/books/2
{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008}

$ curl -si localhost:8080/books/99
HTTP/1.1 404 
Content-Length: 0
Date: Tue, 15 Dec 2026 01:24:05 GMT

$ curl -si -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Dune","author":"Frank Herbert","year":1965}'
HTTP/1.1 201 
Location: /books/4
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:24:05 GMT

{"id":4,"title":"Dune","author":"Frank Herbert","year":1965}

$ curl -s -X PUT localhost:8080/books/4 -H 'Content-Type: application/json' -d '{"title":"Dune","author":"Frank Herbert","year":1966}'
{"id":4,"title":"Dune","author":"Frank Herbert","year":1966}

$ curl -si -X DELETE localhost:8080/books/4
HTTP/1.1 204 
Date: Tue, 15 Dec 2026 01:24:05 GMT

$ curl -si -X DELETE localhost:8080/books/4
HTTP/1.1 404 
Content-Length: 0
Date: Tue, 15 Dec 2026 01:24:05 GMT
```

The same session's mistakes (`/books/abc` was shown earlier), each answered by Spring without any code of ours:

```text
$ curl -si -X DELETE localhost:8080/books
HTTP/1.1 405 
Allow: POST, GET
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:24:05 GMT

{"timestamp":"2026-12-15T01:24:05.544Z","status":405,"error":"Method Not Allowed","path":"/books"}

$ curl -s localhost:8080/authors
{"timestamp":"2026-12-15T01:24:05.557Z","status":404,"error":"Not Found","path":"/authors"}

$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Dune"}'
{"timestamp":"2026-12-15T01:24:05.569Z","status":400,"error":"Bad Request","path":"/books"}

$ curl -s -X POST localhost:8080/books -H 'Content-Type: text/plain' -d 'Dune'
{"timestamp":"2026-12-15T01:24:05.579Z","status":415,"error":"Unsupported Media Type","path":"/books"}
```

The server's console during the session (trimmed as before):

```text
[notify] added #4 Dune
[notify] updated #4 Dune
[notify] removed #4 Dune
... .w.s.m.s.DefaultHandlerExceptionResolver : Resolved [org.springframework.web.method.annotation.MethodArgumentTypeMismatchException: Method parameter 'id': Failed to convert value of type 'java.lang.String' to required type 'long'; For input string: "abc"]
... .w.s.m.s.DefaultHandlerExceptionResolver : Resolved [org.springframework.web.HttpRequestMethodNotSupportedException: Request method 'DELETE' is not supported]
... .w.s.m.s.DefaultHandlerExceptionResolver : Resolved [org.springframework.http.converter.HttpMessageNotReadableException: JSON parse error: Cannot map `null` into type `int` (set `DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES` to 'false' to allow)]
... .w.s.m.s.DefaultHandlerExceptionResolver : Resolved [org.springframework.web.HttpMediaTypeNotSupportedException: Content-Type 'text/plain;charset=UTF-8' is not supported]
```

Reading it:

- **Location: /books/4** is relative, as in lessons 33 and 35; [exercise 3](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex3-response-entity/) builds an absolute one from the current request.
- **The 405's `Allow: POST, GET`** came from the route table: `/books` exists for those two methods.
- **`{"title":"Dune"}`** failed on the missing `year` (an `int`), not on the missing `author` (a `String`, quietly `null`).
- **The notifier** still fires: the controller changed nothing about the model; it only put HTTP in front of it.

---

## Exercises

Each exercise is its own small Spring Boot project (parent 4.2.0, only `spring-boot-starter-webmvc`) in [`code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/`](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/), listening on port 8080. As in lesson 37, each `application.properties` turns off the banner and the startup info lines. The outputs are `curl` sessions against the running app, with server log lines trimmed as above.

```bash
cd code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex1-path-and-query-params
mvn -q package
java -jar target/ex1-path-and-query-params-0.0.1-SNAPSHOT.jar
# in a second terminal: the curl commands shown below (the same steps for ex2 to ex5)
```

### 1. Path variables and query parameters: [`ex1-path-and-query-params/`](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex1-path-and-query-params/)

```text
$ curl -s localhost:8080/hello/Ada%20Lovelace
hello, Ada Lovelace
$ curl -s localhost:8080/shelves/3/slots/12
shelf 3, slot 12 (sum 15)
$ curl -s 'localhost:8080/search?q=java&page=2'
searching for 'java', page 2
$ curl -s 'localhost:8080/search?q=spring%20boot'
searching for 'spring boot', page 1
$ curl -s 'localhost:8080/tags?tag=java&tag=web&tag=rest'
3 tags: [java, web, rest]
$ curl -s 'localhost:8080/tags?tag=java,web'
2 tags: [java, web]
$ curl -s 'localhost:8080/due?from=2026-12-14&shelf=NOVELS'
NOVELS books borrowed on 2026-12-14 are due on 2027-01-04
$ curl -s localhost:8080/agent
your client: curl/8.18.0
$ curl -s localhost:8080/shelves/three/slots/12
{"timestamp":"2026-12-15T01:18:46.947Z","status":400,"error":"Bad Request","path":"/shelves/three/slots/12"}
$ curl -s 'localhost:8080/due?from=2026-12-14&shelf=novels'
{"timestamp":"2026-12-15T01:18:47.009Z","status":400,"error":"Bad Request","path":"/due"}
```

```text
... Resolved [org.springframework.web.method.annotation.MethodArgumentTypeMismatchException: Method parameter 'shelf': Failed to convert value of type 'java.lang.String' to required type 'int'; For input string: "three"]
... Resolved [org.springframework.web.method.annotation.MethodArgumentTypeMismatchException: Method parameter 'shelf': Failed to convert value of type 'java.lang.String' to required type 'com.example.params.ParamsController$Shelf'; Failed to convert from type [java.lang.String] to type [@org.springframework.web.bind.annotation.RequestParam com.example.params.ParamsController$Shelf] for value [novels]]
```

`%20` arrives decoded, `page` falls back to its default, a repeated or comma-separated parameter fills a `List`, and `LocalDate`, enums and `@RequestHeader("User-Agent")` all convert from text. Enum names are case-sensitive, so `novels` is a 400 (so is a missing required `q`).

### 2. JSON with Jackson: [`ex2-json-with-jackson/`](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex2-json-with-jackson/)

At startup a `CommandLineRunner` uses the injected mapper directly, without HTTP:

```text
mapper: tools.jackson.databind.json.JsonMapper
write: [{"name":"Ursula K. Le Guin","born":1929}]
read:  Loan[title=Dune, borrower=Ada, days=14]
```

```text
$ curl -s localhost:8080/book
{"title":"Good Omens","authors":[{"name":"Terry Pratchett","born":1948},{"name":"Neil Gaiman","born":null}],"genre":"NOVEL","published":"1990-05-01","available":true,"ratings":{"plot":5,"style":4}}
$ curl -si localhost:8080/text
HTTP/1.1 200 
Content-Type: text/plain;charset=UTF-8
Content-Length: 41
Date: Tue, 15 Dec 2026 01:27:44 GMT

a String is written as it is, not as JSON
$ curl -s localhost:8080/loans -H 'Content-Type: application/json' -d '{"title":"Dune","days":14}'
read Loan[title=Dune, borrower=null, days=14]
$ curl -s localhost:8080/loans -H 'Content-Type: application/json' -d '{"title":"Dune","borrower":"Ada"}'
{"timestamp":"2026-12-15T01:27:45.019Z","status":400,"error":"Bad Request","path":"/loans"}
$ curl -s localhost:8080/loans -H 'Content-Type: application/json' -d '{"title":"Dune","borrower":"Ada","days":14,"color":"red"}'
read Loan[title=Dune, borrower=Ada, days=14]
$ curl -s localhost:8080/loans -H 'Content-Type: application/json' -d '{"title":"Dune","borrower":"Ada","days":14.5}'
read Loan[title=Dune, borrower=Ada, days=14]
$ curl -s localhost:8080/loans -H 'Content-Type: application/json' -d '{"Title":"Dune","borrower":"Ada","days":14}'
read Loan[title=null, borrower=Ada, days=14]
$ curl -s localhost:8080/loans -H 'Content-Type: application/json' -d '{"title":"Dune","borrower":"Ada","days":"14"}'
read Loan[title=Dune, borrower=Ada, days=14]
$ curl -s localhost:8080/loans -H 'Content-Type: application/json' -d '{"title":"Dune","borrower":"Ada","days":"two weeks"}'
{"timestamp":"2026-12-15T01:27:45.077Z","status":400,"error":"Bad Request","path":"/loans"}
```

The `Book` record has nested records, a `List`, a `Map`, an enum and a `LocalDate`; `@JsonProperty("published")` renames a property and `@JsonIgnore` hides `shelfCode` (these annotations keep their old package, `com.fasterxml.jackson.annotation`, in Jackson 3). Property names are case-sensitive: `"Title"` is an unknown property, ignored, so `title` is `null`. A number in quotes (`"14"`) is coerced to `int`; text that isn't a number is a 400.

### 3. Status codes and headers: [`ex3-response-entity/`](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex3-response-entity/)

```text
$ curl -si localhost:8080/notes -H 'Content-Type: application/json' -d '{"text":"buy milk"}'
HTTP/1.1 201 
Location: http://localhost:8080/notes/1
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:19:59 GMT

{"id":1,"text":"buy milk"}

$ curl -si localhost:8080/notes/quick -H 'Content-Type: application/json' -d '{"text":"call Ada"}'
HTTP/1.1 201 
Content-Type: application/json
Content-Length: 26
Date: Tue, 15 Dec 2026 01:19:59 GMT

{"id":2,"text":"call Ada"}

$ curl -si localhost:8080/notes/count
HTTP/1.1 200 
X-Total-Count: 2
Cache-Control: no-store
Content-Type: text/plain;charset=UTF-8
Content-Length: 7
Date: Tue, 15 Dec 2026 01:19:59 GMT

2 notes
```

`ServletUriComponentsBuilder.fromCurrentRequest()` builds the absolute `Location` from the incoming URL; `@ResponseStatus(HttpStatus.CREATED)` sets 201 without a `ResponseEntity` (and without a `Location`); `.header(...)` adds any header. The project also uses `ResponseEntity.of(Optional)` for `GET /notes/{id}`, `noContent()` for `DELETE` and `accepted()` (202, "received, will be done later") for `POST /notes/export`.

### 4. The DispatcherServlet at work: [`ex4-the-dispatcher-at-work/`](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex4-the-dispatcher-at-work/)

A `CommandLineRunner` receives the `DispatcherServlet` and the `RequestMappingHandlerMapping` beans and prints the route table, lesson 35's `Routes:` list built from annotations:

```text
the front controller: org.springframework.web.servlet.DispatcherServlet
route table built from the annotations:
  { [/error], produces [text/html]}    -> BasicErrorController.errorHtml()
  { [/error]}                          -> BasicErrorController.error()
  {DELETE [/shelves/{name}]}           -> ShelfController.remove()
  {GET [/health-check || /ping]}       -> PingController.ping()
  {GET [/shelves/{name}]}              -> ShelfController.one()
  {GET [/shelves]}                     -> ShelfController.all()
  {POST [/shelves]}                    -> ShelfController.add()
```

With `logging.level.org.springframework.web=DEBUG`, the dispatcher logs each step. For `curl -s localhost:8080/shelves/novels` (answer `shelf novels`) and `curl -s -X PUT localhost:8080/shelves/novels` (a 405):

```text
... o.s.web.servlet.DispatcherServlet        : GET "/shelves/novels", parameters={}
... s.w.s.m.m.a.RequestMappingHandlerMapping : Mapped to com.example.dispatch.ShelfController#one(String)
... m.m.a.RequestResponseBodyMethodProcessor : Using 'text/plain', given [*/*] and supported [text/plain, */*, application/json, application/*+json]
... m.m.a.RequestResponseBodyMethodProcessor : Writing ["shelf novels"]
... o.s.web.servlet.DispatcherServlet        : Completed 200 OK
... o.s.web.servlet.DispatcherServlet        : PUT "/shelves/novels", parameters={}
... .w.s.m.s.DefaultHandlerExceptionResolver : Resolved [org.springframework.web.HttpRequestMethodNotSupportedException: Request method 'PUT' is not supported]
... o.s.web.servlet.DispatcherServlet        : Completed 405 METHOD_NOT_ALLOWED
... o.s.web.servlet.DispatcherServlet        : "ERROR" dispatch for GET "/error", parameters={}
... s.w.s.m.m.a.RequestMappingHandlerMapping : Mapped to org.springframework.boot.webmvc.autoconfigure.error.BasicErrorController#error(HttpServletRequest)
... o.s.w.s.m.m.a.HttpEntityMethodProcessor  : Using 'application/json', given [*/*] and supported [application/json, application/*+json]
... o.s.w.s.m.m.a.HttpEntityMethodProcessor  : Writing [{timestamp=Mon Dec 14 17:20:45 PST 2026, status=405, error=Method Not Allowed, path=/shelves/novels}]
... o.s.web.servlet.DispatcherServlet        : Exiting from "ERROR" dispatch, status 405
```

One mapping can list several paths (`/ping` and `/health-check`), and `/error` is an ordinary route owned by Boot. The log shows the sequence diagram's steps (route lookup, content negotiation, writing) and, for the 405, the second "ERROR" dispatch to `/error` that produced the JSON body.

### 5. Errors you get for free: [`ex5-errors-for-free/`](../../code/part-3-spring-boot/38-spring-mvc-and-rest-controllers/ex5-errors-for-free/)

`TitleController` has no error handling. One method throws `ResponseStatusException(HttpStatus.NOT_FOUND, "no title at index 7")`, another an `IllegalStateException` with a secret in its message:

```text
$ curl -s localhost:8080/titles/0
{"text":"Dune"}

$ curl -si localhost:8080/titles/7
HTTP/1.1 404 
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:21:13 GMT

{"timestamp":"2026-12-15T01:21:13.172Z","status":404,"error":"Not Found","path":"/titles/7"}

$ curl -s localhost:8080/titles/broken
{"timestamp":"2026-12-15T01:21:13.192Z","status":500,"error":"Internal Server Error","path":"/titles/broken"}

$ curl -s localhost:8080/titles -X POST
{"timestamp":"2026-12-15T01:21:13.229Z","status":400,"error":"Bad Request","path":"/titles"}

$ curl -s localhost:8080/titles/7 -H 'Accept: text/html'
<html><body><h1>Whitelabel Error Page</h1><p>This application has no explicit mapping for /error, so you are seeing this as a fallback.</p><div id='created'>Mon Dec 14 17:21:13 PST 2026</div><div>There was an unexpected error (type=Not Found, status=404).</div></body></html>
```

The server log keeps what the client doesn't see:

```text
... o.a.c.c.C.[.[.[/].[dispatcherServlet]    : Servlet.service() for servlet [dispatcherServlet] in context with path [] threw exception [Request processing failed: java.lang.IllegalStateException: database password is hunter2] with root cause

java.lang.IllegalStateException: database password is hunter2
	at com.example.errors.TitleController.broken(TitleController.java:41) ~[!/:0.0.1-SNAPSHOT]
	at java.base/jdk.internal.reflect.DirectMethodHandleAccessor.invoke(DirectMethodHandleAccessor.java:104) ~[na:na]
	at java.base/java.lang.reflect.Method.invoke(Method.java:565) ~[na:na]
...
... .w.s.m.s.DefaultHandlerExceptionResolver : Resolved [org.springframework.http.converter.HttpMessageNotReadableException: Required request body is missing: public com.example.errors.TitleController$Title com.example.errors.TitleController.add(com.example.errors.TitleController$Title)]
```

Neither the 404's reason (`no title at index 7`) nor the 500's message reaches the client. The stack trace shows the controller being called through `Method.invoke`, reflection as in lesson 20. A browser-style `Accept: text/html` gets the same 404 as a Whitelabel page.

## Recap

- Spring MVC's **`DispatcherServlet`** is the front controller from lesson 35: one servlet on `/`, registered by Boot, initialized on the first request. It looks up a **handler mapping** (the route table), calls the method through a **handler adapter**, and writes the result with a **message converter**.
- **`@RestController`** = `@Controller` + `@ResponseBody`: return values become the response body. It's a bean, so it gets the `BookCatalog` by constructor injection.
- **`@RequestMapping`** on the class sets a path prefix; **`@GetMapping`**, **`@PostMapping`**, **`@PutMapping`**, **`@DeleteMapping`** map a method plus a path.
- **`@PathVariable`** reads `{...}` path segments, **`@RequestParam`** the query string (required by default; `required = false`, `defaultValue`), **`@RequestHeader`** a header, **`@RequestBody`** the body. Text is converted to the parameter type; a failed conversion is a 400 and the method never runs.
- **Jackson 3** (`tools.jackson`) converts records to JSON and back: unknown properties are ignored, missing `String`s become `null`, a missing `int` is a 400. Checking content is lesson 43's validation.
- `Content-Type` picks the body reader (else **415**), `Accept` the response writer (else **406**). A `String` return value is sent as-is (`text/plain` for curl and browsers).
- **`ResponseEntity`** sets status, headers and body: `ok`, `created(uri)` (201 + `Location`), `noContent()` (204), `notFound()` (404); `@ResponseStatus` fixes a method's status.
- Unknown paths (**404**), wrong methods (**405** + `Allow`) and bad input (**400**) are handled for you; Boot's `/error` writes a JSON body without messages or stack traces, or the Whitelabel page for browsers (an empty body for clients that accept neither).
- Bookshelf now has full CRUD on `/books`. Lesson 39 moves its settings into configuration, and lesson 40 splits it into controller, service and repository layers with DTOs.

---

<!-- nav -->
[← 37 — The Spring container: beans & dependency injection](37-the-spring-container-and-beans.md) · [📋 Roadmap](../ROADMAP.md) · [39 — Configuration & profiles →](39-configuration-and-profiles.md)
<!-- /nav -->
