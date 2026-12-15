# 32 — How the web works (HTTP, REST, JSON, `curl`)

<!-- nav -->
[← 31 — Gradle at a glance (vs Maven)](../part-2-ecosystem/31-gradle-at-a-glance.md) · [📋 Roadmap](../ROADMAP.md) · [33 — A web server in plain Java (`HttpServer`) →](33-a-web-server-in-plain-java.md)
<!-- /nav -->

> **Goal:** Understand what actually travels between a client and a server (HTTP requests and responses, methods, status codes, headers, JSON), talk to a real server with `curl` and Java's `HttpClient`, and design the `/books` REST API that the rest of Part 3 builds.

## Clients, servers and one conversation

Every Spring Boot application in this course is a **web server**: a program that waits on a network port for **requests** and sends back **responses**. Whatever sends the request is the **client**: a browser, `curl`, a phone app, or another Java program.

The language they speak is **HTTP** (HyperText Transfer Protocol). One exchange always has the same shape: the client opens a connection, sends one request, the server sends one response.

```mermaid
sequenceDiagram
    participant C as Client (curl, browser, Java)
    participant S as Server (jwebserver, later Spring Boot)
    C->>S: open a TCP connection to localhost port 8000
    C->>S: request GET /books/2.json
    Note over S: find the resource,<br/>build a response
    S-->>C: response 200 OK + headers + JSON body
    C->>S: close (or reuse) the connection
```

Some vocabulary used throughout Part 3:

| Term | Meaning | Example |
| --- | --- | --- |
| host | the machine | `localhost` (your own computer), `example.com` |
| port | which program on that machine | `8000`, `8080` (Spring Boot's default), `443` (HTTPS) |
| URL | the full address of a resource | `http://localhost:8000/books/2.json` |
| resource | a "thing" the server knows about | one book, the list of all books |
| request | what the client sends | method + path + headers + optional body |
| response | what the server sends back | status code + headers + optional body |

HTTP is **stateless**: each request carries everything the server needs. The server does not remember that the same client asked something a second ago (cookies and tokens are how applications add memory on top; not covered here).

---

## A real server to talk to: `jwebserver`

The JDK ships a tiny static file server, `jwebserver` (Java 18+). It serves the files of one folder and nothing else. The lesson folder contains a `www/` folder with the three seed books:

```text
www/
├── index.html
├── books.json        (all three books as a JSON array)
└── books/
    ├── 1.json
    ├── 2.json
    └── 3.json
```

Started from the lesson folder, it prints where it listens and then logs one line per request:

```text
$ jwebserver -d www
Binding to loopback by default. For all interfaces use "-b 0.0.0.0" or "-b ::".
Serving /home/venix/proj/learn-java-springboot/code/part-3-spring-boot/32-how-the-web-works/www and subdirectories on 127.0.0.1 port 8000
URL http://127.0.0.1:8000/
...
127.0.0.1 - - [14/Dec/2026:16:59:55 -0800] "GET /books/2.json HTTP/1.1" 200 -
127.0.0.1 - - [14/Dec/2026:16:59:56 -0800] "POST /books.json HTTP/1.1" 405 -
```

It only understands `GET` and `HEAD`; anything else gets a real `405 Method Not Allowed`, which is useful for seeing errors too. `Ctrl+C` stops it.

---

## `curl`: a client on the command line

`curl` sends one HTTP request and prints the response body. The flags used in this course:

| Flag | Does |
| --- | --- |
| `-i` | include the status line and response headers in the output |
| `-I` | send `HEAD` instead of `GET` (headers only, no body) |
| `-v` | verbose: show the request lines (`>`) and response lines (`<`) |
| `-X METHOD` | use this method (`-X DELETE`, `-X PUT`) |
| `-d 'data'` | send this request body (and switch the method to `POST`) |
| `-H 'Name: value'` | add a request header |
| `-s` | silent: no progress meter (curl prints one when its output is piped, as in these captures) |

### `-i`: the whole response

```text
$ curl -si localhost:8000/books/2.json
HTTP/1.1 200 OK
Date: Tue, 15 Dec 2026 01:00:08 GMT
Last-modified: Tue, 15 Dec 2026 00:59:06 GMT
Content-type: application/json
Content-length: 77

{"id": 2, "title": "Clean Code", "author": "Robert C. Martin", "year": 2008}
```

Without `-i` only the last line (the body) would be printed. With `-I` the same headers come back with no body; that is what `HEAD` is for.

### `-v`: the request too

```text
$ curl -sv localhost:8000/books/2.json
...
> GET /books/2.json HTTP/1.1
> Host: localhost:8000
> User-Agent: curl/8.18.0
> Accept: */*
> 
* Request completely sent off
< HTTP/1.1 200 OK
< Date: Tue, 15 Dec 2026 01:00:08 GMT
< Last-modified: Tue, 15 Dec 2026 00:59:06 GMT
< Content-type: application/json
< Content-length: 77
< 
{ [77 bytes data]
* Connection #0 to host localhost:8000 left intact
{"id": 2, "title": "Clean Code", "author": "Robert C. Martin", "year": 2008}
```

(The first lines, about resolving `localhost` and connecting, are trimmed with `...`; captured output is trimmed like this wherever it says `...`.) Lines starting with `>` went to the server, lines with `<` came back, and `*` lines are curl's own commentary.

---

## Anatomy of a request and a response

HTTP/1.1 is **plain text**. A request is a request line, header lines, an empty line, and an optional body. A response has the same shape with a status line first. Every line ends with the two characters CR LF (`\r\n`).

```mermaid
flowchart LR
    subgraph REQ["request"]
        direction TB
        R1["request line<br/>POST /books HTTP/1.1"] --> R2["headers<br/>Host, Content-Type, Content-Length"]
        R2 --> R3["empty line"]
        R3 --> R4["body (optional)<br/>the JSON of a new book"]
    end
    subgraph RES["response"]
        direction TB
        S1["status line<br/>HTTP/1.1 201 Created"] --> S2["headers<br/>Location, Content-Type"]
        S2 --> S3["empty line"]
        S3 --> S4["body (optional)<br/>the saved book as JSON"]
    end
    REQ -- "over TCP" --> RES
```

[Exercise 1](../../code/part-3-spring-boot/32-how-the-web-works/Ex1RawHttp.java) proves it: it opens a plain `Socket`, writes those lines by hand, and prints exactly what comes back. No HTTP library is involved at all.

(HTTP/2 and HTTP/3 send the same information in a binary format, and HTTPS wraps it in encryption, but methods, paths, status codes and headers mean the same things. This course uses plain HTTP/1.1 on `localhost`.)

---

## Methods: what to do

The **method** (also called the verb) says what the client wants done with the resource named by the path.

| Method | Meaning | Has a request body? | Safe | Idempotent |
| --- | --- | --- | --- | --- |
| `GET` | read the resource | no | yes | yes |
| `HEAD` | like `GET`, but headers only | no | yes | yes |
| `POST` | create a new resource in a collection (or "process this") | yes | no | no |
| `PUT` | replace the resource with this one | yes | no | yes |
| `DELETE` | delete the resource | no | no | yes |
| `PATCH` | change part of the resource | yes | no | not necessarily |

- **Safe** means "only reads": a safe request must not change anything on the server.
- **Idempotent** means sending the request twice leaves the server in the same state as sending it once. `DELETE /books/3` twice: the book is gone either way (the second call may answer `404`, but the state is the same). `POST /books` twice creates **two** books.

These are promises a well-behaved server keeps, not something HTTP enforces. Clients and proxies rely on them, for example by retrying an idempotent request after a network error.

`jwebserver` accepts only the two safe read methods:

```text
$ curl -si -X DELETE localhost:8000/books/3.json
HTTP/1.1 405 Method Not Allowed
Date: Tue, 15 Dec 2026 01:00:08 GMT
Allow: HEAD, GET
Content-length: 0

```

`405` says "this resource exists, but not for that method", and the `Allow` header lists the methods it does accept.

---

## Status codes: how it went

The first digit of the three-digit status code gives the family; the client can react to that even for codes it doesn't know.

```mermaid
flowchart TD
    S["status code"] --> F1["1xx informational<br/>rare in practice"]
    S --> F2["2xx success<br/>200 OK, 201 Created, 204 No Content"]
    S --> F3["3xx redirection<br/>301 Moved Permanently, 304 Not Modified"]
    S --> F4["4xx client error<br/>400, 401, 403, 404, 405, 409"]
    S --> F5["5xx server error<br/>500 Internal Server Error, 503"]
```

The ones Part 3 uses:

| Code | Name | When |
| --- | --- | --- |
| `200` | OK | a successful `GET` or `PUT`, with a body |
| `201` | Created | a `POST` created something; `Location` header points at it |
| `204` | No Content | success with no body (typical for `DELETE`) |
| `301` | Moved Permanently | the resource lives at the `Location` URL instead |
| `400` | Bad Request | the request is malformed or invalid (lesson 43) |
| `404` | Not Found | no resource at this path |
| `405` | Method Not Allowed | the path exists, the method doesn't |
| `500` | Internal Server Error | the server's code failed (an uncaught exception) |

The rule of thumb: **4xx means the client should change its request; 5xx means the server has a problem.** (`jwebserver`'s `404` even comes with a small HTML page saying "File not found".)

---

## Headers: data about the data

Headers are `Name: value` lines. Names are case-insensitive (`jwebserver` writes `Content-type`, curl writes `Content-Type`; both are the same header).

| Header | Sent by | Says |
| --- | --- | --- |
| `Host` | client | which host name the request is for (required in HTTP/1.1) |
| `Accept` | client | which body formats the client would like back |
| `Content-Type` | both | the format of *this* message's body, e.g. `application/json` |
| `Content-Length` | both | the body size in bytes |
| `Location` | server | where the new (201) or moved (301) resource is |
| `Allow` | server | the methods a resource supports (with 405) |

Sending a body means telling the server what it is. `-d` sends it, `-H` labels it:

```text
$ curl -sv -d '{"title":"Refactoring"}' -H 'Content-Type: application/json' localhost:8000/books.json
...
> POST /books.json HTTP/1.1
> Host: localhost:8000
> User-Agent: curl/8.18.0
> Accept: */*
> Content-Type: application/json
> Content-Length: 23
> 
} [23 bytes data]
* upload completely sent off: 23 bytes
< HTTP/1.1 405 Method Not Allowed
...
```

curl picked `POST` on its own because of `-d`, and computed `Content-Length: 23` from the body. The static server refuses it; lesson 33's server will accept it.

---

## URLs: where

```text
http://localhost:8080/books/2?fields=title&lang=en#reviews
└┬─┘   └───┬───┘ └┬─┘└──┬───┘ └─────────┬────────┘ └──┬──┘
scheme    host   port  path          query        fragment
```

- The **path** names the resource. The server reads it, and that is where an id like `2` comes from.
- The **query** (after `?`) holds `name=value` pairs joined by `&`, typically for filtering, sorting or paging (`/books?author=Bloch`).
- The **fragment** (after `#`) never reaches the server; it is for the browser.
- With no port, `http` means 80 and `https` means 443.

Characters such as spaces, `&` or `中` must be **percent-encoded** in a URL: `Head First & Patterns` becomes `Head+First+%26+Patterns` in a query, and `中` becomes `%E4%B8%AD` (its UTF-8 bytes). [Exercise 5](../../code/part-3-spring-boot/32-how-the-web-works/Ex5UrlParts.java) takes URLs apart with `java.net.URI`.

---

## JSON: the body format

Web APIs almost always send data as **JSON** (JavaScript Object Notation), with `Content-Type: application/json`. It is plain text with six kinds of value:

```mermaid
flowchart TD
    V["JSON value"] --> O["object<br/>{ #quot;name#quot;: value, ... }"]
    V --> A["array<br/>[ value, value, ... ]"]
    V --> STR["string<br/>#quot;Clean Code#quot;"]
    V --> NUM["number<br/>2008 or 4.5"]
    V --> BOOL["boolean<br/>true or false"]
    V --> NUL["null"]
    O --> V
    A --> V
```

Objects and arrays contain values, so they nest. One book is an object; the list of books is an array of objects (`jq` is a command-line JSON tool; `.[1]` picks the second element and pretty-prints it):

```text
$ curl -s localhost:8000/books.json | jq '.[1]'
{
  "id": 2,
  "title": "Clean Code",
  "author": "Robert C. Martin",
  "year": 2008
}
```

Rules that trip people up:

- Keys and strings use **double quotes** only. `{'id': 2}` is not JSON.
- No trailing commas, no comments.
- Numbers have no quotes: `"year": 2008` is a number, `"year": "2008"` is a string.
- Inside strings, `"` and `\` must be escaped as `\"` and `\\`.

Java has no built-in JSON library. Lesson 33 builds JSON strings by hand ([Exercise 4](../../code/part-3-spring-boot/32-how-the-web-works/Ex4JsonByHand.java) shows how), and from lesson 38 on Spring Boot converts objects to and from JSON automatically with the Jackson library.

---

## REST: resources, URLs and verbs

**REST** (Representational State Transfer) is a *style* of designing an HTTP API, not a library or a standard you install. Its main ideas, in practice:

1. **Everything is a resource with a URL.** Nouns, not actions: `/books` and `/books/2`, never `/getBook?id=2` or `/deleteBook`.
2. **The method is the verb.** `GET` reads, `POST` creates, `PUT` replaces, `DELETE` deletes. The same URL does different things depending on the method.
3. **A representation travels, not the object itself.** The server sends a JSON *representation* of book 2; its Java object stays on the server.
4. **Status codes and headers carry the outcome.** `201` + `Location` after creating, `404` for a missing book, rather than `200` with `{"error": ...}` in the body.
5. **Stateless.** Each request stands on its own.

Collections and their items are the usual pattern:

```mermaid
flowchart LR
    C["/books<br/>the collection"] --> I1["/books/1"]
    C --> I2["/books/2"]
    C --> I3["/books/3"]
    G1["GET: list all"] -.-> C
    P1["POST: add a new book"] -.-> C
    G2["GET: read one"] -.-> I2
    U2["PUT: replace it"] -.-> I2
    D2["DELETE: remove it"] -.-> I2
```

### The `/books` API (designed on paper)

This is the API that lessons 33, 35 and 38 onwards implement, first in plain Java and then with Spring Boot. A book has `id` (a number the server assigns), `title`, `author` and `year`.

| Request | Body sent | Success response | Failure |
| --- | --- | --- | --- |
| `GET /books` | none | `200 OK`, JSON array of books | |
| `GET /books/{id}` | none | `200 OK`, one book | `404` if no such id |
| `POST /books` | a book without `id` | `201 Created`, `Location: /books/4`, the saved book | `400` if invalid |
| `PUT /books/{id}` | a full book | `200 OK`, the updated book | `404`, `400` |
| `DELETE /books/{id}` | none | `204 No Content` | `404` |

`{id}` is a placeholder for a number in the path. Any other method on `/books` or `/books/{id}` (say, `DELETE /books`) is a `405`; any other path is a `404`. [Exercise 6](../../code/part-3-spring-boot/32-how-the-web-works/Ex6BooksApi.java) writes this table down in Java and decides which answer each request should get.

---

## A Java client: `java.net.http.HttpClient`

Java 11+ has an HTTP client in the standard library. Three types do the work:

| Type | Role |
| --- | --- |
| `HttpClient` | sends requests; create one and reuse it |
| `HttpRequest` | method, URI, headers, body; built with a builder |
| `HttpResponse<T>` | status code, headers, and the body as a `T` (here `String`) |

```java
HttpClient client = HttpClient.newHttpClient();
HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:8000/books/2.json"))
        .header("Accept", "application/json")
        .GET()
        .build();
HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
response.statusCode();   // 200
response.body();         // {"id": 2, "title": "Clean Code", ...}
```

A body is attached with a `BodyPublisher`, e.g. `.POST(HttpRequest.BodyPublishers.ofString(json))`, or `.method("DELETE", BodyPublishers.noBody())` for any method name. `send` blocks until the response arrives; a `4xx` or `5xx` status is a normal response, not an exception. Only network failures (such as nothing listening on the port) throw, e.g. `java.net.ConnectException`.

Two defaults worth knowing: the client does **not** follow redirects unless built with `.followRedirects(HttpClient.Redirect.NORMAL)` ([Exercise 3](../../code/part-3-spring-boot/32-how-the-web-works/Ex3StatusCodes.java)), and it prefers HTTP/2, falling back to HTTP/1.1 when the server doesn't support it.

### Full example: `HttpPeek`

[`HttpPeek.java`](../../code/part-3-spring-boot/32-how-the-web-works/HttpPeek.java) is a tiny `curl -v`: it takes an optional method, a URL and an optional JSON body, prints the request it sends, then the status, the response headers and the body.

With `jwebserver -d www` running:

```text
$ java -cp out HttpPeek http://localhost:8000/books/2.json
> GET /books/2.json HTTP/1.1
> Host: localhost:8000
> Accept: application/json

< status 200 (HTTP_1_1)
< content-length: 77
< content-type: application/json
< date: Tue, 15 Dec 2026 00:59:55 GMT
< last-modified: Tue, 15 Dec 2026 00:59:06 GMT
<
{"id": 2, "title": "Clean Code", "author": "Robert C. Martin", "year": 2008}
```

```text
$ java -cp out HttpPeek POST http://localhost:8000/books.json '{"title":"Refactoring"}'
> POST /books.json HTTP/1.1
> Host: localhost:8000
> Accept: application/json
> Content-Type: application/json
>
> {"title":"Refactoring"}

< status 405 (HTTP_1_1)
< allow: HEAD, GET
< content-length: 0
< date: Tue, 15 Dec 2026 00:59:56 GMT
<
(empty body)
```

The JDK hands back response header names in lower case and sorted (`HttpHeaders` is case-insensitive, so `firstValue("Content-Type")` still finds them). The `Host` line is printed by `HttpPeek` itself; the client adds that header on its own. `HttpPeek` builds its client with `.version(HttpClient.Version.HTTP_1_1)`; without that, the client would add extra headers asking the server to upgrade to HTTP/2, and the printed request would not match what was really sent.

---

## Exercises

All code for this lesson is in [`code/part-3-spring-boot/32-how-the-web-works/`](../../code/part-3-spring-boot/32-how-the-web-works/). Exercises 1–3 and `HttpPeek` need `jwebserver` running in a second terminal; 4–6 need no server.

```bash
cd code/part-3-spring-boot/32-how-the-web-works
jwebserver -d www            # terminal 1: serves www/ on port 8000, Ctrl+C stops it
javac -d out *.java          # terminal 2
java -cp out HttpPeek http://localhost:8000/books/2.json
java -cp out Ex1RawHttp      # ...and so on for each class
```

Dates in the output are from the capture run and change every time.

### 1. HTTP is text: [`Ex1RawHttp.java`](../../code/part-3-spring-boot/32-how-the-web-works/Ex1RawHttp.java)

```text
--- sent 71 characters ---
GET /books/1.json HTTP/1.1\r\n
Host: localhost:8000\r\n
Connection: close\r\n
\r\n
--- received 231 characters ---
HTTP/1.1 200 OK\r\n
Date: Tue, 15 Dec 2026 00:59:56 GMT\r\n
Last-modified: Tue, 15 Dec 2026 00:59:06 GMT\r\n
Content-type: application/json\r\n
Content-length: 77\r\n
\r\n
{"id": 1, "title": "Effective Java", "author": "Joshua Bloch", "year": 2018}
```

Four hand-written lines over a `Socket` are a complete request; the program prints each `\r\n` visibly. `Connection: close` asks the server to close the connection after answering, so `readAllBytes()` knows where the response ends.

### 2. Methods and 405: [`Ex2Methods.java`](../../code/part-3-spring-boot/32-how-the-web-works/Ex2Methods.java)

```text
method   status body size  Allow          Content-length
GET      200    77         -              77
HEAD     200    0          -              77
POST     405    0          HEAD, GET      0
PUT      405    0          HEAD, GET      0
DELETE   405    0          HEAD, GET      0
OPTIONS  405    0          HEAD, GET      0
```

`HEAD` reports the same `Content-length: 77` as `GET` but sends no body. Every method the file server can't perform gets `405` with an `Allow` header.

### 3. Status codes and redirects: [`Ex3StatusCodes.java`](../../code/part-3-spring-boot/32-how-the-web-works/Ex3StatusCodes.java)

```text
-- default client --
GET /books.json     -> 200  2xx success
GET /books/3.json   -> 200  2xx success
GET /books/99.json  -> 404  4xx client error
GET /books          -> 301  3xx redirection  Location: /books/
GET /books/         -> 200  2xx success
-- client with Redirect.NORMAL --
GET /books -> 200 from http://localhost:8000/books/, Content-type: text/html; charset=UTF-8
```

`status / 100` gives the family. For the folder `/books` the server answers `301` pointing to `/books/`; the default client stops there, while one built with `Redirect.NORMAL` follows it and ends at the HTML directory listing.

### 4. JSON by hand: [`Ex4JsonByHand.java`](../../code/part-3-spring-boot/32-how-the-web-works/Ex4JsonByHand.java)

```text
one object:
{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}
an array of objects:
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008},{"id":3,"title":"Head First Design Patterns","author":"Eric Freeman","year":2004}]
escaping:
"The \"Gang of Four\" book"
"C:\\books\\new"
"line one\nline two"
"中文"
all six value types in one object:
{"string":"Clean Code","number":2008,"decimal":4.5,"boolean":true,"nothing":null,"array":[1,2,3],"object":{"id":2}}
what toString() gives instead (not JSON):
Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
```

A `Book` record becomes JSON through string building, with numbers left unquoted and quotes, backslashes and newlines escaped; Chinese characters need no escaping. A record's `toString()` looks similar but is not JSON.

### 5. URLs and encoding: [`Ex5UrlParts.java`](../../code/part-3-spring-boot/32-how-the-web-works/Ex5UrlParts.java)

```text
scheme   http
host     localhost
port     8080
path     /books/2
query    fields=title&lang=en
fragment reviews
no port given -> getPort() = -1 (https means 443)
segments  | books | 2  (first is empty)
id       2
encode   Head First & Patterns -> Head+First+%26+Patterns
encode   中 -> %E4%B8%AD
decode   Head+First+%26+Patterns -> Head First & Patterns
raw query     q=Head+First+%26+Patterns
decoded query q=Head+First+&+Patterns
```

Taking the path apart is how a server finds the `2` in `/books/2` (lesson 33 cuts off the `/books/` prefix and parses the rest). The last line is a trap: `URI.getQuery()` decodes `%26` to `&` but leaves `+` alone, which makes the decoded query ambiguous; `URLDecoder` (which turns `+` into a space) applied to each raw value is the correct way.

### 6. The `/books` API as a table: [`Ex6BooksApi.java`](../../code/part-3-spring-boot/32-how-the-web-works/Ex6BooksApi.java)

```text
The /books API:
  GET    /books       list all books  200 OK + JSON array
  GET    /books/{id}  one book        200 OK + JSON object
  POST   /books       create a book   201 Created + Location
  PUT    /books/{id}  replace a book  200 OK + JSON object
  DELETE /books/{id}  delete a book   204 No Content
Requests:
  GET    /books      => list all books -> 200 OK + JSON array
  GET    /books/2    => one book -> 200 OK + JSON object
  POST   /books      => create a book -> 201 Created + Location
  PUT    /books/2    => replace a book -> 200 OK + JSON object
  DELETE /books/3    => delete a book -> 204 No Content
  DELETE /books      => 405 Method Not Allowed
  POST   /books/2    => 405 Method Not Allowed
  GET    /books/abc  => 404 Not Found
  GET    /authors    => 404 Not Found
```

The matcher first looks for any endpoint whose path pattern fits, then for one whose method fits: a known path with the wrong method is `405`, an unknown path (including a non-numeric id) is `404`. Lesson 33 writes this routing logic inside a real server, with one difference: there `/books/abc` matches the `/books/{id}` shape and the bad id is answered with `400`.

---

## Recap

- HTTP is a request/response conversation: the client sends **method + path + headers + optional body**, the server answers **status + headers + optional body**. HTTP/1.1 is plain text lines ending in `\r\n`.
- **Methods**: `GET` reads, `POST` creates, `PUT` replaces, `DELETE` deletes, `HEAD` is `GET` without a body. `GET`/`HEAD` are safe; `GET`, `HEAD`, `PUT`, `DELETE` are idempotent; `POST` is neither.
- **Status codes** by family: 2xx success (`200`, `201`, `204`), 3xx redirect (`301`), 4xx client error (`400`, `404`, `405`), 5xx server error (`500`).
- **Headers** describe the message: `Content-Type`, `Content-Length`, `Accept`, `Location`, `Allow`, `Host`.
- A URL is scheme, host, port, path, query, fragment; special characters are percent-encoded.
- **JSON** has objects, arrays, strings, numbers, booleans and `null`; double quotes only, no trailing commas.
- **REST** means resources as noun URLs (`/books`, `/books/{id}`), methods as verbs, and outcomes as status codes.
- `curl -i`, `-I`, `-v`, `-X`, `-d`, `-H` inspect any HTTP server; `jwebserver` is a real static server built into the JDK.
- `java.net.http.HttpClient` sends requests from Java; error statuses are normal responses, and redirects are not followed by default.
- The `/books` API designed here (`GET`, `POST` on `/books`; `GET`, `PUT`, `DELETE` on `/books/{id}`) is built by hand in lesson 33 and with Spring Boot from lesson 38.

---

<!-- nav -->
[← 31 — Gradle at a glance (vs Maven)](../part-2-ecosystem/31-gradle-at-a-glance.md) · [📋 Roadmap](../ROADMAP.md) · [33 — A web server in plain Java (`HttpServer`) →](33-a-web-server-in-plain-java.md)
<!-- /nav -->
