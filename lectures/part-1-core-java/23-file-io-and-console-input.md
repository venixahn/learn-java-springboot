# 23 — File I/O & console input

<!-- nav -->
[← 22 — Dates & times (`java.time`)](22-dates-and-times.md) · [📋 Roadmap](../ROADMAP.md) · [24 — Concurrency basics (threads, executors, virtual threads) →](24-concurrency-basics.md)
<!-- /nav -->

> **Goal:** Name files with `Path`, read and write them with the `Files` class (small files in one call, big files line by line), handle the `IOException`s that come back, and read what a user types on `System.in` with `Scanner` or `BufferedReader`.

## Two APIs, one recommendation

Java has two generations of file APIs: the original `java.io.File` (Java 1.0) and "NIO.2" in `java.nio.file` (Java 7), where a `Path` names a file and static methods on `Files` do the work. This lesson uses `Path` and `Files`; `java.io.File` gets a short section near the end. Reading from the keyboard still goes through `java.io` classes (`InputStream`, `BufferedReader`), which is fine: those were never replaced.

---

## `Path`: a name, not a file

A `Path` is a sequence of names like `data/2026/report.txt`. Creating one doesn't touch the disk, so the file doesn't need to exist ([Exercise 1](../../code/part-1-core-java/23-file-io-and-console-input/Ex1Paths.java)):

```java
Path rel = Path.of("orders.csv");                 // relative, isAbsolute() false
Path abs = Path.of("/home/ada/notes/todo.txt");   // absolute, isAbsolute() true
Path dir = Path.of("data", "2026", "reports");    // data/2026/reports
```

An **absolute** path starts at the root of the file system (`/` on Linux and macOS, a drive like `C:\` on Windows). A **relative** path doesn't. `Path.of` with several parts joins them with the system's separator, which is `/` here and `\` on Windows, so code that never writes separators by hand works on both.

The parts of `abs`:

| Method | Result | Note |
|---|---|---|
| `getFileName()` | `todo.txt` | the last name, as a `Path` |
| `getParent()` | `/home/ada/notes` | everything but the last name |
| `getRoot()` | `/` | `null` for a relative path |
| `getNameCount()`, `getName(0)` | `4`, `home` | the root doesn't count as a name |
| `rel.getParent()` | `null` | `orders.csv` alone has no parent part |

### Building and cleaning paths

```java
dir.resolve("may.txt")            // data/2026/reports/may.txt
dir.resolve("/etc/hosts")         // /etc/hosts  (an absolute argument wins)
abs.resolveSibling("done.txt")    // /home/ada/notes/done.txt
Path.of("data/./2026/../2025/report.txt").normalize()   // data/2025/report.txt
Path.of("/home/ada").relativize(abs)                    // notes/todo.txt
```

`resolve` is "go into this folder, then follow this path". `normalize` removes `.` (this folder) and `name/..` (into a folder and back out) by looking at the text only; it doesn't check the disk. `relativize` is the opposite of `resolve`: the path that leads from one to the other. Several exercises use it to print a file's path relative to a temporary folder.

### Relative to *what*? The working directory

A relative path is resolved against the **working directory**: the folder the `java` command was started *from*. It is not where the `.java` or `.class` file lives. Exercise 1 ends by printing the last part of the working directory and whether `orders.csv` exists. Run from the lesson folder it prints `23-file-io-and-console-input` and `true`. The same class started from the repo root (the repo's folder, `learn-java-springboot` here; `java -cp code/part-1-core-java/23-file-io-and-console-input/out Ex1Paths`) prints:

```text
working dir ends in: learn-java-springboot
orders.csv exists here? false
```

```mermaid
flowchart TB
    C["Path.of(#quot;orders.csv#quot;)"] --> Q{"where was java started?"}
    Q -- "in code/part-1-core-java/23-file-io-and-console-input" --> A["code/part-1-core-java/23-file-io-and-console-input/orders.csv<br/>exists"]
    Q -- "in the repo root" --> B["learn-java-springboot/orders.csv<br/>no such file"]
```

This is the usual reason a beginner's program "can't find a file that is right there". IDEs often set the working directory to the project root, not to the source folder. `Path.of("").toAbsolutePath()` (or `System.getProperty("user.dir")`) shows where relative paths currently point. Files packaged *inside* a jar (lesson 26) are not on the file system at all and are read differently.

---

## Small files: one call each

For files that comfortably fit in memory (configuration, a few thousand lines), `Files` reads or writes the whole thing in one call ([Exercise 2](../../code/part-1-core-java/23-file-io-and-console-input/Ex2SmallFiles.java)):

| Method | Does |
|---|---|
| `Files.writeString(path, text)` | write a `String`; creates the file, or **overwrites** it |
| `Files.readString(path)` | the whole file as one `String` |
| `Files.write(path, lines)` | write each element of a `List<String>` followed by a line separator |
| `Files.readAllLines(path)` | a `List<String>`, one element per line, line endings removed |
| `Files.readAllBytes(path)`, `Files.write(path, bytes)` | the same for raw `byte[]` |

All of them throw `IOException`, which is checked (lesson 12), so the method must catch it or declare `throws IOException`. Exercise 2 works in a fresh temporary folder from `Files.createTempDirectory("ex2-")` and deletes it at the end.

### Open options

An optional last argument of type `StandardOpenOption` changes what a write does:

| Option(s) | If the file is missing | If it exists |
|---|---|---|
| *(none)* = `CREATE, TRUNCATE_EXISTING, WRITE` | create it | empty it, then write |
| `APPEND` | throws `NoSuchFileException` | add to the end |
| `CREATE, APPEND` | create it | add to the end (a log file) |
| `CREATE_NEW` | create it | throws `FileAlreadyExistsException` |
| `WRITE, TRUNCATE_EXISTING` | throws `NoSuchFileException` | empty it, then write |

`Files.writeString(log, event + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND)` in a loop builds up a log file.

The default is the dangerous one: `writeString` on an existing file replaces it with no warning. `CREATE_NEW` is the safe choice when overwriting would be a mistake.

---

## Charsets: characters vs bytes

A file holds **bytes**. A `String` holds **characters**. A **charset** (character encoding) is the rule that turns one into the other ([Exercise 3](../../code/part-1-core-java/23-file-io-and-console-input/Ex3Charsets.java)). `"A中".getBytes(StandardCharsets.UTF_8)` is `[65, -28, -72, -83]`: in UTF-8, `A` is one byte and `中` is three. (Java's `byte` is signed, lesson 02, so bytes above 127 print as negative numbers: `-28` is `0xE4`.) In UTF-16BE both are two bytes, `[0, 65, 78, 45]`. ISO-8859-1 has no `中` at all, so `getBytes` gives `[65, 63]`: a `?` (63) replaces the lost character.

```mermaid
flowchart LR
    S["String #quot;A中#quot;<br/>2 chars"] -- "encode with UTF-8<br/>(writeString)" --> B["4 bytes on disk<br/>41 E4 B8 AD"]
    B -- "decode with UTF-8<br/>(readString)" --> S2["#quot;A中#quot; again"]
    B -- "decode with ISO-8859-1" --> M["4 wrong chars<br/>U+0041 U+00E4 U+00B8 U+00AD"]
    B -- "decode with US-ASCII" --> X["MalformedInputException"]
```

Reading with the wrong charset either produces garbage ("mojibake") or fails: Exercise 3 writes `A中` to a file, and `Files.readString(file, StandardCharsets.US_ASCII)` throws `java.nio.charset.MalformedInputException: Input length = 1`.

Which charset gets used:

- **The `Files` methods** (`readString`, `writeString`, `readAllLines`, `write`, `lines`, `newBufferedReader`, `newBufferedWriter`) use **UTF-8** unless you pass a charset, for example `Files.readString(path, StandardCharsets.ISO_8859_1)`. That has been true since they were added; it doesn't depend on the machine.
- **The legacy `FileReader` and `FileWriter`** use the **platform default charset**, `Charset.defaultCharset()`. Before JDK 18 that depended on the operating system and its settings (Windows often used a legacy code page). Since JDK 18 ([JEP 400](https://openjdk.org/jeps/400)) the default is UTF-8 on every platform, unless the JVM is started with `-Dfile.encoding=COMPAT` or another value. Since Java 11 both classes also have constructors that take a `Charset`.

So on JDK 25, UTF-8 is what you get almost everywhere for files. Console output is separate: it follows `stdout.encoding`, so `中` can still print wrongly in some Windows consoles. Passing `StandardCharsets.UTF_8` explicitly still documents the intent and protects code that might run on an old JDK.

---

## Big files: a line at a time

`readAllLines` and `readString` load the whole file into memory. For a log of several gigabytes that fails with `OutOfMemoryError`. Two tools read a line at a time instead ([Exercise 4](../../code/part-1-core-java/23-file-io-and-console-input/Ex4BigFiles.java)). The examples read the lesson's sample file [`orders.csv`](../../code/part-1-core-java/23-file-io-and-console-input/orders.csv): a header row, eight orders (one of them malformed), a blank line and a Chinese city name.

### `Files.lines`: a lazy stream

`Files.lines(path)` returns a `Stream<String>` (lesson 16) that reads lines only as the pipeline asks for them. The stream keeps the file **open** until it is closed, so it always goes in try-with-resources (lesson 12):

```java
try (Stream<String> lines = Files.lines(csv)) {
    long londonOrders = lines.filter(line -> line.contains(",London,")).count();   // 2
}
```

The laziness is visible with `peek` in Exercise 4: `filter(line -> line.contains("Tea")).findFirst()` prints only four `read:` lines, the header and three orders, and stops; the remaining lines are never processed.

```mermaid
flowchart LR
    Q{"Does the whole file<br/>fit easily in memory?"} -- "yes" --> S["readString / readAllLines<br/>one call, no closing needed"]
    Q -- "no, or unknown" --> L{"stream operations<br/>or a plain loop?"}
    L -- "stream" --> FL["Files.lines in<br/>try-with-resources"]
    L -- "loop" --> BR["Files.newBufferedReader<br/>and readLine until null"]
```

### `BufferedReader` and `BufferedWriter`

`Files.newBufferedReader(path)` returns a `BufferedReader`. It reads a large block from the disk at a time and hands it out line by line. `readLine()` returns the next line without its line ending, and `null` at the end of the file:

```java
try (BufferedReader in = Files.newBufferedReader(csv)) {
    String line;
    while ((line = in.readLine()) != null) {     // assign, then test
        lineNo++;
        ...
    }
}
// BufferedReader: 10 lines, 1 blank
```

`Files.newBufferedWriter(path)` is the writing side. `write(String)` adds text, and `newLine()` adds the platform's line separator (`\n` on Linux, `\r\n` on Windows). Output is collected in memory and written to the disk in blocks. Closing the writer **flushes** the last block, so a writer that is never closed can lose the end of the file. Try-with-resources handles that. Exercise 4 opens both files in one `try (Stream<String> lines = Files.lines(csv); BufferedWriter writer = Files.newBufferedWriter(out))` and writes each distinct customer with `write(name)` plus `newLine()`. The resources are closed in reverse order: the writer first, then the stream.

---

## Files and folders

`Files` also manages the file system itself ([Exercise 5](../../code/part-1-core-java/23-file-io-and-console-input/Ex5FilesAndDirs.java)). Exercise 5 works in a fixed folder `ex5-sandbox` under the working directory, so its messages show short paths, and deletes it in a `finally` block.

| Method | Does | Fails with |
|---|---|---|
| `exists(p)`, `isDirectory(p)`, `isRegularFile(p)`, `size(p)` | ask about a path | `size`: `NoSuchFileException` |
| `createDirectory(p)` | make one folder | `FileAlreadyExistsException`; `NoSuchFileException` if the parent is missing |
| `createDirectories(p)` | make the folder and any missing parents | nothing if the folder already exists; `FileAlreadyExistsException` if a file is in the way |
| `copy(from, to)` | copy a file | `FileAlreadyExistsException` unless `StandardCopyOption.REPLACE_EXISTING` |
| `move(from, to)` | move or rename | the same |
| `delete(p)` | delete a file or an **empty** folder | `NoSuchFileException`, `DirectoryNotEmptyException` |
| `deleteIfExists(p)` | delete if there | returns `false` if not there |
| `createTempDirectory(prefix)`, `createTempFile(prefix, suffix)` | a new, uniquely named folder or file in the system's temp folder | |

### Listing a folder

`Files.list(dir)` gives the entries of one folder; `Files.walk(dir)` gives the folder itself and everything below it, at any depth. Both return a `Stream<Path>` that holds the folder open, so they too go in try-with-resources. Their order depends on the file system and is not guaranteed, so sort when the order matters:

```java
try (Stream<Path> all = Files.walk(box)) {
    all.sorted().forEach(p -> System.out.println("  " + p + (Files.isDirectory(p) ? "/" : "")));
}
// ex5-sandbox/, ex5-sandbox/a.txt, ex5-sandbox/docs/, ex5-sandbox/docs/2026/, ...
```

`delete` refuses a non-empty folder, so deleting a whole tree means deleting the deepest paths first. Sorting the `walk` output in **reverse** order does that, because every child path sorts after its parent:

```java
try (Stream<Path> paths = Files.walk(root)) {
    for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(p);
    }
}
```

---

## When things go wrong: `IOException`

Almost every `Files` method that touches the disk declares `throws IOException` (`exists` and the other `is...` checks just return `false` instead). It is a **checked** exception, so ignoring it is a compile error (the broken line is kept as a comment in Exercise 5):

```text
error: unreported exception IOException; must be caught or declared to be thrown
```

The exceptions you will see most often are subclasses that name the problem. Their message is just the path involved:

```text
readString(missing.txt) -> java.nio.file.NoSuchFileException: ex5-sandbox/missing.txt
delete(missing.txt) -> java.nio.file.NoSuchFileException: ex5-sandbox/missing.txt
deleteIfExists(missing.txt) = false
delete(docs/2026) -> java.nio.file.DirectoryNotEmptyException: ex5-sandbox/docs/2026
createDirectory(docs/2026) -> java.nio.file.FileAlreadyExistsException: ex5-sandbox/docs/2026
```

An uncaught one ends the program as usual: `Files.readString(Path.of("ex5-sandbox/missing.txt"))` throws `java.nio.file.NoSuchFileException: ex5-sandbox/missing.txt`. The message gives the path exactly as the program wrote it, relative or absolute, which helps with the working-directory problem above.

```mermaid
flowchart TB
    E["Exception"] --> IOE["IOException<br/>checked"]
    IOE --> FS["FileSystemException<br/>getFile() returns the path"]
    FS --> NSF["NoSuchFileException"]
    FS --> FAE["FileAlreadyExistsException"]
    FS --> DNE["DirectoryNotEmptyException"]
    FS --> AD["AccessDeniedException"]
    IOE --> CCE["CharacterCodingException"]
    CCE --> MIE["MalformedInputException"]
```

Catch the specific subclass when you can do something about that case (as `SalesReport` below does for a missing input file), and let the rest propagate as `IOException`. In a lambda inside `Files.lines(...)` a checked exception can't be thrown (lesson 15); if decoding fails while the stream reads, `Files.lines` throws an `UncheckedIOException` that wraps it.

---

## The legacy `java.io.File`

`java.io.File` is the Java 1.0 version of `Path`: a file name with methods attached. You will recognise it by calls like `new File("data.txt")`, `file.exists()`, `file.delete()`, `file.listFiles()`. Its main weakness is error reporting: many methods return `false` instead of throwing, so you can't tell *why* something failed. Exercise 5:

```text
File.exists() = false, File.delete() = false
toPath() = ex5-sandbox/missing.txt, toFile() = ex5-sandbox/missing.txt
```

`Files.delete` on the same path threw `NoSuchFileException`. Use `Path` in new code. When an older API hands you a `File`, convert it with `file.toPath()`; when one wants a `File`, pass `path.toFile()`.

---

## Console input

### `System.in` is bytes

`System.out` (lesson 01) is the program's standard output. `System.in` is its **standard input**: an `InputStream`, which delivers raw bytes, one `int` from 0 to 255 per `read()`, and `-1` at the end of the input. In a terminal the input is what the user types, sent a line at a time when Enter is pressed. With a pipe (`printf '...' | java ...`) or a redirect (`java ... < input.txt`) it is that text instead, which is how every console run in this lesson was captured.

Since `System.in` deals in bytes, something has to decode them into characters. Exercise 7 first reads the line `A中` byte by byte, then switches to a reader:

```text
first line as bytes: 65 228 184 173
```

The same four UTF-8 bytes as on disk earlier (`read()` returns them as 0 to 255, not signed). The two usual decoders are `Scanner` and `BufferedReader`:

```mermaid
flowchart LR
    T["keyboard, pipe<br/>or redirected file"] --> IN["System.in<br/>InputStream of bytes"]
    IN --> SC["Scanner<br/>nextLine, nextInt, hasNextInt"]
    IN --> ISR["InputStreamReader<br/>bytes to chars"]
    ISR --> BR["BufferedReader<br/>readLine, null at the end"]
```

Use one of them per program: both read ahead into their own buffer, so mixing two readers on `System.in` can lose input.

### `Scanner`

`java.util.Scanner` splits the input into **tokens** (separated by whitespace) and **lines** ([Exercise 6](../../code/part-1-core-java/23-file-io-and-console-input/Ex6ScannerInput.java)):

| Method | Reads | Leaves behind |
|---|---|---|
| `nextLine()` | the rest of the current line | nothing; it consumes the line ending |
| `next()` | one token, such as `seven` | the whitespace after it |
| `nextInt()`, `nextDouble()`, ... | one token, converted | the whitespace after it, **including the newline** |
| `hasNextInt()`, `hasNextLine()`, ... | nothing; only checks what comes next | everything |

That third row is the classic pitfall. Exercise 6 asks for a name, an age and a city:

```java
String name = in.nextLine();     // "Ada Lovelace"
int age = in.nextInt();          // 36, but the \n after it is still waiting
String wrong = in.nextLine();    // "": the rest of the "36" line
String city = in.nextLine();     // "London"
```

```mermaid
sequenceDiagram
    participant P as program
    participant S as Scanner
    Note over S: input: 36 newline London newline
    P->>S: nextInt()
    S-->>P: 36 (newline still unread)
    P->>S: nextLine()
    S-->>P: empty string, up to that newline
    P->>S: nextLine()
    S-->>P: London
```

The fix is an extra `in.nextLine()` after `nextInt()` to finish the line, or reading every line with `nextLine()` and converting with `Integer.parseInt`. If the token isn't a number, `nextInt()` throws `java.util.InputMismatchException` and the bad token stays unread. `hasNextInt()` checks first, so bad input can be skipped with `next()`:

```java
while (!in.hasNextInt()) {
    String bad = in.next();      // throw away one token
    System.out.print("'" + bad + "' is not a number, again? ");
}
int lucky = in.nextInt();
```

`hasNextLine()` is `false` once the input has ended, so `while (in.hasNextLine())` reads to the end. `nextInt` and `nextDouble` are locale-sensitive: they accept the default locale's digit grouping and decimal separator, so `nextDouble` expects `3,5` rather than `3.5` in a German locale.

### `BufferedReader` and `readLine`

For line-based input, the same `BufferedReader` as for files works on `System.in`, wrapped in an `InputStreamReader` that does the decoding (with the default charset, UTF-8 here):

```java
BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
String line;
while ((line = in.readLine()) != null) {
    ...                          // Integer.parseInt(line.strip()), skip bad lines
}
```

`readLine()` returns `null` when the input ends: at the end of piped or redirected text, or when the user presses Ctrl+D in a Linux or macOS terminal (Ctrl+Z then Enter on Windows). It throws `IOException`, so `main` declares it. It is usually faster than `Scanner` for large inputs, because it doesn't try to match tokens.

### `System.console()` and `IO.readln`

`System.console()` returns a `java.io.Console`, which can read a password without echoing it (`readPassword`). It returns `null` when the program isn't attached to an interactive terminal, which in JDK 25 is the case with piped input; Exercise 7 prints `console: null`. Code that uses it must check for `null`. Java 25 also has `IO.readln("prompt")` (alongside `IO.println`) for short programs; it prints the prompt, reads one line and returns `null` at the end of input.

---

## Full example

### [`SalesReport.java`](../../code/part-1-core-java/23-file-io-and-console-input/SalesReport.java)

It reads [`orders.csv`](../../code/part-1-core-java/23-file-io-and-console-input/orders.csv) (rows like `1003,Wei,上海,Tea 茶,2,899`), totals the sales per city and the units per item, writes a report file and reads it back:

- An `Order` record (lesson 11) with a `static Order parse(String line)` that splits on commas and throws `IllegalArgumentException` (or its subclass `NumberFormatException`) for a bad row.
- `load` reads with `Files.newBufferedReader` in try-with-resources: it skips the header and blank lines, and reports bad rows instead of stopping.
- Prices are whole **cents** in `int`s, formatted with `%5d.%02d`. This avoids `double` rounding and the locale-dependent `%f` (lesson 03).
- The report is written with `Files.write(path, lines)` into a `createTempDirectory` folder, which is deleted in `finally`. Only the name relative to that folder is printed, so every run prints the same thing.
- A missing input file is caught as `NoSuchFileException` and explained.

Run from its folder:

```text
skipping line 10 (For input string: "two"): 1008,Grace,New York,Pen,two,120
loaded 7 orders from orders.csv
wrote report.txt: 11 lines, 212 bytes
---
Sales by city
     35.98  上海
     20.99  Helsinki
     19.50  London
      4.50  New York
Units by item
    8  Notebook
   15  Pen
    3  Tea 茶
Biggest order: #1006 by Wei, 18.00
Total: 80.97 from 7 orders
---
```

The Chinese text survives the whole round trip (CSV to `String` to report file and back) because every step uses UTF-8. (`上海` counts as 2 characters for `%`-padding but takes up 4 columns in most terminals, which is why padding is kept to the left of the names.) `TreeMap` plus an explicit sort by value keeps the order fixed. Started from the repo root instead, the relative path points somewhere else:

```text
cannot find orders.csv in the working directory; run from code/part-1-core-java/23-file-io-and-console-input
```

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/23-file-io-and-console-input/`](../../code/part-1-core-java/23-file-io-and-console-input/), along with the sample file `orders.csv`. Several programs open `orders.csv` by a relative path, so run them from that folder. The console exercises get their input from `printf` through a pipe:

```bash
cd code/part-1-core-java/23-file-io-and-console-input
javac -d out *.java
java -cp out SalesReport
java -cp out Ex1Paths      # ...and so on for Ex2 to Ex5
printf 'Ada Lovelace\n36\nLondon\nseven 7x\n42\nthat is all\n上海\n' | java -cp out Ex6ScannerInput
printf 'A中\n10\n 20\n\nabc\n12\n' | java -cp out Ex7LineInput
```

No program leaves files behind: Exercises 2–4 and `SalesReport` use temporary folders, and Exercise 5 deletes its `ex5-sandbox` folder.

### 1. Paths and the working directory: [`Ex1Paths.java`](../../code/part-1-core-java/23-file-io-and-console-input/Ex1Paths.java)

```text
rel = orders.csv, isAbsolute false
abs = /home/ada/notes/todo.txt, isAbsolute true
getFileName  = todo.txt
getParent    = /home/ada/notes
getRoot      = /
getNameCount = 4, getName(0) = home
rel.getParent = null
Path.of("data", "2026", "reports") = data/2026/reports
dir.resolve("may.txt")        = data/2026/reports/may.txt
dir.resolve("/etc/hosts")     = /etc/hosts
abs.resolveSibling("done.txt") = /home/ada/notes/done.txt
messy           = data/./2026/../2025/report.txt
messy.normalize = data/2025/report.txt
relativize      = notes/todo.txt
working dir ends in: 23-file-io-and-console-input
orders.csv exists here? true
```

All the `Path` methods work on names only; just the last line touches the disk. Run from the repo root, the last two lines become `learn-java-springboot` and `false`.

### 2. Small files and open options: [`Ex2SmallFiles.java`](../../code/part-1-core-java/23-file-io-and-console-input/Ex2SmallFiles.java)

```text
after writeString: "first line\n"
written again:     "replaced\n"
after APPEND:      "replaced\nappended\n"
readAllLines:      [replaced, appended] (size 2)
shopping.txt:      [milk, eggs, tea 茶]
size in bytes:     18
log.txt:           [start, work, stop]
after TRUNCATE:    [reset]
CREATE_NEW on note.txt -> FileAlreadyExistsException: note.txt
APPEND to missing.txt -> NoSuchFileException
temp dir deleted: true
```

A plain write overwrites, `APPEND` adds, `CREATE_NEW` refuses an existing file. The three short lines take 18 bytes because `茶` is 3 bytes in UTF-8 and each line ends with a 1-byte (on Linux) `\n`.

### 3. Charsets: [`Ex3Charsets.java`](../../code/part-1-core-java/23-file-io-and-console-input/Ex3Charsets.java)

```text
"A中" length() = 2
UTF-8 bytes:      [65, -28, -72, -83]
UTF-16BE bytes:   [0, 65, 78, 45]
ISO-8859-1 bytes: [65, 63]
default charset:  UTF-8
file size: 4 bytes
raw bytes: [65, -28, -72, -83]
read as UTF-8:      A中
read as ISO-8859-1: 4 chars, [U+0041, U+00E4, U+00B8, U+00AD]
read as US-ASCII -> java.nio.charset.MalformedInputException: Input length = 1
café in ISO-8859-1: 4 bytes, back: café
FileReader read back: 茶 (3 bytes on disk)
```

The same two characters are 4, 4 or (lossily) 2 bytes depending on the charset. Reading with the wrong one gives four wrong characters or an exception. `FileReader` read UTF-8 correctly because the default charset is UTF-8 on JDK 18 and later.

### 4. Big files, line by line: [`Ex4BigFiles.java`](../../code/part-1-core-java/23-file-io-and-console-input/Ex4BigFiles.java)

```text
London orders: 2
  read: order_id,customer,city,item,quantity,unit_price_cents
  read: 1001,Ada,London,Notebook,3,450
  read: 1002,Linus,Helsinki,Pen,10,120
  read: 1003,Wei,上海,Tea 茶,2,899
first tea order: 1003,Wei,上海,Tea 茶,2,899
BufferedReader: 10 lines, 1 blank
customers.txt: [Ada, Grace, Linus, Wei]
```

`Files.lines` stopped reading after the first match. `readLine` counted all 10 lines, including the blank one, and `BufferedWriter` wrote the distinct customers one per line.

### 5. Files, folders and their exceptions: [`Ex5FilesAndDirs.java`](../../code/part-1-core-java/23-file-io-and-console-input/Ex5FilesAndDirs.java)

```text
created ex5-sandbox/docs/2026, isDirectory true
exists(a.txt) true, exists(zzz.txt) false
copy onto b.txt -> java.nio.file.FileAlreadyExistsException: ex5-sandbox/b.txt
copy with REPLACE_EXISTING ok
moved to ex5-sandbox/docs/2026/b-moved.txt, b.txt still there? false
list: [ex5-sandbox/a.txt, ex5-sandbox/docs]
walk:
  ex5-sandbox/
  ex5-sandbox/a.txt
  ex5-sandbox/docs/
  ex5-sandbox/docs/2026/
  ex5-sandbox/docs/2026/b-moved.txt
.txt files: [a.txt, b-moved.txt]
readString(missing.txt) -> java.nio.file.NoSuchFileException: ex5-sandbox/missing.txt
delete(missing.txt) -> java.nio.file.NoSuchFileException: ex5-sandbox/missing.txt
deleteIfExists(missing.txt) = false
delete(docs/2026) -> java.nio.file.DirectoryNotEmptyException: ex5-sandbox/docs/2026
createDirectory(docs/2026) -> java.nio.file.FileAlreadyExistsException: ex5-sandbox/docs/2026
File.exists() = false, File.delete() = false
toPath() = ex5-sandbox/missing.txt, toFile() = ex5-sandbox/missing.txt
sandbox exists after cleanup? false
```

`list` sees one level and `walk` sees everything; both are sorted for a fixed order. Each failure is a specific `IOException` subclass naming the path, where the legacy `File.delete()` only says `false`.

### 6. `Scanner` and the leftover newline: [`Ex6ScannerInput.java`](../../code/part-1-core-java/23-file-io-and-console-input/Ex6ScannerInput.java)

```bash
printf 'Ada Lovelace\n36\nLondon\nseven 7x\n42\nthat is all\n上海\n' | java -cp out Ex6ScannerInput
```

```text
name? [Ada Lovelace]
age? [36]
city? []  <- the leftover newline
city is really [London]
lucky number? 'seven' is not a number, again? '7x' is not a number, again? [42]
extra line 1: that is all
extra line 2: 上海
end of input, Ada Lovelace (36) from London
```

Piped input isn't echoed, so each answer appears right after its prompt. The `nextLine()` after `nextInt()` returned the empty rest of the `36` line, `hasNextInt()` skipped two bad tokens, and `hasNextLine()` ended the loop at the end of the input. Without the `hasNextInt()` check, a non-number crashes `nextInt()`; with `printf 'Ada\nthirty-six\n'`:

```text
name? [Ada]
age? Exception in thread "main" java.util.InputMismatchException
	at java.base/java.util.Scanner.throwFor(Scanner.java:977)
	at java.base/java.util.Scanner.next(Scanner.java:1632)
	at java.base/java.util.Scanner.nextInt(Scanner.java:2297)
	at java.base/java.util.Scanner.nextInt(Scanner.java:2251)
	at Ex6ScannerInput.main(Ex6ScannerInput.java:15)
```

### 7. Bytes, `readLine` and `null`: [`Ex7LineInput.java`](../../code/part-1-core-java/23-file-io-and-console-input/Ex7LineInput.java)

```bash
printf 'A中\n10\n 20\n\nabc\n12\n' | java -cp out Ex7LineInput
```

```text
console: null
first line as bytes: 65 228 184 173
skipped: For input string: "abc"
readLine() returned null: 3 numbers, total 42
```

`System.console()` is `null` because the input is a pipe. `System.in.read()` shows the first line as raw UTF-8 bytes; then a `BufferedReader` reads the remaining lines until `readLine()` returns `null`, skipping the blank line and the non-number.

## Recap

- `Path.of(...)` names a file without touching the disk. `resolve`, `resolveSibling`, `getFileName`, `getParent`, `normalize` and `relativize` work on the names only.
- Relative paths are resolved against the **working directory**, the folder `java` was started from. `Path.of("").toAbsolutePath()` shows where that is.
- Small files: `Files.readString`/`writeString`, `readAllLines`/`write`. Writing overwrites by default; `StandardOpenOption.APPEND`, `CREATE` and `CREATE_NEW` change that.
- Files hold bytes; a charset maps characters to bytes. The `Files` methods default to UTF-8. `FileReader`/`FileWriter` use the platform default, which is UTF-8 since JDK 18 (JEP 400). The wrong charset gives mojibake or `MalformedInputException`.
- Big files: `Files.lines` is a lazy stream, and `Files.newBufferedReader`'s `readLine()` returns `null` at the end. Close both (and `BufferedWriter`, which flushes on close) with try-with-resources.
- `createDirectories`, `copy`, `move`, `delete`, `deleteIfExists`, `list` and `walk` manage the file system. Close and sort `list`/`walk` streams; delete trees deepest-first.
- `IOException` is checked. `NoSuchFileException`, `FileAlreadyExistsException` and `DirectoryNotEmptyException` name the path in their message.
- `java.io.File` is legacy and reports many failures as `false`; prefer `Path`, converting with `toPath()` and `toFile()`.
- `System.in` is a byte stream. `Scanner` reads tokens and lines; after `nextInt()` the newline is still there, and `hasNextInt()` checks before reading. `BufferedReader(new InputStreamReader(System.in))` reads lines until `readLine()` returns `null`. `System.console()` is `null` when input is piped.

---

<!-- nav -->
[← 22 — Dates & times (`java.time`)](22-dates-and-times.md) · [📋 Roadmap](../ROADMAP.md) · [24 — Concurrency basics (threads, executors, virtual threads) →](24-concurrency-basics.md)
<!-- /nav -->
