# 12 — Exceptions

<!-- nav -->
[← 11 — Records & enums](11-records-and-enums.md) · [📋 Roadmap](../ROADMAP.md) · [13 — Collections (`List`, `Set`, `Map`) →](13-collections.md)
<!-- /nav -->

> **Goal:** Understand what happens when an exception is thrown, read a stack trace, handle errors with `try`/`catch`/`finally` and try-with-resources, and throw and design your own exceptions, including checked vs unchecked and wrapping with a cause.

## What an exception is

Earlier lessons already ran into exceptions: `ArithmeticException` for `/ by zero`, `NumberFormatException` from `Integer.parseInt("abc")`, `ArrayIndexOutOfBoundsException`, `NullPointerException`, `ClassCastException` and `StackOverflowError`. They used `try`/`catch` just to keep a demo running. This lesson explains how that machinery actually works.

An **exception** is an object that describes a problem. When something goes wrong, code **throws** it, and normal execution stops right there. The JVM then looks for code that **catches** that kind of exception:

1. If the current method has a matching `catch` around the failing line, that `catch` block runs, and the program continues after the `try` statement.
2. If not, the method ends **immediately** (no return value, no remaining lines), and the search repeats in the method that called it.
3. If even `main` doesn't catch it, the thread ends: the JVM prints the stack trace, and a simple program like ours stops with exit status 1.

This is called **unwinding the call stack** (frames and the call stack were lesson 05). In [Exercise 1](../../code/part-1-core-java/12-exceptions/Ex1StackTrace.java), `main` calls `ageNextYear("forty")`, which calls `parseAge`, which calls `Integer.parseInt`:

```mermaid
sequenceDiagram
    participant main
    participant ageNextYear
    participant parseAge
    participant parseInt as Integer.parseInt
    main->>ageNextYear: ageNextYear(#quot;forty#quot;)
    ageNextYear->>parseAge: parseAge(#quot;forty#quot;)
    parseAge->>parseInt: parseInt(#quot;forty#quot;)
    Note over parseInt: throws NumberFormatException
    parseInt--xparseAge: exception, no catch here
    Note over parseAge: ends at once, #quot;parseAge ends#quot; never prints
    parseAge--xageNextYear: exception, no catch here
    Note over ageNextYear: ends at once
    ageNextYear--xmain: exception
    Note over main: catch (NumberFormatException e) runs
```

Neither `parseAge` nor `ageNextYear` prints its "ends" line, and neither returns a value. Execution jumps straight to the `catch` in `main`.

## Reading a stack trace

Every exception records the call stack at the moment it was created. `e.printStackTrace()` prints it (to `System.err`; Exercise 1 passes `System.out` so the lines stay in order with its other output). This is the trace from Exercise 1:

```text
java.lang.NumberFormatException: For input string: "forty"
	at java.base/java.lang.NumberFormatException.forInputString(NumberFormatException.java:67)
	at java.base/java.lang.Integer.parseInt(Integer.java:565)
	at java.base/java.lang.Integer.parseInt(Integer.java:662)
	at Ex1StackTrace.parseAge(Ex1StackTrace.java:8)
	at Ex1StackTrace.ageNextYear(Ex1StackTrace.java:15)
	at Ex1StackTrace.main(Ex1StackTrace.java:26)
```

How to read it:

| Part | Meaning |
|---|---|
| first line | the exception's class and its **message** (`e.getMessage()`) |
| first `at` line (the **top frame**) | where the exception was created |
| each following `at` line | the method that called the one above it, with file and line |
| `java.base/...` lines | code inside the JDK, here `Integer.parseInt` |

Read from the top and look for the **first line that is your code**: `parseAge` at line 8, the `Integer.parseInt(text)` call. That is usually where to start fixing. The lines below it tell you how the program got there.

An uncaught exception prints the same trace, with `Exception in thread "main"` in front of the first line (you saw this for the NPE in lesson 07). Wrapped exceptions add a `Caused by:` section, shown [below](#wrapping-keeping-the-cause).

## The exception hierarchy

All exceptions are objects of classes that extend `java.lang.Throwable` (inheritance was lesson 09). [Exercise 2](#2-checked-vs-unchecked-ex2checkeduncheckedjava) prints the real parent chains of a few of them:

```mermaid
flowchart TB
    T["Throwable"] --> ER["Error<br/>(serious JVM problems,<br/>don't catch)"]
    T --> EX["Exception"]
    ER --> SO["StackOverflowError"]
    ER --> OOM["OutOfMemoryError"]
    EX --> IOE["IOException<br/>(checked)"]
    EX --> RT["RuntimeException<br/>(unchecked)"]
    IOE --> NSF["NoSuchFileException"]
    RT --> IAE["IllegalArgumentException"]
    RT --> ISE["IllegalStateException"]
    RT --> AE["ArithmeticException"]
    RT --> NPE["NullPointerException"]
    RT --> IOOB["IndexOutOfBoundsException"]
    IAE --> NFE["NumberFormatException"]
```

- **`Error`**: the JVM itself is in trouble. Programs normally don't catch these; there is rarely anything sensible to do.
- **`Exception`**: problems a program may want to handle. Its subclass **`RuntimeException`** is for problems that usually mean a **bug** in the calling code: a bad argument, a `null`, an index out of range.

Note that `NumberFormatException` **is an** `IllegalArgumentException`. That matters for catch order, below.

### Checked vs unchecked

The compiler treats two groups differently:

| | **Unchecked** | **Checked** |
|---|---|---|
| Which classes | `RuntimeException`, `Error`, and their subclasses | every other `Throwable` subclass (e.g. `IOException`) |
| Must be caught or declared? | no | **yes**, `javac` enforces it |
| Typical meaning | a programming mistake | an outside problem a correct program must still expect (missing file, network down) |

A method that can throw a checked exception says so in its signature with **`throws`**. `Files.readString` (reads a whole file into a `String`) is declared as `public static String readString(Path path) throws IOException`. Calling it without handling that is a compile error ([Exercise 2](../../code/part-1-core-java/12-exceptions/Ex2CheckedUnchecked.java); its `import` lines at the top are explained in lesson 18):

```java
static String load(String name) {
    return Files.readString(Path.of(name));          // ❌
}
```

```text
Ex2CheckedUnchecked.java:25: error: unreported exception IOException; must be caught or declared to be thrown
        return Files.readString(Path.of(name));
                               ^
```

The message names both fixes: **catch** it with `try`/`catch`, or **declare** it with `throws IOException` and let the caller deal with it. Exercise 2 declares it on `load` and catches it in `main` (without the `throws`, javac also rejects that `catch`: `exception IOException is never thrown in body of corresponding try statement`). Run in a folder without that file, it prints `java.nio.file.NoSuchFileException: missing.txt`. `Integer.parseInt("12x")`, by contrast, compiles with no `try` at all, because `NumberFormatException` is unchecked.

---

## `try` / `catch` / `finally`

```java
try {
    // code that might throw
} catch (SomeException e) {
    // runs only if a SomeException (or a subclass) was thrown in the try block
} finally {
    // runs at the end in every case
}
```

`e` is the exception object. The useful calls are `e.getMessage()` (the message, which may be `null`), `e.toString()` (class name plus message, used when you print `e`), `e.getCause()` and `e.printStackTrace()`. A plain `try` needs at least one `catch` or a `finally` (try-with-resources, below, may have neither); otherwise javac reports `'try' without 'catch', 'finally' or resource declarations`.

### Several catch blocks, and their order

A `try` can have several `catch` blocks. They are checked **top to bottom**, and only the **first** one whose type matches runs. A type matches if the exception is that class **or a subclass** of it, just like `instanceof` in lesson 09:

```mermaid
flowchart TB
    T1["try block runs"] --> Q{"exception thrown?"}
    Q -- "no" --> F["finally block"]
    Q -- "yes" --> C1{"is it a<br/>NumberFormatException?"}
    C1 -- "yes" --> H1["first catch runs"] --> F
    C1 -- "no" --> C2{"is it an<br/>IllegalArgumentException?"}
    C2 -- "yes" --> H2["second catch runs"] --> F
    C2 -- "no" --> F2["finally block, then the<br/>exception goes on to the caller"]
    F --> N["code after the try statement"]
```

So the **more specific type must come first**. Because a `NumberFormatException` is an `IllegalArgumentException`, a `catch (NumberFormatException e)` placed after `catch (IllegalArgumentException e)` could never run, and javac refuses it ([Exercise 3](../../code/part-1-core-java/12-exceptions/Ex3CatchOrder.java)):

```text
Ex3CatchOrder.java:35: error: exception NumberFormatException has already been caught
        } catch (NumberFormatException e) {
          ^
1 error
```

Unrelated types (like `NumberFormatException` and `ArithmeticException`) can go in any order.

### Multi-catch with `|`

When several unrelated exceptions are handled the same way, one block can catch them all:

```java
} catch (NumberFormatException | ArithmeticException e) {
    return "can't split: " + e.getClass().getSimpleName();
}
```

The alternatives must not be related by inheritance: `NumberFormatException | IllegalArgumentException` is `error: Alternatives in a multi-catch statement cannot be related by subclassing`, since catching the parent alone already covers both. A multi-catch parameter is also implicitly `final`: assigning to it is `error: multi-catch parameter e may not be assigned`.

### `finally` always runs

The `finally` block runs however the `try` block ends: normally, after a `catch`, when an exception keeps going up to the caller, and even when the `try` block executes `return`. Its job is cleanup that must happen no matter what. From [Exercise 4](../../code/part-1-core-java/12-exceptions/Ex4Finally.java):

```java
static String withReturn() {
    try {
        System.out.println("  try: return \"from try\"");
        return "from try";
    } finally {
        System.out.println("  finally runs before the method really returns");
    }
}
```

Exercise 4 prints `try: return "from try"`, then the `finally` line, and only then `got: from try` in the caller. The returned value is decided when `return` runs: if `finally` then changes the variable that was returned, the caller still gets the old value (`returnValueIsFixed()` returns `1`, not `99`). Don't write `return` inside `finally` itself: it would replace the method's result and silently discard any exception in flight. (The only ways to skip a `finally` are drastic ones, like `System.exit` or the JVM crashing.)

---

## Throwing exceptions

### `throw`

`throw` takes an exception object and throws it. You have done this since lesson 08:

```java
if (qty <= 0) {
    throw new IllegalArgumentException("quantity must be positive, was " + qty);
}
```

A good message says what was wrong **and** the value that caused it. "was -2" saves a lot of guessing when it shows up in a stack trace.

### `throws`

`throws` in a method signature lists checked exceptions that the method may let out:

```java
public void take(String item, int qty) throws OutOfStockException { ... }
```

Every caller must now catch `OutOfStockException` or declare it too. You may also list unchecked exceptions in `throws`, but it changes nothing for the compiler; they are usually mentioned in documentation instead.

Don't mix them up: `throw` is a statement that throws one exception now; `throws` is part of a signature and declares what may come out.

An overriding method (lesson 09) or an interface method implementation (lesson 10) may declare **fewer or narrower** checked exceptions than the original, but not new or broader ones. `AutoCloseable.close()` is declared `throws Exception`, and the `close()` methods in this lesson drop the `throws` completely.

### Choosing a type

Before writing your own class, check whether a standard exception already fits:

| Situation | Exception |
|---|---|
| an argument has a bad value | `IllegalArgumentException` |
| the object is in the wrong state for this call (closed, not started yet) | `IllegalStateException` |
| an argument is `null` where it mustn't be | `NullPointerException` |
| an operation is not supported at all | `UnsupportedOperationException` |
| reading or writing files or the network failed | `IOException` (checked) |

Rule of thumb: a bug in the calling code gets an unchecked exception; a problem that every correct caller must still be ready for gets a checked one. Many modern libraries (Spring among them) lean towards unchecked exceptions, because checked ones must be declared on every method between the thrower and the handler. Checked exceptions are still the right choice when the caller can and should react, as with a missing file.

### Custom exceptions

A custom exception is just a class that extends `Exception` (checked) or `RuntimeException` (unchecked). Pass the message on to the parent constructor with `super(...)` (lesson 09), and add fields if the catcher needs more than text:

```java
class Ex5WrongPinException extends Exception {           // checked
    private final int triesLeft;

    Ex5WrongPinException(int triesLeft) {
        super("wrong PIN, tries left: " + triesLeft);
        this.triesLeft = triesLeft;
    }

    int getTriesLeft() { return triesLeft; }
}

class Ex5CardLockedException extends RuntimeException {  // unchecked
    Ex5CardLockedException(String message) { super(message); }
}
```

Name them after the problem, ending in `Exception`. A wrong PIN is a normal event the caller should handle (checked); [Exercise 5](../../code/part-1-core-java/12-exceptions/Ex5CustomExceptions.java) uses `getTriesLeft()` to add "(now locked)" to its output.

### Wrapping: keeping the cause

Sometimes a low-level exception should become a higher-level one that makes sense to the caller: a `NumberFormatException` while reading a setting is really a "bad configuration" problem. Wrap it, and pass the original as the **cause**:

```java
static int readLimit(String text) {
    try {
        return Integer.parseInt(text);
    } catch (NumberFormatException e) {
        throw new Ex5ConfigException("bad daily limit in config: " + text, e);
    }
}
```

`Ex5ConfigException` passes both on with `super(message, cause)`; `Exception` and `RuntimeException` both have such a constructor. The stack trace then shows both exceptions:

```text
Ex5ConfigException: bad daily limit in config: 5OO
	at Ex5CustomExceptions.readLimit(Ex5CustomExceptions.java:56)
	at Ex5CustomExceptions.main(Ex5CustomExceptions.java:77)
Caused by: java.lang.NumberFormatException: For input string: "5OO"
	at java.base/java.lang.NumberFormatException.forInputString(NumberFormatException.java:67)
	at java.base/java.lang.Integer.parseInt(Integer.java:565)
	at java.base/java.lang.Integer.parseInt(Integer.java:662)
	at Ex5CustomExceptions.readLimit(Ex5CustomExceptions.java:54)
	... 1 more
```

`Caused by:` is the original exception with its own trace. `... 1 more` means the remaining frame (`main`) is the same as in the trace above it and isn't repeated. In a long trace, the last `Caused by:` is often the real root of the problem. `e.getCause()` returns the wrapped exception in code. Wrapping without the cause (`new Ex5ConfigException("bad limit")`) would lose the original trace, and with it the most useful information.

---

## try-with-resources

Some objects hold something that must be given back when you're done: an open file, a network connection, a database connection. The classic pattern closes it in `finally`. **try-with-resources** does that automatically: resources declared in parentheses after `try` are closed when the block ends, normally or with an exception. Any class that implements the interface **`AutoCloseable`** (lesson 10) can be used this way; its single method is `void close() throws Exception`. Several resources are separated by `;`. They are closed in **reverse order** of opening, and **before** any `catch` or `finally` block of the same statement runs. [Exercise 6](../../code/part-1-core-java/12-exceptions/Ex6TryWithResources.java) uses a resource class whose constructor, `use()` and `close()` each print a line:

```java
try (Ex6Resource a = new Ex6Resource("A", false);
     Ex6Resource b = new Ex6Resource("B", false)) {
    a.use();
    b.use();
}   // prints: open A, open B, use A, use B, close B, close A
```

```mermaid
sequenceDiagram
    participant code as try statement
    participant A as resource A
    participant B as resource B
    code->>A: open A
    code->>B: open B
    Note over code: body runs (it may throw)
    code->>B: close()
    code->>A: close()
    Note over code: then catch (if it matches) and finally
```

B may depend on A (a reader built on top of a file), so B is closed first.

### Suppressed exceptions

What if the body throws, and then `close()` throws too? The body's exception is the important one, so it is the one that propagates. The `close()` exception is attached to it as a **suppressed** exception instead of replacing it, and `e.getSuppressed()` returns it (case 3 in Exercise 6). A hand-written `finally` doesn't do this: an exception thrown in `finally` simply replaces the original one. That is one more reason to prefer try-with-resources.

---

## Good practices

**Don't swallow exceptions.** An empty `catch`, or one that returns a made-up value, hides the problem. In [Exercise 7](../../code/part-1-core-java/12-exceptions/Ex7GoodPractices.java), a parser that returns `0` on any error turns the price `"1O"` (letter O) into `0`, and the total comes out wrong with no message at all:

```java
} catch (Exception e) {
    return 0;          // ❌ the caller never learns that "1O" was bad
}
```

If you catch something, handle it properly: report it, retry, use a real default, or wrap and rethrow it. And **catch specific types**, as close to the problem as you can actually do something useful about it, and nowhere earlier. If a method can't fix a problem, it's fine to let the exception pass through.

**Fail fast.** Check arguments where they come in, in the constructor or at the top of the method. Exercise 7's `Ex7LazyRecipe` accepts `servings = 0` and fails much later with `ArithmeticException: / by zero` inside `scaled`, far from the real mistake. `Ex7Recipe` refuses it at once with `servings must be at least 1, was 0`. This is the same idea as lesson 08's validating constructors.

**Exceptions vs return values.** An exception is for something that **shouldn't** happen in normal use. An outcome that is perfectly normal, such as "this name isn't in the list", can be a return value: `String.indexOf` returns `-1` for "not found". The catch is that a caller who forgets to check gets a confusing failure later: Exercise 7 uses an unchecked `-1` as an array index and gets `Index -1 out of bounds for length 3`. Lesson 17 shows `Optional`, a safer way to say "maybe no result".

**Don't use exceptions for normal control flow.** Check `if (i < arr.length)` instead of catching `ArrayIndexOutOfBoundsException`: it is clearer and much cheaper.

In a Spring Boot web application, exceptions that escape your code are turned into HTTP error responses (500 Internal Server Error by default; specific ones can map to 400 or 404, see lesson 38).

---

## Full example

### [`Warehouse.java`](../../code/part-1-core-java/12-exceptions/Warehouse.java), [`OutOfStockException.java`](../../code/part-1-core-java/12-exceptions/OutOfStockException.java) and [`OrderDemo.java`](../../code/part-1-core-java/12-exceptions/OrderDemo.java)

`Warehouse` keeps a fixed stock of apples, pears and lemons. It throws `IllegalArgumentException` for a bad quantity or an unknown item (the caller's mistake), and a custom **checked** `OutOfStockException` (a plain `extends Exception` with a message) when there simply isn't enough, a normal situation every caller must handle. Its `take` method is the `throw`/`throws` example from above: it checks the quantity, looks up the item, and only then changes the stock.

`OrderDemo` processes order lines like `"apple 3"`. `process` splits the line and calls `Integer.parseInt` and `take`, and declares `throws OutOfStockException`. The loop in `main` sits inside a try-with-resources that opens a `ShiftLog` resource:

```java
try (ShiftLog log = new ShiftLog()) {
    for (String line : orders) {
        try {
            process(w, line);
            log.write("OK       " + line);
            done++;
        } catch (OutOfStockException e) {
            log.write("NO STOCK " + line + " -> " + e.getMessage());
            failed++;
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            log.write("BAD LINE " + line + " -> " + e.getClass().getSimpleName());
            failed++;
        } catch (IllegalArgumentException e) {       // must come after NumberFormatException
            log.write("REFUSED  " + line + " -> " + e.getMessage());
            failed++;
        }
    }
}
```

Finally, `processStrict` wraps an `OutOfStockException` into an unchecked `OrderRejectedException` with the original as its cause:

```text
[log opened]
  OK       apple 3
  BAD LINE pear two -> NumberFormatException
  REFUSED  plum 1 -> unknown item: plum
  NO STOCK lemon 1 -> only 0 lemon left, asked 1
  REFUSED  apple -2 -> quantity must be positive, was -2
  BAD LINE pear -> ArrayIndexOutOfBoundsException
  OK       apple 5
[log closed]
done 2, failed 5, apples left 2
order 'apple 50' rejected
  cause: OutOfStockException: only 2 apple left, asked 50
```

Every bad line is reported and the loop carries on. `"pear"` has no quantity, so `parts[1]` throws `ArrayIndexOutOfBoundsException`. The log is closed exactly once, after the loop. The failed orders didn't change the stock: only the two OK orders took apples (10 − 3 − 5 = 2).

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/12-exceptions/`](../../code/part-1-core-java/12-exceptions/). Compile and run it from there:

```bash
cd code/part-1-core-java/12-exceptions
javac -d out *.java
java -cp out OrderDemo
java -cp out Ex1StackTrace      # ...and so on for each class
```

### 1. Unwinding and the stack trace: [`Ex1StackTrace.java`](../../code/part-1-core-java/12-exceptions/Ex1StackTrace.java)

```text
main: "41"
  ageNextYear starts
    parseAge starts
    parseAge ends
  ageNextYear ends
main got 42
main: "forty"
  ageNextYear starts
    parseAge starts
main caught: For input string: "forty"
java.lang.NumberFormatException: For input string: "forty"
	at java.base/java.lang.NumberFormatException.forInputString(NumberFormatException.java:67)
	at java.base/java.lang.Integer.parseInt(Integer.java:565)
	at java.base/java.lang.Integer.parseInt(Integer.java:662)
	at Ex1StackTrace.parseAge(Ex1StackTrace.java:8)
	at Ex1StackTrace.ageNextYear(Ex1StackTrace.java:15)
	at Ex1StackTrace.main(Ex1StackTrace.java:26)
main continues
```

With `"forty"`, both "ends" lines are skipped: the exception leaves `parseAge` and `ageNextYear` at once. The trace lists the frames from where the exception was created down to `main`.

### 2. Checked vs unchecked: [`Ex2CheckedUnchecked.java`](../../code/part-1-core-java/12-exceptions/Ex2CheckedUnchecked.java)

```text
checked:   java.nio.file.NoSuchFileException: missing.txt
  NoSuchFileException -> FileSystemException -> IOException -> Exception -> Throwable -> Object
unchecked: java.lang.NumberFormatException: For input string: "12x"
  NumberFormatException -> IllegalArgumentException -> RuntimeException -> Exception -> Throwable -> Object
  StackOverflowError -> VirtualMachineError -> Error -> Throwable -> Object
```

`load` must declare `throws IOException`, or javac reports "unreported exception". The parent chains show why: `NoSuchFileException` is under `IOException` (checked), while `NumberFormatException` is under `RuntimeException` and `StackOverflowError` under `Error` (both unchecked).

### 3. Catch order and multi-catch: [`Ex3CatchOrder.java`](../../code/part-1-core-java/12-exceptions/Ex3CatchOrder.java)

```text
each pays 30
not a number: For input string: "x"
bad argument: total must not be negative
math problem: / by zero
can't split: NumberFormatException
can't split: ArithmeticException
```

`NumberFormatException` is caught before its parent `IllegalArgumentException`; the reverse order is the "has already been caught" error. `splitShort` handles two unrelated exceptions in one multi-catch block.

### 4. `finally` always runs: [`Ex4Finally.java`](../../code/part-1-core-java/12-exceptions/Ex4Finally.java)

```text
normal:
  try: 10 / 2 = 5
  finally
caught:
  catch: / by zero
  finally
not caught in the method:
  try: about to fail
  finally (the exception keeps going up)
  main caught: For input string: "oops"
with return:
  try: return "from try"
  finally runs before the method really returns
  got: from try
returnValueIsFixed() = 1
```

`finally` runs in all four cases, including when the exception leaves the method and when `try` returns. Changing `x` in `finally` doesn't change the value that `return x` already chose.

### 5. Custom exceptions and wrapping: [`Ex5CustomExceptions.java`](../../code/part-1-core-java/12-exceptions/Ex5CustomExceptions.java)

```text
4321: unlocked
0000: wrong PIN, tries left: 2
1234: wrong PIN, tries left: 1
9999: wrong PIN, tries left: 0 (now locked)
4321: card is locked
limit = 500
message: bad daily limit in config: 5OO
cause:   java.lang.NumberFormatException: For input string: "5OO"
Ex5ConfigException: bad daily limit in config: 5OO
	at Ex5CustomExceptions.readLimit(Ex5CustomExceptions.java:56)
	at Ex5CustomExceptions.main(Ex5CustomExceptions.java:77)
Caused by: java.lang.NumberFormatException: For input string: "5OO"
	at java.base/java.lang.NumberFormatException.forInputString(NumberFormatException.java:67)
	at java.base/java.lang.Integer.parseInt(Integer.java:565)
	at java.base/java.lang.Integer.parseInt(Integer.java:662)
	at Ex5CustomExceptions.readLimit(Ex5CustomExceptions.java:54)
	... 1 more
```

The checked `Ex5WrongPinException` carries `triesLeft` as a field; once the card is locked, even the right PIN gets the unchecked `Ex5CardLockedException`. `readLimit` wraps the `NumberFormatException`, so the trace shows both, joined by `Caused by:`.

### 6. try-with-resources: [`Ex6TryWithResources.java`](../../code/part-1-core-java/12-exceptions/Ex6TryWithResources.java)

```text
1) two resources, no error:
  open A
  open B
  use A
  use B
  close B
  close A
2) the body throws:
  open A
  use A
  close A
  catch: body failed (A is already closed)
  finally
3) the body throws and close() throws too:
  open C
  use C
  close C
  catch: body failed
  suppressed: close of C failed
```

Resources close in reverse order, and before `catch` and `finally` run. When `close()` also fails, the body's exception still wins and the other one is kept as suppressed.

### 7. Good practices: [`Ex7GoodPractices.java`](../../code/part-1-core-java/12-exceptions/Ex7GoodPractices.java)

```text
(a) swallowed:
  total = 65   (should be 75, no error shown)
(b) fail fast:
  lazy, later: ArithmeticException: / by zero
  validated, at once: servings must be at least 1, was 0
  soup: 600 g for 4
(c) return value vs exception:
  Linus at 1, Bob at -1
  -1 used without a check: Index -1 out of bounds for length 3
```

The swallowing parser quietly produces a wrong total. The validating constructor reports the real mistake immediately, while the lazy class fails later in an unrelated-looking place. `-1` is a fine answer for "not found", but only if the caller checks it.

## Recap

- An **exception** is an object describing a problem. Throwing it stops normal execution; the JVM **unwinds** the call stack until a matching `catch` is found, or the thread ends with a stack trace.
- In a **stack trace**, the first line is the type and message, the top `at` line is where it was created, and the first line of your own code is usually the place to look. `Caused by:` shows a wrapped original.
- Hierarchy: `Throwable` → `Error` (don't catch) and `Exception` → `RuntimeException`. `RuntimeException` and `Error` are **unchecked**; all other exceptions are **checked** and must be caught or declared (`unreported exception ... must be caught or declared to be thrown`).
- `catch` blocks are tried top to bottom, so put subclasses first (`NumberFormatException` before `IllegalArgumentException`). Multi-catch `A | B` handles unrelated types in one block.
- `finally` runs whether the `try` ends normally, with an exception, or with `return`. Never `return` from `finally`.
- `throw` throws an exception now; `throws` declares checked exceptions in a signature. Prefer standard types like `IllegalArgumentException` and `IllegalStateException`, with a message that includes the bad value.
- Custom exceptions extend `Exception` (checked) or `RuntimeException` (unchecked). When wrapping, pass the original as the cause: `new X("msg", e)`.
- try-with-resources closes `AutoCloseable` resources automatically, in reverse order, before `catch`/`finally`; a failing `close()` becomes a suppressed exception.
- Don't swallow exceptions, catch specific types, validate input early, and use return values only for outcomes that are normal.

---

<!-- nav -->
[← 11 — Records & enums](11-records-and-enums.md) · [📋 Roadmap](../ROADMAP.md) · [13 — Collections (`List`, `Set`, `Map`) →](13-collections.md)
<!-- /nav -->
