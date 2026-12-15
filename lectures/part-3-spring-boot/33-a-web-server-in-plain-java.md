# 33 — A web server in plain Java

<!-- nav -->
[← 32 — How the web works (HTTP, REST, JSON, `curl`)](32-how-the-web-works.md) · [📋 Roadmap](../ROADMAP.md) · [34 — Inversion of Control & dependency injection (by hand) →](34-ioc-and-dependency-injection.md)
<!-- /nav -->

> **Goal:** Serve the `/books` API from [lesson 32](32-how-the-web-works.md) with nothing but the JDK's built-in `HttpServer`: routing, path ids, request bodies, JSON, status codes and headers, all written by hand. All that hand-written plumbing is the work a framework like Spring does for you.

## Why build one by hand?

Spring Boot (lesson 36 on) lets you write a method like `getBook(long id)`, put an annotation on it, and a request to `GET /books/2` calls it. A lot happens between the network and that method, and this lesson writes all of it in plain Java. Once you have written each step yourself, it's clear what the framework is doing when it does them for you.

```mermaid
flowchart LR
    NET["bytes on a socket"] --> PARSE["parse the HTTP request<br/>method, path, headers, body"]
    PARSE --> ROUTE["routing<br/>which code handles<br/>GET /books/2?"]
    ROUTE --> CONV["conversion<br/>#quot;2#quot; to a long,<br/>JSON text to fields"]
    CONV --> LOGIC["your logic<br/>find book 2"]
    LOGIC --> WRITE["write the response<br/>status, headers, JSON"]
    WRITE --> NET2["bytes on the socket"]
```

In this lesson the JDK does the first and last boxes (sockets and the HTTP wire format). **Routing, conversion and writing the response are our own code.**

---

## The JDK's `HttpServer`

The JDK ships a small HTTP server in the package `com.sun.net.httpserver` (module `jdk.httpserver`). Despite the `com.sun` name it is a supported, documented JDK API, and it is the same server the `jwebserver` tool from lesson 32 runs on. No dependency is needed, so the project's `pom.xml` has no `<dependencies>` at all.

| Type | Role |
| --- | --- |
| `HttpServer` | listens on a port; you create it, add contexts, and `start()` it |
| `HttpContext` | a path prefix (such as `/books`) bound to one handler |
| `HttpHandler` | an interface with one method, `void handle(HttpExchange exchange)` |
| `HttpExchange` | one request and its response: read the request from it, write the response to it |
| `Headers` | a `Map<String, List<String>>` of header names to values |

```mermaid
flowchart LR
    C["client<br/>curl"] -- "GET /books/2" --> S["HttpServer<br/>port 8080"]
    S --> F{"which context's path<br/>is the longest prefix<br/>of /books/2?"}
    F -- "/books" --> H["BooksHandler.handle(exchange)"]
    F -- "none" --> NF["built-in 404<br/>No context found for request"]
    H --> X["HttpExchange<br/>read request, write response"]
    X -- "200 + JSON" --> C
```

### The smallest server

```java
HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);   // 0 = default backlog

server.createContext("/hello", exchange -> {                // HttpHandler as a lambda (lesson 15)
    byte[] body = "Hello from HttpServer!\n".getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
    exchange.sendResponseHeaders(200, body.length);
    try (OutputStream out = exchange.getResponseBody()) {
        out.write(body);
    }
});

server.start();   // returns at once; the server runs on its own thread
```

`main` ends after `start()`, but the program keeps running: the server's dispatcher thread is an ordinary (non-daemon) thread, and the JVM only exits when no such thread is left, so it stays up until the process is stopped (Ctrl+C).

### A context is a prefix, not an exact path

A request goes to the context whose path is the **longest prefix** of the request path, compared as plain strings. With only `/hello` registered, `/hello`, `/hello/world` and even `/hellothere` all reach the handler, while `/` gets the server's own `404 No context found for request` (exercise 1). So a context only narrows things down. Telling `/books` from `/books/2` from `/books/2/reviews` is the handler's job.

---

## Reading the request

Everything about the request comes from the `HttpExchange`:

| Call | Example value for `POST /books?dry=true` |
| --- | --- |
| `getRequestMethod()` | `"POST"` |
| `getRequestURI().getPath()` | `"/books"` (decoded) |
| `getRequestURI().getRawQuery()` | `"dry=true"`, or `null` if there is no `?` |
| `getRequestHeaders().getFirst("Content-Type")` | `"application/json"`, or `null` |
| `getRequestBody()` | an `InputStream` of raw **bytes** |

The body is just bytes. Turning them into text (`new String(body.readAllBytes(), StandardCharsets.UTF_8)`), and the text into something useful, is up to you.

There is no parsed query map either. `?author=Robert%20C.%20Martin&after=2000` arrives as one string, so splitting on `&` and `=` and decoding `%20` is also on us (exercise 3).

Header names are case-insensitive in HTTP. `Headers` stores each name with only the first letter upper-case (`Content-Type` becomes `Content-type`) and finds it whatever case you ask with, which is why `Content-type` shows up in the captures below.

---

## Writing the response

A response is written in a fixed order, and the order matters:

```mermaid
sequenceDiagram
    participant H as handler
    participant X as HttpExchange
    participant C as client
    H->>X: getResponseHeaders().set(...)
    H->>X: sendResponseHeaders(status, length)
    X->>C: status line + headers
    H->>X: getResponseBody().write(bytes)
    X->>C: body bytes
    H->>X: close()
    Note over X,C: the exchange is finished
```

1. **Headers first.** Once `sendResponseHeaders` has run, the headers are on their way, and setting another one has no effect.
2. **`sendResponseHeaders(status, length)`** sends the status line and headers. The length decides how the body is framed:

| `length` | Meaning |
| --- | --- |
| greater than 0 | exactly that many bytes follow (`Content-length` header) |
| `0` | any amount follows, sent with chunked transfer encoding |
| `-1` | there is no body at all (use it for `204 No Content`) |

3. **The length is in bytes, not characters.** `"红楼梦".length()` is 3, but in UTF-8 it is 9 bytes. That's why the code always converts to `byte[]` first and uses `bytes.length`.
4. **Close the exchange.** Closing the response body stream, or the exchange itself (`HttpExchange` is `AutoCloseable`), finishes the response. An exchange that is never closed leaves the client waiting (exercise 5).

The server adds `Date` and the framing header (`Content-length` or `Transfer-encoding: chunked`) by itself; everything else, including `Content-Type`, is ours to set.

---

## Threads

By default `HttpServer` handles every request on **one** thread, `HTTP-Dispatcher`: while one handler is busy, the next request waits. `setExecutor` hands requests to an executor from lesson 24 instead, for example `server.setExecutor(Executors.newVirtualThreadPerTaskExecutor())` for one virtual thread per request.

With one-second handlers and three requests at once, exercise 6 measured about 3 s with the default and about 1 s with virtual threads. Several requests can now run at the same time, so shared data needs protecting, which is why every `BookStore` method below is `synchronized`.

---

## The plain bookshelf

The full example, [`plain-bookshelf/`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/plain-bookshelf/), serves the API designed in lesson 32 over an in-memory list of books:

| Method and path | Does | Success |
| --- | --- | --- |
| `GET /books` | list all books | `200` + JSON array |
| `GET /books/{id}` | one book | `200` + JSON object |
| `POST /books` | add a book from the JSON body | `201` + `Location` header + the new book |
| `PUT /books/{id}` | replace a book | `200` + the updated book |
| `DELETE /books/{id}` | remove a book | `204`, no body |

Five classes in `com.example.plainweb`:

| Class | Job |
| --- | --- |
| [`PlainBookshelfApp`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/plain-bookshelf/src/main/java/com/example/plainweb/PlainBookshelfApp.java) | `main`: create the server, one context, the executor, `start()` |
| [`BooksHandler`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/plain-bookshelf/src/main/java/com/example/plainweb/BooksHandler.java) | routing, ids, body, validation, status codes, headers |
| [`Book`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/plain-bookshelf/src/main/java/com/example/plainweb/Book.java) | a record, with `toJson()` written by hand |
| [`BookStore`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/plain-bookshelf/src/main/java/com/example/plainweb/BookStore.java) | the books in a `TreeMap`, seeded with three, `synchronized` methods |
| [`Json`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/plain-bookshelf/src/main/java/com/example/plainweb/Json.java) | escaping strings, and a tiny parser for flat JSON objects |

### Routing by method and path

One context, `/books`, receives every request that starts with `/books`. The handler then looks at the path **and** the method:

```mermaid
flowchart TD
    R["request"] --> P{"path?"}
    P -- "/books" --> M1{"method?"}
    P -- "/books/ + one segment" --> ID["parse the segment as a long<br/>not a number: 400"]
    P -- "anything else<br/>/books/1/reviews, /booksxyz" --> N404["404 no route"]
    M1 -- "GET" --> L["listBooks"]
    M1 -- "POST" --> CR["createBook"]
    M1 -- "other" --> A1["405 + Allow: GET, POST"]
    ID --> M2{"method?"}
    M2 -- "GET" --> G["getBook"]
    M2 -- "PUT" --> U["updateBook"]
    M2 -- "DELETE" --> D["deleteBook"]
    M2 -- "other" --> A2["405 + Allow: GET, PUT, DELETE"]
```

In code, that's an `if` on the path with a `switch` on the method inside:

```java
if (path.equals("/books") || path.equals("/books/")) {
    switch (method) {
        case "GET" -> listBooks(exchange);
        case "POST" -> createBook(exchange);
        default -> methodNotAllowed(exchange, "GET, POST");
    }
} else if (path.startsWith("/books/") && path.indexOf('/', "/books/".length()) == -1) {
    long id = parseId(path.substring("/books/".length()));
    switch (method) {
        case "GET" -> getBook(exchange, id);
        case "PUT" -> updateBook(exchange, id);
        case "DELETE" -> deleteBook(exchange, id);
        default -> methodNotAllowed(exchange, "GET, PUT, DELETE");
    }
} else {
    sendJson(exchange, 404, Json.error("no route for " + path));
}
```

Every new URL means editing this block. Lesson 35 replaces it with a **route table**, and Spring (lesson 38) builds that table from annotations.

The id is a piece of the path string. `parseId` calls `Long.parseLong` and turns a `NumberFormatException` into a `BadRequestException`, a small `RuntimeException` defined in the handler. `handle()` catches it in one place and answers `400` with its message, so no endpoint method has to send that error itself.

### Reading a JSON body

`POST` and `PUT` go through three steps, each of which can fail with a `400`:

```mermaid
flowchart LR
    B["request"] --> CT{"Content-Type is<br/>application/json?"}
    CT -- "no" --> E1["400"]
    CT -- "yes" --> TXT["bytes to String<br/>UTF-8"]
    TXT --> PJ{"Json.parseObject:<br/>valid flat object?"}
    PJ -- "no" --> E2["400 invalid JSON at position ..."]
    PJ -- "yes" --> V{"BookInput.from:<br/>title, author, year<br/>present and right type?"}
    V -- "no" --> E3["400 author must be ..."]
    V -- "yes" --> OK["BookInput(title, author, year)"]
```

`Json.parseObject` is a hand-written parser of about 100 lines: it walks the text one character at a time and handles only a flat object with string and whole-number values. It gives back a `Map<String, Object>` whose values are `String` or `Long`, so `BookInput.from` still has to check each field by hand:

```java
if (!(json.get("year") instanceof Long year)) {
    throw new BadRequestException("year must be a number");
}
```

A JSON library (Jackson, which Spring uses in lesson 38) turns the body straight into an object with typed fields, and validation annotations (lesson 43) replace the `if`s.

### Writing JSON by hand

`Book.toJson()` glues the text together field by field:

```java
public String toJson() {
    return "{\"id\":" + id
            + ",\"title\":" + Json.quote(title)
            + ",\"author\":" + Json.quote(author)
            + ",\"year\":" + year + "}";
}
```

`Json.quote` matters: it puts quotes around a string and escapes `"`, `\` and control characters such as a newline. Without it, a title like `The "C" Book` produces broken JSON (exercise 4). A list is `Json.array(...)`, the items joined with commas inside `[` `]`.

### Sending the response

Every JSON response goes through one helper, `sendJson(exchange, status, json)`: it converts the text to UTF-8 bytes, sets `Content-Type: application/json; charset=utf-8`, calls `sendResponseHeaders` with the **byte** length, and writes and closes the body, the same steps as the smallest server above.

The endpoint methods pick the status: `201` plus a `Location` header after `POST`, `sendResponseHeaders(204, -1)` after `DELETE`, `404` when the store has no such id, and `405` plus an `Allow` header for a method the path doesn't support. `handle()` wraps everything in `try (exchange)` and turns any unexpected `RuntimeException` into a `500`. Without that guard, a bug simply drops the connection (exercise 5).

### Running it

```bash
cd code/part-3-spring-boot/33-a-web-server-in-plain-java/plain-bookshelf
mvn -q package
java -jar target/plain-bookshelf-1.0.jar
```

```text
Plain bookshelf on http://localhost:8080/books (Ctrl+C to stop)
```

The `pom.xml` sets `Main-Class` in the jar's manifest (lesson 26), so `java -jar` works. From a second terminal, the happy path:

```text
$ curl -si localhost:8080/books
HTTP/1.1 200 OK
Date: Tue, 15 Dec 2026 01:05:18 GMT
Content-type: application/json; charset=utf-8
Content-length: 223

[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008},{"id":3,"title":"Head First Design Patterns","author":"Eric Freeman","year":2004}]

$ curl -s localhost:8080/books/2
{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008}

$ curl -si -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Dune","author":"Frank Herbert","year":1965}'
HTTP/1.1 201 Created
Date: Tue, 15 Dec 2026 01:05:18 GMT
Content-type: application/json; charset=utf-8
Content-length: 60
Location: /books/4

{"id":4,"title":"Dune","author":"Frank Herbert","year":1965}

$ curl -s -X PUT localhost:8080/books/4 -H 'Content-Type: application/json' -d '{"title":"Dune","author":"Frank Herbert","year":1966}'
{"id":4,"title":"Dune","author":"Frank Herbert","year":1966}

$ curl -si -X DELETE localhost:8080/books/4
HTTP/1.1 204 No Content
Date: Tue, 15 Dec 2026 01:05:18 GMT
```

And the error paths, each one an `if` or a `catch` that we wrote:

```text
$ curl -s localhost:8080/books/4
{"error":"book 4 not found"}

$ curl -s localhost:8080/books/abc
{"error":"invalid id: abc"}

$ curl -si -X PATCH localhost:8080/books/1
HTTP/1.1 405 Method Not Allowed
Date: Tue, 15 Dec 2026 01:05:18 GMT
Allow: GET, PUT, DELETE
Content-type: application/json; charset=utf-8
Content-length: 36

{"error":"method PATCH not allowed"}

$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Dune","year":1965}'
{"error":"author must be a non-empty string"}

$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Dune" "year":1965}'
{"error":"invalid JSON at position 16: expected ',' or '}'"}

$ curl -s -X POST localhost:8080/books -d '{"title":"Dune"}'
{"error":"Content-Type must be application/json"}

$ curl -s localhost:8080/booksxyz
{"error":"no route for /booksxyz"}

$ curl -si localhost:8080/authors
HTTP/1.1 404 Not Found
Content-Length: 50
Content-Type: text/html
Connection: close

<h1>404 Not Found</h1>No context found for request
```

The last one never reaches our code: no context matches `/authors`, so the server sends its own HTML 404. `/booksxyz` does match the `/books` context (prefix!), and our router rejects it. `curl -d` without `-H` sends `Content-Type: application/x-www-form-urlencoded`, which the handler refuses.

The handler prints one line per request. The server's console after this session (trimmed; `...` marks the cut, here and in later captures):

```text
Plain bookshelf on http://localhost:8080/books (Ctrl+C to stop)
GET /books -> 200
GET /books/2 -> 200
...
PATCH /books/1 -> 405
POST /books -> 400
...
GET /booksxyz -> 404
```

The books live in memory: after a restart, Dune is gone and ids start again at 4.

---

## What a framework takes off your hands

The plain bookshelf is about 430 lines of Java, and only `Book` and `BookStore` (about 65) are about books. The rest is plumbing that every web application needs again:

| Written by hand here | In Spring (later lessons) |
| --- | --- |
| `if` on the path + `switch` on the method | `@GetMapping("/books/{id}")` and friends (38), via a front controller (35, 38) |
| `Long.parseLong` on a path segment, 400 on failure | `@PathVariable long id` (38) |
| splitting and decoding the query string | `@RequestParam` (38) |
| `Json.parseObject` + `BookInput.from` | `@RequestBody BookRequest` converted by Jackson (38) |
| `instanceof` and `isBlank()` checks | `@NotBlank`, `@Min`, `@Valid` (43) |
| `Book.toJson()`, `Json.quote` | return the object; Jackson writes it (38) |
| `sendJson`, byte lengths, `Content-Type` | done for every response (38) |
| `try`/`catch` to 400 and 500 | `@RestControllerAdvice` (43) |
| `new BookStore()` in `main` | the container creates and injects it (34, 37) |
| `HttpServer.create`, executor, port 8080 | embedded Tomcat, `server.port` (36, 39) |

---

## Exercises

Each exercise is its own small Maven project in [`code/part-3-spring-boot/33-a-web-server-in-plain-java/`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/). Exercises 1–5 start a server on port 8080 that runs until Ctrl+C. The `curl` commands are sent from a second terminal. Exercise 6 runs and exits on its own.

```bash
cd code/part-3-spring-boot/33-a-web-server-in-plain-java/ex1-hello-server
mvn -q compile exec:java
# ...and the same in ex2-request-inspector, ex3-query-parameters, ex4-json-escaping,
#    ex5-when-a-handler-fails, ex6-threads-and-executors
```

`Date` headers show the time of the capture.

### 1. The smallest server: [`ex1-hello-server/`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/ex1-hello-server/)

```text
$ curl -si localhost:8080/hello
HTTP/1.1 200 OK
Date: Tue, 15 Dec 2026 01:07:23 GMT
Content-type: text/plain; charset=utf-8
Content-length: 44

Hello from HttpServer! You asked for /hello

$ curl -s localhost:8080/hello/world
Hello from HttpServer! You asked for /hello/world

$ curl -s localhost:8080/hellothere
Hello from HttpServer! You asked for /hellothere
```

Server console:

```text
listening on http://localhost:8080/hello
handling /hello on thread HTTP-Dispatcher
handling /hello/world on thread HTTP-Dispatcher
handling /hellothere on thread HTTP-Dispatcher
```

The context `/hello` is a string prefix, so it also catches `/hellothere`; `/` gets the built-in 404 shown earlier. With no executor set, every request runs on the single `HTTP-Dispatcher` thread.

### 2. What arrives in a request: [`ex2-request-inspector/`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/ex2-request-inspector/)

```text
$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -H 'X-Request-Id: abc-123' -d '{"title":"Dune"}'
method:   POST
protocol: HTTP/1.1
uri:      /books
path:     /books
query:    null
context:  /
headers:
  Accept = [*/*]
  Content-length = [16]
  Content-type = [application/json]
  Host = [localhost:8080]
  User-agent = [curl/8.18.0]
  X-request-id = [abc-123]
getFirst("content-type"): application/json
body:     16 bytes: {"title":"Dune"}
```

A context of `/` catches every path, and a request with no `?` has a `null` query. Header names come back normalized (`X-request-id`), each value is a list, and lookups ignore case. The body is raw bytes that the handler decodes itself.

### 3. Query parameters by hand: [`ex3-query-parameters/`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/ex3-query-parameters/)

```text
$ curl -s "localhost:8080/search?author=Robert%20C.%20Martin"
params: {author=Robert C. Martin}
  Book[title=Clean Code, author=Robert C. Martin, year=2008]

$ curl -s "localhost:8080/search?author=joshua+bloch&after=2000&after=2020"
params: {author=joshua bloch, after=2020}

$ curl -s "localhost:8080/search?author=%E6%9B%B9%E9%9B%AA%E8%8A%B9&debug"
params: {author=曹雪芹, debug=}

$ curl -s "localhost:8080/search?after=last-year"
params: {after=last-year}
after must be a year, got: last-year
```

`parseQuery` splits on `&` and `=` and decodes with `URLDecoder` (`%20` and `+` become spaces, `%E6%9B%B9...` becomes UTF-8 Chinese). Each design decision is ours: the repeated `after` keeps its last value (so nothing is after 2020), and a name without `=` gets an empty value. A year that isn't a number gets a `400`.

### 4. Escaping JSON strings: [`ex4-json-escaping/`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/ex4-json-escaping/)

```text
$ curl -s localhost:8080/naive
[{"title":"红楼梦","author":"曹雪芹","note":"a classic"},{"title":"The "C" Book","author":"Mike Banahan","note":"files in C:\books
second line"}]
$ curl -s localhost:8080/naive | jq .
jq: parse error: Invalid numeric literal at line 1, column 80

$ curl -s localhost:8080/escaped | jq .
[
  {
    "title": "红楼梦",
    "author": "曹雪芹",
    "note": "a classic"
  },
  {
    "title": "The \"C\" Book",
    "author": "Mike Banahan",
    "note": "files in C:\\books\nsecond line"
  }
]
```

Server console:

```text
listening on http://localhost:8080/naive and /escaped
/naive: 139 chars, 151 bytes
/naive: 139 chars, 151 bytes
/escaped: 143 chars, 155 bytes
```

Gluing `"` around a value breaks as soon as the value contains a quote, a backslash or a newline; `jq` rejects the result. The escaped version is valid JSON. The six Chinese characters take 3 bytes each in UTF-8, so the byte count (the `Content-length`) is 12 more than the character count.

### 5. When a handler fails: [`ex5-when-a-handler-fails/`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/ex5-when-a-handler-fails/)

```text
$ curl -sSi localhost:8080/throws; echo "exit code $?"
curl: (52) Empty reply from server
exit code 52

$ curl -sSi --max-time 3 localhost:8080/silent; echo "exit code $?"
curl: (28) Operation timed out after 3002 milliseconds with 0 bytes received
exit code 28

$ curl -si localhost:8080/wrong-length
HTTP/1.1 204 No Content
Date: Tue, 15 Dec 2026 01:07:44 GMT

$ curl -si localhost:8080/guarded
HTTP/1.1 500 Internal Server Error
Date: Tue, 15 Dec 2026 01:07:44 GMT
Content-type: application/json
Content-length: 33

{"error":"internal server error"}
```

Server console:

```text
listening on http://localhost:8080
/silent: returned without answering
Dec 14, 2026 5:07:44 PM sun.net.httpserver.ExchangeImpl sendResponseHeaders
WARNING: sendResponseHeaders: rCode = 204: forcing contentLen = -1
guard caught: java.lang.IllegalStateException: bug in the handler
```

An exception that escapes a handler isn't printed anywhere (the server logs it only at its lowest level, TRACE) and the client just sees the connection close. A handler that never answers or closes leaves the client hanging. `204` with length `0` is corrected with a warning. Only `/guarded`, wrapped in a `try`/`catch`, gives a proper `500`. The warning's timestamp is in the machine's local time zone and format.

### 6. One thread or many: [`ex6-threads-and-executors/`](../../code/part-3-spring-boot/33-a-web-server-in-plain-java/ex6-threads-and-executors/)

```text
== default executor
  handled by Thread[#69,HTTP-Dispatcher,5,com.example.plainweb.ExecutorDemo]
  handled by Thread[#69,HTTP-Dispatcher,5,com.example.plainweb.ExecutorDemo]
  handled by Thread[#69,HTTP-Dispatcher,5,com.example.plainweb.ExecutorDemo]
  3 requests took 3.1 s
== virtual threads
  handled by VirtualThread[#87]/runnable@ForkJoinPool-1-worker-1
  handled by VirtualThread[#89]/runnable@ForkJoinPool-1-worker-2
  handled by VirtualThread[#92]/runnable@ForkJoinPool-1-worker-3
  3 requests took 1.0 s
```

The program starts the same one-second handler twice and fires three requests at once with `HttpClient.sendAsync`. With the default executor they queue on one thread; with `newVirtualThreadPerTaskExecutor()` each gets its own virtual thread and they overlap. Thread ids and timings vary between runs, and `%.1f` follows the default locale (a comma in some locales).

## Recap

- `com.sun.net.httpserver.HttpServer` is a small HTTP server built into the JDK (module `jdk.httpserver`): `create(new InetSocketAddress(port), 0)`, `createContext(path, handler)`, `start()`.
- A **context** matches by plain string prefix (the longest one wins); with no match, the server sends its own `404 No context found for request`. Telling `/books` from `/books/2` is the handler's job.
- An `HttpHandler` gets one `HttpExchange`: method, URI (path and raw query), `Headers` (names normalized, lookups ignore case) and the body as raw bytes.
- Responses: set headers, then `sendResponseHeaders(status, length)` with the **byte** length (`-1` = no body, `0` = chunked), then write the body and close the exchange.
- The default executor uses one thread; `setExecutor(Executors.newVirtualThreadPerTaskExecutor())` runs requests concurrently, so shared state needs `synchronized`.
- The plain bookshelf does by hand: routing by method and path, ids from the path, reading and validating a JSON body, escaping JSON output, `201` + `Location`, `204`, `400`, `404`, `405` + `Allow`, and a `500` guard.
- An exception that escapes a handler drops the connection with no error shown; an unclosed exchange leaves the client waiting.
- Most of the code is plumbing, not books. Lesson 35 organizes it as MVC with a front controller; from lesson 36 on, Spring Boot does it for you.

---

<!-- nav -->
[← 32 — How the web works (HTTP, REST, JSON, `curl`)](32-how-the-web-works.md) · [📋 Roadmap](../ROADMAP.md) · [34 — Inversion of Control & dependency injection (by hand) →](34-ioc-and-dependency-injection.md)
<!-- /nav -->
