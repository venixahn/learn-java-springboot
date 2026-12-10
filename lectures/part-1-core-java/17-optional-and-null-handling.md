# 17 — `Optional` & null handling

<!-- nav -->
[← 16 — Streams](16-streams.md) · [📋 Roadmap](../ROADMAP.md) · [18 — Packages, imports & access modifiers →](18-packages-imports-and-access-modifiers.md)
<!-- /nav -->

> **Goal:** Know where `null`s come from, stop them early with the `Objects` helpers and checked constructors, and use `Optional<T>` to make "there might be no value" part of a method's return type, without the common misuses.

## The null problem

Lesson 07 introduced `null`, "this reference points to no object", and the `NullPointerException` you get when you use it. Tony Hoare, who added null references to ALGOL W in 1965, later called them his "billion-dollar mistake": every reference type quietly allows one extra value that has none of the type's methods.

The trouble isn't `null` itself; it is that nothing in a type like `String` says whether `null` is possible. A `null` usually sneaks in through one of three doors ([Exercise 1](../../code/part-1-core-java/17-optional-and-null-handling/Ex1NullSources.java)):

```java
settings.theme              // a field that was never set: null
capitals.get("Peru")        // Map.get with a missing key: null
findCustomer("Bob")         // a method that signals "not found" with null
```

```mermaid
flowchart LR
    F["unset reference field"] --> V["a variable that<br/>holds null"]
    M["Map.get(missing key)"] --> V
    R["method returns null<br/>for #quot;not found#quot;"] --> V
    V -- "printed or compared<br/>with == null" --> OK["fine"]
    V -- "a method is called on it,<br/>a field is read,<br/>or it is unboxed" --> NPE["NullPointerException,<br/>often far from where<br/>the null came from"]
```

Holding or printing a `null` is harmless (`get("Peru") = null`). Only *using* it throws, and that can happen many lines, or many methods, after the `null` came in.

### Helpful messages on a chained call

The helpful NPE messages from lesson 07 are most useful on a chain of calls, because they name the link that was `null`. A customer record whose address is missing:

```java
Ex1Customer linus = new Ex1Customer("Linus", null);
linus.address().city().length();
```

This throws:

```text
Exception in thread "main" java.lang.NullPointerException: Cannot invoke "Ex1Address.city()" because the return value of "Ex1Customer.address()" is null
	at Ex1NullSources.main(Ex1NullSources.java:46)
```

So `address()` returned `null`, not `city()`. The same message format covers the other two doors: `because the return value of "java.util.Map.get(Object)" is null` and `because the return value of "Ex1NullSources.findCustomer(String)" is null`. The message tells you *where* the `null` was used. It can't tell you *why* it was there, and that is what the rest of this lesson is about.

---

## Defending without `Optional`: the `Objects` helpers

`java.util.Objects` (with an **s**) is a class of static helpers, many of them about `null` ([Exercise 2](../../code/part-1-core-java/17-optional-and-null-handling/Ex2ObjectsHelpers.java)). Here `nickname` is `null`:

| Call | Result |
|---|---|
| `Objects.requireNonNull(nickname)` | throws `java.lang.NullPointerException` (no message) |
| `Objects.requireNonNull(nickname, "nickname must not be null")` | throws `java.lang.NullPointerException: nickname must not be null` |
| `Objects.requireNonNull("Ada")` | returns `"Ada"`, so it can be used inline |
| `Objects.requireNonNullElse(nickname, "guest")` | `"guest"` (the default must not be `null` itself, or it throws `NullPointerException: defaultObj`) |
| `Objects.equals(nickname, "Ada")` | `false`, never throws; `Objects.equals(null, null)` is `true` |
| `Objects.toString(nickname, "-")` | `"-"`; plain `String.valueOf(nickname)` gives `"null"` |
| `Objects.isNull(x)` / `Objects.nonNull(x)` | `x == null` / `x != null`, handy as method references (`filter(Objects::nonNull)`) |

Two older idioms do the same job for the most common cases:

```java
nickname.equals("Ada")             // throws NullPointerException
"Ada".equals(nickname)             // false: the literal is never null
stock.getOrDefault("kiwi", 0)      // 0 instead of null (lesson 13)
```

Putting the known non-null value on the left of `equals` ("Yoda style") makes the comparison safe. `Objects.equals(a, b)` is the general version, for when neither side is a literal.

---

## Fail fast

`requireNonNull` returns its argument, so it fits straight into a constructor. Compare two classes with the same `label()` method ([Exercise 3](../../code/part-1-core-java/17-optional-and-null-handling/Ex3FailFast.java)):

```java
Ex3LazyTicket(String owner) {
    this.owner = owner;                                               // stores null quietly
}

Ex3StrictTicket(String owner) {
    this.owner = Objects.requireNonNull(owner, "owner must not be null");
}
```

```text
lazy ticket created
lazy.label() -> Cannot invoke "String.toUpperCase()" because "this.owner" is null
new Ex3StrictTicket(null) -> owner must not be null
```

The lazy ticket accepts `null` and fails later in `label()`. In a real program that might be another class, minutes later, and the stack trace points at `label()`, not at whoever passed the `null`. The strict ticket throws **in the constructor**, so the trace leads straight to the bad caller.

```mermaid
sequenceDiagram
    participant C as caller
    participant L as Ex3LazyTicket
    participant S as Ex3StrictTicket
    C->>L: new Ex3LazyTicket(null)
    L-->>C: object created, owner is null
    Note over C,L: ... much later, maybe elsewhere ...
    C->>L: label()
    L-->>C: NullPointerException in label()
    C->>S: new Ex3StrictTicket(null)
    S-->>C: NullPointerException right here, with a message
```

A record does the same in its **compact constructor** (lesson 11):

```java
record Ex3Seat(String row, int number) {
    Ex3Seat {
        Objects.requireNonNull(row, "row must not be null");
    }
}
```

`new Ex3Seat(null, 7)` throws `NullPointerException: row must not be null`, so every `Ex3Seat` that exists has a row. That is the real payoff of failing fast: code that receives an `Ex3Seat` never needs to check.

### Return empty collections, not `null`

A method that returns a collection should return an **empty** one when there is nothing to return. Callers can then loop, call `size()` or stream without a check:

```java
static List<String> tags(String topic) {
    return TAGS.getOrDefault(topic, List.of());   // never null
}
```

Exercise 3 shows both versions: a for-each over `tags("rust")` simply runs 0 times, while the same loop over a version that returns `TAGS.get(topic)` throws `Cannot invoke "java.util.List.iterator()" because the return value of "Ex3FailFast.tagsOrNull(String)" is null`. (A for-each over a collection calls `iterator()`, lesson 13.)

---

## `Optional<T>`: a box for "maybe a value"

For a single value that may be missing, `java.util.Optional<T>` makes the "maybe" part of the type. A method declared as `Optional<Customer> findCustomer(String name)` can't be mistaken for one that always finds a customer, and the compiler won't let you call `name()` on the box directly.

```mermaid
flowchart LR
    subgraph Full["Optional[Ada]"]
        A["one value: #quot;Ada#quot;"]
    end
    subgraph Empty["Optional.empty"]
        E["nothing inside"]
    end
    O["an Optional of String<br/>is always one of these two"] --> Full
    O --> Empty
```

The `Optional` object itself is never supposed to be `null`; *its content* may be absent. It holds at most one value, it can't be changed once created, and its `toString` shows which case it is.

### Creating one

[Exercise 4](../../code/part-1-core-java/17-optional-and-null-handling/Ex4CreatingOptional.java):

```java
Optional.of("Ada")           // Optional[Ada]
Optional.ofNullable(null)    // Optional.empty
Optional.ofNullable("Ada")   // Optional[Ada]
Optional.empty()             // Optional.empty
Optional.of(null)            // throws NullPointerException
```

| Factory | Use when |
|---|---|
| `Optional.of(value)` | the value is definitely not `null`; a `null` here is a bug, so it throws (from `Objects.requireNonNull`, without a message) |
| `Optional.ofNullable(value)` | the value may be `null`, e.g. the result of `Map.get`; this is the bridge from null-returning code |
| `Optional.empty()` | you know there is no value |

`isPresent()` and `isEmpty()` ask which case it is. Two empty `Optional`s are `equals`, and two holding equal values are too.

### Getting the value out

| Method | If a value is present | If empty |
|---|---|---|
| `get()` | the value | throws `NoSuchElementException: No value present` |
| `orElseThrow()` | the value | the same exception; same as `get()` but the name says so |
| `orElseThrow(() -> new X(...))` | the value | throws your exception |
| `orElse(other)` | the value | `other` |
| `orElseGet(() -> ...)` | the value | calls the supplier and returns its result |

An empty `Optional` that is unwrapped anyway gives:

```text
Exception in thread "main" java.util.NoSuchElementException: No value present
	at java.base/java.util.Optional.orElseThrow(Optional.java:377)
	at Ex4CreatingOptional.main(Ex4CreatingOptional.java:47)
```

`get()` and `orElseThrow()` do the same thing. Prefer `orElseThrow()`: `get()` reads like it always works, which is why it is so often called without a check. With a supplier, the exception can say what was missing: `java.lang.IllegalStateException: no nickname on file`.

### `orElse` vs `orElseGet`

They look interchangeable, but `orElse(x)` is an ordinary method call: Java evaluates the argument `x` **before** calling it, whether or not the Optional has a value. `orElseGet` takes a `Supplier` (lesson 15), which only runs if needed ([Exercise 5](../../code/part-1-core-java/17-optional-and-null-handling/Ex5OrElseVsOrElseGet.java)). `loadDefault()` prints a line each time it runs:

```text
present.orElse(loadDefault()):
    loadDefault() runs
    -> cached
present.orElseGet(Ex5OrElseVsOrElseGet::loadDefault):
    -> cached
```

The `orElse` call ran `loadDefault()` and threw its result away. For a constant like `orElse("guest")` that costs nothing, so use `orElse`. For anything expensive or with side effects (a database query, a log line, creating an object) use `orElseGet`.

---

## Working inside the box

Instead of unwrapping and checking, you can pass functions to the `Optional` and let it decide whether to call them. All of these except `stream()` return an `Optional` (or nothing), so they chain ([Exercise 6](../../code/part-1-core-java/17-optional-and-null-handling/Ex6OptionalChains.java)). `emailOf(user)` returns `Optional.ofNullable(EMAILS.get(user))`, with an email for `ada` and `linus` only:

| Method | What it does | Example | Result |
|---|---|---|---|
| `map(f)` | apply `f` to the value | `emailOf("ada").map(String::toLowerCase)` | `Optional[ada@example.org]` |
| `filter(p)` | keep the value only if `p` is true | `emailOf("linus").filter(e -> e.endsWith(".org"))` | `Optional.empty` |
| `flatMap(f)` | like `map`, for an `f` that returns an `Optional` | `emailOf("ada").flatMap(e -> domainOf(e))` | `Optional[Example.org]` |
| `ifPresent(c)` | run `c` with the value, if any | `emailOf("ada").ifPresent(e -> send(e))` | runs `send` |
| `ifPresentOrElse(c, r)` | run `c` with the value, or `r` if empty | | one of the two runs |
| `or(() -> other)` | if empty, use another `Optional` | `emailOf("bob").or(() -> emailOf("linus"))` | `Optional[linus@kernel.example]` |
| `stream()` | a stream of 0 or 1 elements | `emailOf("bob").stream().toList()` | `[]` |

On an empty `Optional`, `map`, `filter` and `flatMap` don't call their function at all; they just pass the empty along. That is what makes a chain safe: one missing link and the rest is skipped.

```mermaid
flowchart LR
    S1["findBook(10)<br/>Optional[Book Dune]"] -- "flatMap(Book::borrower)" --> S2["Optional[1]"]
    S2 -- "flatMap(findMember)" --> S3["Optional[Member Ada]"]
    S3 -- "map(Member::name)" --> S4["Optional[Ada]"]
    S4 -- "orElse(#quot;nobody#quot;)" --> R1["Ada"]
    T1["findBook(14)<br/>Optional.empty"] -- "flatMap: skipped" --> T2["Optional.empty"]
    T2 -- "flatMap: skipped" --> T3["Optional.empty"]
    T3 -- "map: skipped" --> T4["Optional.empty"]
    T4 -- "orElse(#quot;nobody#quot;)" --> R2["nobody"]
```

Two details from Exercise 6:

- If the function given to `map` returns `null`, the result is `Optional.empty`, not a box holding `null`.
- `map` with a function that already returns an `Optional` double-wraps: `Optional[Optional[Example.org]]`. `flatMap` "flattens" it to `Optional[Example.org]`. It is the same idea as `flatMap` on streams in lesson 16.

### `Optional.stream()` with streams

`stream()` turns an `Optional` into a stream of zero or one elements. Inside a stream pipeline, `flatMap(Optional::stream)` therefore drops the empties and unwraps the rest in one step:

```java
List<String> found = List.of("ada", "bob", "linus", "grace").stream()
        .map(Ex6OptionalChains::emailOf)      // Stream<Optional<String>>
        .flatMap(Optional::stream)            // Stream<String>, empties gone
        .toList();
// [Ada@Example.org, linus@kernel.example]
```

### Which method to reach for

```mermaid
flowchart TB
    Q1{"Is a missing value<br/>a bug or an error?"} -- "yes" --> T["orElseThrow()<br/>or orElseThrow(supplier)"]
    Q1 -- "no" --> Q2{"Only want to do<br/>something if present?"}
    Q2 -- "yes" --> IP["ifPresent<br/>or ifPresentOrElse"]
    Q2 -- "no, need a value" --> Q3{"Is the fallback<br/>a cheap constant?"}
    Q3 -- "yes" --> OE["orElse(constant)"]
    Q3 -- "no" --> OG["orElseGet(supplier)<br/>or or(supplier)"]
```

Transform first with `map`/`flatMap`/`filter`, and unwrap once, at the end.

---

## Using `Optional` well

`Optional` was added in Java 8 for one job: as the **return type** of a method that might have no result, such as `Stream.findFirst()` and `Stream.max(...)`. Outside that job it usually makes code worse ([Exercise 7](../../code/part-1-core-java/17-optional-and-null-handling/Ex7OptionalPitfalls.java)):

| Do | Don't |
|---|---|
| return `Optional<T>` from a method that may find nothing (`findById`, `findFirst`) | declare fields as `Optional<T>`; keep a plain (nullable) field and wrap it in a getter, as `LibraryDemo` does |
| take a plain `T` parameter and offer an overload without it | take `Optional<T>` parameters: the caller must wrap every argument, and can still pass `null` |
| return an empty `List`, `Set` or `Map` | return `Optional<List<T>>`: an empty list already means "nothing" |
| return `Optional.empty()` | ever return `null` from a method declared to return `Optional` |
| `orElse`, `orElseGet`, `orElseThrow`, `map`, `ifPresent` | call `get()` without checking; and `if (o.isPresent()) o.get()` is just `if (x != null)` in a longer form |
| `OptionalInt`, `OptionalLong`, `OptionalDouble` for primitives | `Optional<Integer>` where an `OptionalInt` would do |

The worst misuse is a method declared to return `Optional` that returns `null`. The caller trusts the type, skips the check, and gets the old exception back:

```text
badLookup("x").isPresent() -> Cannot invoke "java.util.Optional.isPresent()" because the return value of "Ex7OptionalPitfalls.badLookup(String)" is null
```

An `Optional` parameter shows the same problem from the other side: `greetBad(null)` compiles and throws a `NullPointerException` inside `greetBad`. Overloads, `greet(String name)` and `greet()`, express "the name is optional" with no wrapping at all.

`Optional` also costs an extra object per value, and it isn't `Serializable`, so frameworks that save fields to disk or send them over the network don't expect it there. Both are further reasons to keep it out of fields.

### Primitive optionals

Lesson 16's `IntStream.max()` returns an `OptionalInt`, not an `Optional<Integer>`, to avoid boxing. It works the same way, with the value read by `getAsInt()`:

```text
max of [4, 9, 2] = OptionalInt[9], getAsInt() = 9
max of []        = OptionalInt.empty, orElse(-1) = -1
```

`OptionalInt` has `isPresent`, `orElse`, `orElseGet`, `orElseThrow` and `ifPresent`, but no `map`, `filter` or `flatMap`. `OptionalLong` and `OptionalDouble` are the same for `long` and `double`.

### `@Nullable` annotations

Some libraries go another way: they mark parameters and return types with annotations such as `@Nullable` and `@NonNull` (from JSpecify, which Spring now uses; from JetBrains; or older Spring versions' own). These don't change what Java does at run time; they let IDEs and static checkers warn about a possible `null` before the code runs. You'll meet them in Spring's source code; they aren't part of the JDK.

---

## Full example

### [`LibraryDemo.java`](../../code/part-1-core-java/17-optional-and-null-handling/LibraryDemo.java)

A small library with `Member` and `Book` records, held in maps inside a `Library` class. It puts the lesson's rules together:

- The records fail fast: their compact constructors reject a `null` name or title.
- Fields that may be absent stay plain: `Member.email` is a `String` and `Book.borrowerId` an `Integer`, both `null` when missing. Each is wrapped on the way out by a method like `Optional<String> contactEmail()`.
- The lookups are **repository-style**: `findBook(int id)` returns `Optional<Book>` via `Optional.ofNullable(books.get(id))`. Spring Data's `findById` does exactly this (lesson 37).
- `booksBorrowedBy(memberId)` returns a list, empty when there are none, and compares with `Objects.equals` because `borrowerId` may be `null`.

The core is one `flatMap` chain through three lookups that can each come back empty: no such book, no borrower, or a borrower id with no member:

```java
Optional<Member> borrowerOf(int bookId) {
    return findBook(bookId)                 // Optional<Book>
            .flatMap(Book::borrower)        // Optional<Integer>
            .flatMap(this::findMember);     // Optional<Member>
}
```

```text
10 Dune            borrowed by Ada
11 Emma            borrowed by Linus
12 Ulysses         borrowed by nobody
13 Hamlet          borrowed by nobody
14 (no such book)  borrowed by nobody
remind ada@example.org about book 10
book 11: no one to email
book 12: no one to email
titles for ids [12, 14, 10]: [Ulysses, Dune]
borrowed by Ada: 1, by member 7: []
java.lang.IllegalArgumentException: no book with id 14
```

Books 12, 13 and 14 each break the chain at a different link (no borrower, unknown member, no book), and all three end at `orElse("nobody")` with no `if` in sight. Book 11's borrower exists but has no email, so `flatMap(Member::contactEmail)` ends empty and `ifPresentOrElse` takes the "else" branch. `flatMap(Optional::stream)` skips the missing id 14, and `orElseThrow` with a supplier turns "not found" into an exception with a useful message.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/17-optional-and-null-handling/`](../../code/part-1-core-java/17-optional-and-null-handling/). Compile and run it from there:

```bash
cd code/part-1-core-java/17-optional-and-null-handling
javac -d out *.java
java -cp out LibraryDemo
java -cp out Ex1NullSources      # ...and so on for each class
```

### 1. Where nulls come from: [`Ex1NullSources.java`](../../code/part-1-core-java/17-optional-and-null-handling/Ex1NullSources.java)

```text
unset field:   theme = null, fontSize = 0
missing key:   get("Peru") = null
not found:     findCustomer("Bob") = null
Cannot invoke "String.toUpperCase()" because the return value of "java.util.Map.get(Object)" is null
Cannot invoke "Ex1Customer.name()" because the return value of "Ex1NullSources.findCustomer(String)" is null
6
Exception in thread "main" java.lang.NullPointerException: Cannot invoke "Ex1Address.city()" because the return value of "Ex1Customer.address()" is null
	at Ex1NullSources.main(Ex1NullSources.java:46)
```

All three doors produce a `null` that prints without trouble. Each NPE message names the call that returned `null`; on the chain `address().city().length()`, it is `address()`.

### 2. The `Objects` helpers: [`Ex2ObjectsHelpers.java`](../../code/part-1-core-java/17-optional-and-null-handling/Ex2ObjectsHelpers.java)

```text
requireNonNull(null)          -> java.lang.NullPointerException
requireNonNull(null, message) -> java.lang.NullPointerException: nickname must not be null
requireNonNull("Ada") returns Ada
requireNonNullElse(null, "guest") = guest
requireNonNullElse("Ada", "guest") = Ada
requireNonNullElse(null, null) -> java.lang.NullPointerException: defaultObj
nickname.equals("Ada") -> NullPointerException
"Ada".equals(nickname)       = false
Objects.equals(nickname, "Ada") = false
Objects.equals(null, null)    = true
String.valueOf(nickname)          = null
Objects.toString(nickname, "-")   = -
Objects.isNull / nonNull          = true / false
stock.get("kiwi")             = null
stock.getOrDefault("kiwi", 0) = 0
```

The message overload of `requireNonNull` is the one to use: the bare version throws with no message at all. Every helper after it turns a possible NPE into a plain value.

### 3. Fail fast: [`Ex3FailFast.java`](../../code/part-1-core-java/17-optional-and-null-handling/Ex3FailFast.java)

```text
lazy ticket created
lazy.label() -> Cannot invoke "String.toUpperCase()" because "this.owner" is null
new Ex3StrictTicket(null) -> owner must not be null
new Ex3Seat(null, 7) -> row must not be null
Ex3Seat[row=F, number=7]
tags("java") = [jvm, oop], tags("rust") = []
loop over tags("rust") ran 0 times
loop over tagsOrNull("rust") -> Cannot invoke "java.util.List.iterator()" because the return value of "Ex3FailFast.tagsOrNull(String)" is null
```

The unchecked class fails late, in another method; the checked class and the record fail in the constructor, with a message. An empty list needs no check; a `null` list breaks the for-each.

### 4. Creating and unwrapping `Optional`: [`Ex4CreatingOptional.java`](../../code/part-1-core-java/17-optional-and-null-handling/Ex4CreatingOptional.java)

```text
of("Ada")          = Optional[Ada]
ofNullable(null)   = Optional.empty
empty()            = Optional.empty
ofNullable("Ada")  = Optional[Ada]
of(null)           -> java.lang.NullPointerException
  thrown at java.base/java.util.Objects.requireNonNull(Objects.java:220)
a.isPresent() true, a.isEmpty() false
b.isPresent() false, b.isEmpty() true
b.equals(c) true, a.equals(Optional.of("Ada")) true
a.get()         = Ada
a.orElseThrow() = Ada
b.get()         -> java.util.NoSuchElementException: No value present
b.orElseThrow() -> java.util.NoSuchElementException: No value present
b.orElseThrow(supplier) -> java.lang.IllegalStateException: no nickname on file
Exception in thread "main" java.util.NoSuchElementException: No value present
	at java.base/java.util.Optional.orElseThrow(Optional.java:377)
	at Ex4CreatingOptional.main(Ex4CreatingOptional.java:47)
```

`Optional.of(null)` fails inside `Objects.requireNonNull`, so the mistake is caught where the box is made. `get()` and `orElseThrow()` fail identically on an empty box; the supplier version picks the exception.

### 5. `orElse` vs `orElseGet`: [`Ex5OrElseVsOrElseGet.java`](../../code/part-1-core-java/17-optional-and-null-handling/Ex5OrElseVsOrElseGet.java)

```text
present.orElse(loadDefault()):
    loadDefault() runs
    -> cached
present.orElseGet(Ex5OrElseVsOrElseGet::loadDefault):
    -> cached
empty.orElse(loadDefault()):
    loadDefault() runs
    -> default
empty.orElseGet(Ex5OrElseVsOrElseGet::loadDefault):
    loadDefault() runs
    -> default
loadDefault() ran 3 times, needed 2
empty.orElse("guest") -> guest   (a constant: orElse is fine)
```

`orElse` runs its argument every time, even when the result is thrown away; `orElseGet` runs the supplier only for the empty Optional.

### 6. `map`, `flatMap`, `filter` and friends: [`Ex6OptionalChains.java`](../../code/part-1-core-java/17-optional-and-null-handling/Ex6OptionalChains.java)

```text
map:      Optional[ada@example.org]
map:      Optional.empty
map->null Optional.empty
filter:   Optional[Ada@Example.org]
filter:   Optional.empty
map with an Optional-returning function:     Optional[Optional[Example.org]]
flatMap with an Optional-returning function: Optional[Example.org]
ifPresent: send to Ada@Example.org
ifPresentOrElse: bob has no email
or:       Optional[linus@kernel.example]
stream(): [Ada@Example.org] and []
emails of 4 users: [Ada@Example.org, linus@kernel.example]
```

Each method passes an empty Optional through untouched. `flatMap` avoids the nested `Optional[Optional[...]]`, and `flatMap(Optional::stream)` keeps only the users that have an email.

### 7. Misusing `Optional`, and `OptionalInt`: [`Ex7OptionalPitfalls.java`](../../code/part-1-core-java/17-optional-and-null-handling/Ex7OptionalPitfalls.java)

```text
badLookup("x").isPresent() -> Cannot invoke "java.util.Optional.isPresent()" because the return value of "Ex7OptionalPitfalls.badLookup(String)" is null
orElse instead: (none)
Hello, Ada / Hello, guest
greetBad(null) -> NullPointerException
Hello, Ada / Hello, guest
max of [4, 9, 2] = OptionalInt[9], getAsInt() = 9
max of []        = OptionalInt.empty, orElse(-1) = -1
Optional<Integer> Optional[9] vs OptionalInt OptionalInt[9]
```

An `Optional` that is itself `null` brings the NPE straight back, and an `Optional` parameter still accepts `null`; overloads say the same thing more simply. `IntStream.max()` returns an `OptionalInt`, read with `getAsInt()` or `orElse`.

## Recap

- `null` comes from unset reference fields, `Map.get` with a missing key, and methods that return `null` for "not found". Using it throws a `NullPointerException`, whose helpful message names the `null` link in a chain.
- `Objects.requireNonNull(x, "message")` rejects `null` and returns `x`; `requireNonNullElse`, `Objects.equals`, `Objects.toString(x, default)`, `"literal".equals(x)` and `getOrDefault` replace `null` checks.
- Fail fast: check for `null` in constructors and record compact constructors, so bad objects are never created. Return empty collections, never `null`.
- `Optional<T>` holds one value or none. Create it with `of` (throws on `null`), `ofNullable` or `empty`; it prints as `Optional[x]` or `Optional.empty`.
- Unwrap with `orElse` (argument always evaluated), `orElseGet` (supplier runs only if empty), or `orElseThrow` (`NoSuchElementException: No value present`, or your own exception). Avoid bare `get()`.
- `map`, `filter`, `flatMap` and `or` build chains that skip everything after the first empty result; `ifPresent`/`ifPresentOrElse` act on the value; `flatMap(Optional::stream)` drops empties in a stream.
- Use `Optional` as a return type only: not for fields, parameters or collections, and never return `null` where an `Optional` is expected. `OptionalInt`, `OptionalLong` and `OptionalDouble` avoid boxing.
- Repository `findById` methods return `Optional`, as Spring Data's do (lesson 37). Libraries also use `@Nullable`-style annotations for tools to check.

---

<!-- nav -->
[← 16 — Streams](16-streams.md) · [📋 Roadmap](../ROADMAP.md) · [18 — Packages, imports & access modifiers →](18-packages-imports-and-access-modifiers.md)
<!-- /nav -->
