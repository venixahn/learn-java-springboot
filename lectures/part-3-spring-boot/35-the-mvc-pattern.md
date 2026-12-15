# 35 — The MVC pattern (by hand)

<!-- nav -->
[← 34 — Inversion of Control & dependency injection (by hand)](34-ioc-and-dependency-injection.md) · [📋 Roadmap](../ROADMAP.md) · [36 — What Spring & Spring Boot are (Spring Initializr, starters, auto-configuration) →](36-what-spring-boot-is.md)
<!-- /nav -->

> **Goal:** Split lesson 33's do-everything handler into Model, View and Controller, with one front controller that looks up a route table, so the same books can be served as JSON or as HTML. That's the shape Spring MVC uses.

## Where lesson 33 left off

The plain bookshelf from [lesson 33](33-a-web-server-in-plain-java.md) works, but one class, `BooksHandler`, does everything for every request: it matches method and path in an `if`/`switch` block, turns `"2"` into a `long`, reads the body, runs the book logic, writes status, headers and bytes, and turns exceptions into 400 or 500. `Book.toJson()` turns books into text.

Three kinds of change all land in that one class: a new URL, a new output format (say HTML for a browser), and a new rule about books. Even `Book`, which should just be data, knows how to write JSON. **Model–View–Controller** (MVC) is the classic way to pull these jobs apart.

---

## MVC in one picture

MVC is older than the web (it comes from Smalltalk desktop GUIs at Xerox PARC in the late 1970s), and web frameworks adapted it. The web version splits the code into three roles:

| Role | Job | In this lesson |
| --- | --- | --- |
| **Model** | the data and the rules for changing it; knows nothing about HTTP or formats | `Book`, `BookStore` |
| **View** | turns a model into something to show: JSON, HTML, CSV... | `JsonView`, `HtmlView` |
| **Controller** | reads the request, asks the model, picks the result | `BookController` |

```mermaid
flowchart LR
    U["client<br/>curl or browser"] -- "GET /books/2" --> C["Controller<br/>BookController.get"]
    C -- "findById(2)" --> M["Model<br/>BookStore, Book"]
    M -- "Book 2" --> C
    C -- "Result: 200 + Book 2" --> V["View<br/>JsonView or HtmlView"]
    V -- "JSON or HTML text" --> U
```

The most important rule: **the model doesn't depend on anything else**. `BookStore` doesn't know whether it's being shown as JSON, as HTML or in a test. The controller never builds output text; the view never decides what happens to a book.

---

## The front controller

Splitting the roles still leaves the plumbing: matching paths, parsing ids, choosing a format, writing bytes, catching exceptions. Instead of repeating it in every controller, we write it **once**, in a single entry point that every request goes through. That's the **front controller** pattern.

```mermaid
sequenceDiagram
    participant C as client
    participant F as FrontController
    participant R as Router
    participant B as BookController
    participant S as BookStore
    participant V as JsonView
    C->>F: GET /books/2 (Accept: */*)
    F->>F: choose a view from Accept
    F->>R: find(GET, /books/2)
    R-->>F: Found: books::get, id=2
    F->>B: get(request)
    B->>S: findById(2)
    S-->>B: Book 2
    B-->>F: Result(200, Book 2)
    F->>V: render(Book 2)
    V-->>F: JSON text
    F->>C: 200 + Content-Type + body
```

The front controller is the only `HttpHandler`, registered on the context `/` so it sees every path:

```java
server.createContext("/", front);       // every request, one handler
```

In Spring MVC this object already exists. It's called the **`DispatcherServlet`**, and lesson 38 shows it doing the same job.

---

## The route table

Lesson 33 matched routes with an `if` on the path and a `switch` on the method. Here the routes are **data**: a list of rows, each with a method, a path pattern and the code to call.

```java
public record Route(String method, String pattern, Handler handler) { }
```

`Handler` is a functional interface with one method, `Result handle(Request request)`, so a method reference such as `books::get` (lesson 15) is a handler. The table is built with chained calls:

```java
Router router = new Router()
        .get("/books", books::list)
        .post("/books", books::create)
        .get("/books/{id}", books::get)
        .put("/books/{id}", books::update)
        .delete("/books/{id}", books::delete);
```

A segment in braces, like `{id}`, matches any one path segment, and its value is saved as a **path variable**. `Router.find(method, path)` walks the rows and returns one of three results, a small sealed interface (lesson 10) of records:

```mermaid
flowchart TD
    REQ["find(method, path)"] --> LOOP["for each row, in order"]
    LOOP --> FIT{"does the path fit<br/>the pattern?"}
    FIT -- "no" --> LOOP
    FIT -- "yes" --> SAME{"same method?"}
    SAME -- "yes" --> FOUND["Found<br/>handler + path variables"]
    SAME -- "no" --> REMEMBER["remember the method<br/>for an Allow header"] --> LOOP
    LOOP -- "no rows left" --> ANY{"any method<br/>remembered?"}
    ANY -- "yes" --> MNA["MethodNotAllowed<br/>405 + Allow"]
    ANY -- "no" --> NF["NotFound<br/>404"]
```

Matching is a segment-by-segment comparison: `/books/{id}` and `/books/2` both split into two segments, `books` equals `books`, and `{id}` takes `2`, giving the variables `{id=2}`. A different segment count or a different literal segment means no match.

Two things come for free now. The `Allow` header for a 405 is **computed from the table** instead of typed by hand in every `switch`. And `/booksxyz` or `/books/1/reviews` simply match no row, so they're a 404 without a special case. The first matching row wins, so order can matter (exercise 1 shows a route that is never reached).

---

## The controller

With routing and output gone, each endpoint becomes a short method that takes a `Request` and returns a `Result`:

```java
public class BookController {

    private final BookStore store;

    public BookController(BookStore store) {          // the model is injected (lesson 34)
        this.store = store;
    }

    public Result get(Request request) {
        long id = request.pathLong("id");
        return store.findById(id)
                .map(Result::ok)
                .orElseGet(() -> notFound(id));
    }

    public Result create(Request request) {
        BookInput input = BookInput.from(request.jsonBody());
        Book book = store.add(input.title(), input.author(), input.year());
        return Result.created(book, "/books/" + book.id());
    }
    // list, update, delete look the same
}
```

The two small types between the front controller and the controllers:

| Type | Holds | Why it's not an `HttpExchange` |
| --- | --- | --- |
| `Request` (record) | method, path, path variables, `Content-Type`, body as a `String` | a test can build one with `new Request(...)` (exercise 4) |
| `Result` (record) | status, model object, extra headers | says nothing about JSON or HTML; that's the view's job |

`Result` has factory methods for the common answers: `ok(model)`, `created(model, location)`, `noContent()` and `error(status, message)`. An error's model is an `ErrorMessage` record (in the `model` package), so errors go through the views like any other model. `request.pathLong("id")` and `request.jsonBody()` throw `BadRequestException` for bad input, as in lesson 33. The controller doesn't catch it: the front controller turns it into a 400.

---

## Views: one model, many formats

A view has one job, to turn a model into text of one media type:

```java
public interface View {
    String mediaType();             // e.g. "application/json"
    String render(Object model);    // a Book, a List of books, or an ErrorMessage
}
```

`JsonView` holds the code that was `Book.toJson()` in lesson 33, now outside the model. A pattern-matching `switch` picks the shape:

```java
public String render(Object model) {
    return switch (model) {
        case Book b -> "{\"id\":" + b.id()
                + ",\"title\":" + Json.quote(b.title())
                + ",\"author\":" + Json.quote(b.author())
                + ",\"year\":" + b.year() + "}";
        case List<?> list -> list.stream()
                .map(this::render)
                .collect(Collectors.joining(",", "[", "]"));
        case ErrorMessage e -> "{\"error\":" + Json.quote(e.error()) + "}";
        default -> throw new IllegalArgumentException("JsonView can't show " + model.getClass());
    };
}
```

`HtmlView` has the same `switch` but builds a page: a `<table>` with a link per book for a list, a heading and a paragraph for one book. HTML has its own escaping rules (`<` becomes `&lt;`, `&` becomes `&amp;`), just as JSON needed `Json.quote`, so each view escapes text in its own format's way (exercise 2). Adding a third view, such as CSV, is one more class; the model and the controller don't change at all.

### Choosing a view: content negotiation

Which view does a request get? HTTP has a header for it: the client sends **`Accept`** with the media types it wants, and the server picks one. That's **content negotiation**. The front controller does a simplified version:

```mermaid
flowchart TD
    A["Accept header"] --> N{"missing?"}
    N -- "yes" --> DEF["first view<br/>JsonView"]
    N -- "no" --> E["take its entries in order"]
    E --> W{"*/*?"}
    W -- "yes" --> DEF
    W -- "no" --> MT{"a view with this<br/>media type?"}
    MT -- "yes" --> USE["that view"]
    MT -- "no, try the next entry" --> E
    E -- "no entries left" --> NA["406 Not Acceptable"]
```

`curl` sends `Accept: */*` by default, so it gets JSON. A browser sends something like `text/html,application/xhtml+xml,...,*/*;q=0.8`, so its first entry picks HTML. Real negotiation also weighs the `;q=` quality values. This one just goes in order and ignores them.

---

## The front controller's code

`handle()` first chooses a view from `Accept` (no view fits: 406), then calls `dispatch`, then `send`. All of lesson 33's routing and error handling now sits in `dispatch`:

```java
private Result dispatch(HttpExchange exchange) throws IOException {
    String method = exchange.getRequestMethod();
    String path = exchange.getRequestURI().getPath();
    try {
        return switch (router.find(method, path)) {
            case Router.Found found -> found.handler().handle(toRequest(exchange, found));
            case Router.MethodNotAllowed m -> new Result(405,
                    new ErrorMessage("method " + method + " not allowed"),
                    Map.of("Allow", String.join(", ", m.allowed())));
            case Router.NotFound n -> Result.error(404, "no route for " + path);
        };
    } catch (BadRequestException e) {
        return Result.error(400, e.getMessage());
    } catch (RuntimeException e) {                // a bug: answer 500, don't drop the connection
        e.printStackTrace();
        return Result.error(500, "internal server error");
    }
}
```

`send` is lesson 33's `sendJson`, generalized: it copies the result's headers, sends `-1` as the length when there's no model (the `204`), and otherwise renders the model with the chosen view and sets `Content-Type` from the view's media type. Because the `switch` covers a sealed interface, the compiler checks that all three kinds of match are handled.

---

## Wiring it together

Every piece receives what it needs through its constructor, and `main` is the **composition root** from [lesson 34](34-ioc-and-dependency-injection.md), the one place that calls `new`:

```java
BookStore store = new BookStore();                        // model
BookController books = new BookController(store);         // controller, gets the model
Router router = new Router().get("/books", books::list)   // the route table (five rows)
        /* ... */;
FrontController front = new FrontController(router, List.of(new JsonView(), new HtmlView()));
server.createContext("/", front);
```

The packages follow the roles, and the dependencies point one way:

```mermaid
flowchart TD
    APP["MvcBookshelfApp<br/>composition root"] --> WEB["web<br/>FrontController, Router,<br/>Request, Result"]
    APP --> CTRL["controller<br/>BookController"]
    APP --> VIEW["view<br/>JsonView, HtmlView"]
    WEB --> VIEW
    WEB --> MODEL
    CTRL --> WEB
    CTRL --> MODEL["model<br/>Book, BookStore,<br/>ErrorMessage"]
    VIEW --> MODEL
```

Nothing points *into* the app class, and nothing points *out of* `model`.

---

## Full example: the MVC bookshelf

[`mvc-bookshelf/`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/) started as a copy of lesson 33's `plain-bookshelf/` and serves the same API, with HTML as a second view. Same `pom.xml` (no dependencies), new package `com.example.mvc`:

| Package | Classes |
| --- | --- |
| `com.example.mvc` | [`MvcBookshelfApp`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/src/main/java/com/example/mvc/MvcBookshelfApp.java): composition root, starts the server |
| `model` | [`Book`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/src/main/java/com/example/mvc/model/Book.java) (no more `toJson()`), [`BookStore`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/src/main/java/com/example/mvc/model/BookStore.java) (unchanged), `ErrorMessage` |
| `controller` | [`BookController`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/src/main/java/com/example/mvc/controller/BookController.java), with `BookInput` from lesson 33 |
| `view` | [`View`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/src/main/java/com/example/mvc/view/View.java), [`JsonView`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/src/main/java/com/example/mvc/view/JsonView.java), [`HtmlView`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/src/main/java/com/example/mvc/view/HtmlView.java), `Json` (lesson 33's helper; `Request` borrows its parser) |
| `web` | [`FrontController`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/src/main/java/com/example/mvc/web/FrontController.java), [`Router`](../../code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf/src/main/java/com/example/mvc/web/Router.java), `Handler`, `Request`, `Result`, `BadRequestException` |

```bash
cd code/part-3-spring-boot/35-the-mvc-pattern/mvc-bookshelf
mvn -q package
java -jar target/mvc-bookshelf-1.0.jar
```

```text
Routes:
  GET    /books
  POST   /books
  GET    /books/{id}
  PUT    /books/{id}
  DELETE /books/{id}
MVC bookshelf on http://localhost:8080/books (Ctrl+C to stop)
```

The JSON API answers exactly as in lesson 33 (`PUT` and `DELETE` too):

```text
$ curl -si localhost:8080/books
HTTP/1.1 200 OK
Date: Tue, 15 Dec 2026 01:21:24 GMT
Content-type: application/json; charset=utf-8
Content-length: 223

[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008},{"id":3,"title":"Head First Design Patterns","author":"Eric Freeman","year":2004}]

$ curl -si -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Dune","author":"Frank Herbert","year":1965}'
HTTP/1.1 201 Created
Date: Tue, 15 Dec 2026 01:21:24 GMT
Content-type: application/json; charset=utf-8
Content-length: 60
Location: /books/4

{"id":4,"title":"Dune","author":"Frank Herbert","year":1965}
```

The same models through `HtmlView`, chosen by the `Accept` header:

```text
$ curl -s -H 'Accept: text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8' localhost:8080/books/3
<!DOCTYPE html>
<html><head><meta charset="utf-8"><title>Head First Design Patterns</title></head>
<body>
<h1>Head First Design Patterns</h1>
<p>by Eric Freeman, 2004</p>
<p><a href="/books">all books</a></p>
</body></html>
```

That's a typical browser `Accept` header. For `/books`, the HTML view builds a table with one linked title per book (its output is in exercise 2), so a browser at `http://localhost:8080/books` shows a clickable list. Errors are `ErrorMessage` models, so with `Accept: text/html` they come out as an HTML page (exercise 5 shows one). In JSON:

```text
$ curl -s localhost:8080/books/99
{"error":"book 99 not found"}

$ curl -si -X DELETE localhost:8080/books
HTTP/1.1 405 Method Not Allowed
Date: Tue, 15 Dec 2026 01:21:24 GMT
Allow: GET, POST
Content-type: application/json; charset=utf-8
Content-length: 37

{"error":"method DELETE not allowed"}

$ curl -s localhost:8080/authors
{"error":"no route for /authors"}

$ curl -si -H 'Accept: text/csv' localhost:8080/books
HTTP/1.1 406 Not Acceptable
Date: Tue, 15 Dec 2026 01:21:24 GMT
Content-type: application/json; charset=utf-8
Content-length: 34

{"error":"can't produce text/csv"}
```

`/authors` now gets *our* JSON 404 instead of the server's built-in HTML page from lesson 33, because the context `/` sends every path to the front controller. The `Allow: GET, POST` came from the route table. The server's console (the first line is a readiness check made before the session; later captures are trimmed with `...`):

```text
GET /books -> 200 JsonView
GET /books -> 200 JsonView
POST /books -> 201 JsonView
GET /books/3 -> 200 HtmlView
GET /books/99 -> 404 JsonView
DELETE /books -> 405 JsonView
GET /authors -> 404 JsonView
GET /books -> 406 JsonView
```

---

## From here to Spring MVC

The MVC bookshelf has more classes than lesson 33 but each one is small, and the parts that were plumbing (`web`) know nothing about books. That part is what a framework ships. Spring MVC (lesson 38) has a counterpart for each piece:

| Built by hand here | In Spring MVC |
| --- | --- |
| `FrontController` on context `/` | `DispatcherServlet`, the front controller (38) |
| `Router` rows built in `main` | handler mappings built from `@GetMapping("/books/{id}")` and friends (38) |
| `Handler`, `books::get` | an annotated method on a `@RestController` (38) |
| `request.pathLong("id")`, `request.jsonBody()` | `@PathVariable long id`, `@RequestBody` (38) |
| `Result` with status and headers | the return value, or `ResponseEntity` (38) |
| `JsonView` | Jackson, via HTTP message converters (38) |
| `HtmlView` | view templates such as Thymeleaf (not covered in this course) |
| `chooseView` from `Accept` | content negotiation, including `q` values |
| `catch` to 400 and 500 in `dispatch` | `@RestControllerAdvice` (43) |
| `new` calls in `main` | the container creates and injects them (37) |

---

## Exercises

Each exercise is its own small Maven project in [`code/part-3-spring-boot/35-the-mvc-pattern/`](../../code/part-3-spring-boot/35-the-mvc-pattern/), starting from a copy of `mvc-bookshelf/`'s classes. Exercises 1 and 2 are console programs; 3 and 5 start the server on port 8080 (Ctrl+C to stop) and are called with `curl` from a second terminal; 4 runs JUnit tests.

```bash
cd code/part-3-spring-boot/35-the-mvc-pattern/ex1-route-table
mvn -q compile exec:java
# ...and the same in ex2-adding-a-view, ex3-a-second-controller, ex5-one-place-for-everything
cd ../ex4-testing-a-controller
mvn test
```

### 1. The route table on its own: [`ex1-route-table/`](../../code/part-3-spring-boot/35-the-mvc-pattern/ex1-route-table/)

```text
Route table:
  GET    /books
  POST   /books
  GET    /books/{id}
  PUT    /books/{id}
  DELETE /books/{id}
  GET    /books/latest
  GET    /authors/{author}/books/{year}

GET    /books                             -> list all books  {}
GET    /books/2                           -> show book 2  {id=2}
GET    /books/2/                          -> show book 2  {id=2}
DELETE /books/7                           -> delete book 7  {id=7}
GET    /authors/Eric Freeman/books/2004   -> books by Eric Freeman from 2004  {author=Eric Freeman, year=2004}
PATCH  /books/1                           -> 405, Allow: GET, PUT, DELETE
DELETE /books                             -> 405, Allow: GET, POST
GET    /books/1/reviews                   -> 404
GET    /booksxyz                          -> 404
GET    /books/abc                         -> 400, invalid id: abc
GET    /books/latest                      -> 400, invalid id: latest
```

The `Router` runs without a server, with lambdas as handlers. A pattern can hold several path variables, a trailing slash is ignored, and the `Allow` lists come from the table. The last line shows the cost of "first match wins": `/books/latest` was added after `/books/{id}`, so `{id}` catches it and `latest` is never reached. Spring MVC avoids this by preferring the more specific pattern (a literal segment beats a variable).

### 2. One model, three views: [`ex2-adding-a-view/`](../../code/part-3-spring-boot/35-the-mvc-pattern/ex2-adding-a-view/)

```text
== application/json (JsonView)
[{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008},{"id":4,"title":"Generics <T> & \"You\"","author":"Lee, Ann","year":2024}]
== text/html (HtmlView)
<!DOCTYPE html>
<html><head><meta charset="utf-8"><title>Books</title></head>
<body>
<h1>Books</h1>
<table>
<tr><th>Title</th><th>Author</th><th>Year</th></tr>
<tr><td><a href="/books/2">Clean Code</a></td><td>Robert C. Martin</td><td>2008</td></tr>
<tr><td><a href="/books/4">Generics &lt;T&gt; &amp; &quot;You&quot;</a></td><td>Lee, Ann</td><td>2024</td></tr>
</table>
</body></html>

== text/csv (CsvView)
id,title,author,year
2,Clean Code,Robert C. Martin,2008
4,"Generics <T> & ""You""","Lee, Ann",2024

== the same error in each view
...
```

A new `CsvView` is one class implementing `View`; `Book`, `BookStore` and the controller are untouched. The awkward title shows that each format escapes differently: `\"` in JSON, `&lt;` and `&quot;` in HTML, doubled quotes and a quoted cell (for the comma in `Lee, Ann`) in CSV.

### 3. A second controller: [`ex3-a-second-controller/`](../../code/part-3-spring-boot/35-the-mvc-pattern/ex3-a-second-controller/)

```text
$ curl -s localhost:8080/authors/Robert%20C.%20Martin/books
[{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008}]

$ curl -s localhost:8080/authors/eric%20freeman/books
[{"id":3,"title":"Head First Design Patterns","author":"Eric Freeman","year":2004}]

$ curl -s localhost:8080/authors/Frank%20Herbert/books
{"error":"no books by Frank Herbert"}

$ curl -si -X POST localhost:8080/authors/Eric%20Freeman/books
HTTP/1.1 405 Method Not Allowed
Date: Tue, 15 Dec 2026 01:18:38 GMT
Allow: GET
Content-type: application/json; charset=utf-8
Content-length: 35

{"error":"method POST not allowed"}
```

`AuthorController` shares the same `BookStore` (both get it through their constructors), and `main` gains two lines: one `new` and one route row. The front controller, router and views are unchanged, yet the new endpoint gets the HTML view (`Accept: text/html`), 404, 405 and `Allow` for free. `getPath()` has already decoded `%20` to a space before the router sees the path.

### 4. Testing a controller without a server: [`ex4-testing-a-controller/`](../../code/part-3-spring-boot/35-the-mvc-pattern/ex4-testing-a-controller/)

```text
$ mvn test
...
[INFO] Running com.example.mvc.web.RouterTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.143 s -- in com.example.mvc.web.RouterTest
[INFO] Running com.example.mvc.controller.BookControllerTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.075 s -- in com.example.mvc.controller.BookControllerTest
...
[INFO] BUILD SUCCESS
```

Because a controller takes a `Request` record and returns a `Result` record, the tests just call `controller.get(new Request("GET", "/books/2", Map.of("id", "2"), null, null))` and check the status and the model object, with no port, no `curl` and no response text to pick apart. `RouterTest` checks the table with dummy lambdas. Lesson 44 tests Spring controllers without a port too, through `MockMvcTester`.

### 5. One place for everything: [`ex5-one-place-for-everything/`](../../code/part-3-spring-boot/35-the-mvc-pattern/ex5-one-place-for-everything/)

```text
$ curl -si localhost:8080/books/1
HTTP/1.1 200 OK
Date: Tue, 15 Dec 2026 01:18:57 GMT
Content-type: application/json; charset=utf-8
X-request-id: 2
Content-length: 69

{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}

$ curl -si localhost:8080/crash
HTTP/1.1 500 Internal Server Error
Date: Tue, 15 Dec 2026 01:18:57 GMT
Content-type: application/json; charset=utf-8
X-request-id: 4
Content-length: 33

{"error":"internal server error"}

$ curl -s -H 'Accept: text/html' localhost:8080/crash
<!DOCTYPE html>
...
<p>internal server error</p>
</body></html>
```

Server console:

```text
[#1] GET /books -> 200 JsonView in 43.4 ms
[#2] GET /books/1 -> 200 JsonView in 2.4 ms
[#3] GET /nowhere -> 404 JsonView in 1.1 ms
500 caused by: java.lang.IllegalStateException: bug in a controller
[#4] GET /crash -> 500 JsonView in 1.0 ms
500 caused by: java.lang.IllegalStateException: bug in a controller
[#5] GET /crash -> 500 HtmlView in 2.8 ms
...
```

A few lines in `FrontController` give every response an `X-Request-Id` header and a timing line, including 404s and crashes, and no controller had to change. A route whose handler throws becomes a proper 500 in the requested format. Request #1 was a readiness check, #3 a `GET /nowhere`; times vary between runs, and `%.1f` follows the default locale. Spring MVC has hooks for this kind of cross-cutting work too (filters and interceptors).

## Recap

- **MVC** splits a web app into the **model** (data and rules, no HTTP), the **view** (model to JSON, HTML, ...) and the **controller** (request in, result out). The model depends on nothing else.
- A **front controller** is the single entry point for every request; it does the plumbing once: choose a view, look up the route, call the controller, turn exceptions into 400/500, render and send.
- A **route table** turns routing into data: rows of method + pattern + handler, with `{id}`-style path variables. 404 and 405 (with `Allow`) come out of the lookup; the first matching row wins.
- Controllers take a plain `Request` and return a `Result` (status, model, headers), so they're short and testable without a server.
- Views render the same model in different formats, each with its own escaping. Adding a view touches neither model nor controller.
- **Content negotiation** picks the view from the `Accept` header (`*/*` gets the default, nothing suitable gets 406). This lesson's version ignores `q` values.
- All the pieces are wired by constructor injection in a composition root (lesson 34).
- Spring MVC is this design, ready-made: the `DispatcherServlet` is the front controller (lesson 38), annotations build the route table, and Jackson is the JSON view.

---

<!-- nav -->
[← 34 — Inversion of Control & dependency injection (by hand)](34-ioc-and-dependency-injection.md) · [📋 Roadmap](../ROADMAP.md) · [36 — What Spring & Spring Boot are (Spring Initializr, starters, auto-configuration) →](36-what-spring-boot-is.md)
<!-- /nav -->
