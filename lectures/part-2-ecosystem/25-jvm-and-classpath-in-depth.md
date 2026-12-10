# 25 — JDK, JVM & classpath in depth (memory, garbage collection)

<!-- nav -->
[← 24 — Concurrency basics (threads, executors, virtual threads)](../part-1-core-java/24-concurrency-basics.md) · [📋 Roadmap](../ROADMAP.md) · [26 — Packaging with `jar` →](26-packaging-with-jar.md)
<!-- /nav -->

> **Goal:** Follow a class from the classpath into the running JVM, see where its data lives (stack, heap, metaspace), watch the garbage collector free memory, and read what the JDK's own tools report about a running program.

## What `java -cp out Main` really does

Lesson 01 gave the short version: the JVM loads `Main.class`, verifies it, and runs it, interpreting first and JIT-compiling hot code. Here is the same path in a bit more detail:

```mermaid
flowchart LR
    L["java -cp out Main"] --> CL["class loader<br/>searches the classpath<br/>for Main.class"]
    CL --> V["verifier<br/>checks the bytecode<br/>is well-formed and type-safe"]
    V --> IN["interpreter<br/>runs bytecode<br/>one instruction at a time"]
    IN -- "method called often:<br/>it is hot" --> JIT["JIT compiler<br/>turns it into<br/>native machine code"]
    JIT --> NAT["native code runs<br/>from then on"]
    IN -- "first use of another class" --> CL
```

Two details matter in practice:

- **Loading is lazy.** The JVM doesn't load every class at startup. A class is loaded the first time the running code needs it, and its `static` initializer runs at that moment, once.
- **The JIT works on hot methods.** Running bytecode through the interpreter is slow but starts instantly. The JVM counts calls and loop iterations; when a method gets hot, a compiler thread turns it into native code in the background.

### Bytecode, a little closer

`javap -c` disassembles a class file (lesson 01). For a tiny method from [Exercise 1](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex1Bytecode.java), an excerpt of `javap -c -cp out Ex1Bytecode`:

```java
static int square(int x) {
    return x * x;
}
```

```text
  static int square(int);
    Code:
         0: iload_0
         1: iload_0
         2: imul
         3: ireturn
```

The JVM is a **stack machine**. Each method call gets a *frame* holding an array of **local variables** (here slot 0 holds `x`) and a small **operand stack**. `iload_0` pushes local 0 onto the operand stack, twice; `imul` pops two `int`s and pushes their product; `ireturn` returns the top value. The `i` prefix means `int`; `long` instructions start with `l` (`lload`, `ladd`).

### Watching the JIT

`-XX:+PrintCompilation` makes the JVM print a line every time it compiles a method. Exercise 1 calls `sumOfSquares(1_000)` 2,000 times, which calls `square` two million times:

```text
$ java -XX:+PrintCompilation -cp out Ex1Bytecode | grep -E "Ex1Bytecode|result"
19    8       3       Ex1Bytecode::square (4 bytes)
19    9       4       Ex1Bytecode::square (4 bytes)
21   10 %     3       Ex1Bytecode::sumOfSquares @ 4 (25 bytes)
21   11       3       Ex1Bytecode::sumOfSquares (25 bytes)
21   12 %     4       Ex1Bytecode::sumOfSquares @ 4 (25 bytes)
23   13       4       Ex1Bytecode::sumOfSquares (25 bytes)
result: 333833500
```

The first column is milliseconds since startup and the second is a compilation number; both vary between runs. The third number is the **tier**: HotSpot first compiles a hot method quickly at tier 3 (the C1 compiler, which also gathers statistics), then, if it stays hot, again at tier 4 (C2, slower to compile but much faster code). `%` marks an *on-stack replacement*: a long-running loop is switched to compiled code while it is still running. Three more matching lines, which mark replaced versions as "made not entrant", are left out here; without the `grep`, the output also lists hundreds of the JDK's own methods. This is why a Java server gets faster during its first seconds or minutes: the "warm-up".

---

## Class loaders

A **class loader** is the object that finds the bytes of a class and turns them into a `Class` object. There are three built in:

| Loader | Loads | `getClassLoader()` returns |
|---|---|---|
| **bootstrap** | the core of the JDK: `java.lang`, `java.util`, ... (module `java.base` and a few others) | `null` (it is part of the JVM itself) |
| **platform** | the other JDK modules, such as `java.sql` | the platform loader |
| **application** (also "system") | your classes, from the classpath | the app loader |

[Exercise 2](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex2ClassLoading.java) asks `String`, `java.sql.Date` and itself who loaded them (bootstrap, platform, app), then walks up the chain with `getParent()`: `app`, then `platform`, then `null` for bootstrap. When the app loader is asked for a class, it first lets its parents try; it searches the classpath only for classes they don't have. That is why a class of your own called `java.lang.String` can never replace the real one.

```mermaid
flowchart TB
    REQ["code needs class X"] --> APP["application loader"]
    APP -- "1. ask the parent first" --> PLAT["platform loader"]
    PLAT -- "2. ask the parent first" --> BOOT["bootstrap loader<br/>java.base: java.lang, java.util ..."]
    BOOT -- "not a core class" --> PLAT
    PLAT -- "not a platform class either" --> APP
    APP -- "3. search the classpath" --> CP["out/, jars ..."]
    CP -- "not found anywhere" --> ERR["ClassNotFoundException"]
```

### Seeing classes load: `-Xlog:class+load`

The JVM's unified logging (`-Xlog:...`) prints a line for every class it loads. For Exercise 2 (paths shortened to `.../`):

```text
$ java -Xlog:class+load -cp out Ex2ClassLoading | grep -E "Ex2|step"
[0.030s][info][class,load] Ex2ClassLoading source: file:/.../25-jvm-and-classpath-in-depth/out/
Ex2ClassLoading      -> app
step 1: main is running, Ex2Lazy not used yet
[0.054s][info][class,load] Ex2ClassLoading$Ex2Lazy source: file:/.../25-jvm-and-classpath-in-depth/out/
  (Ex2Lazy static initializer runs)
step 2: hello from Ex2Lazy
step 3: hello from Ex2Lazy (no second initialization)
```

The nested class `Ex2Lazy` is loaded between step 1 and step 2, exactly when `Ex2Lazy.hello()` is first called, and its static initializer runs once. Without the `grep` the log has about 700 lines even for this small program (the count varies by JDK build): `java.lang.Object` is first, with `source: shared objects file` (a pre-built archive of JDK classes that speeds up startup), and `java.sql.Date` comes from `source: jrt:/java.sql`, the JDK's module image.

---

## The classpath in depth

The classpath is an ordered **list of places** to look for classes. Each entry is either a **directory** (the root of a package tree, as in lesson 18) or a **jar file** (a zip of class files; lesson 26 builds them properly). Entries are separated by the platform's path separator: `:` on Linux and macOS (`-cp out:lib/greeting.jar`), `;` on Windows (`-cp "out;lib\greeting.jar"`).

```mermaid
flowchart LR
    ASK["load Ex3Greeting"] --> E1{"entry 1:<br/>out/lib/greeting.jar<br/>has Ex3Greeting.class?"}
    E1 -- "yes" --> USE1["loaded from the jar<br/>search stops"]
    E1 -- "no" --> E2{"entry 2:<br/>out/<br/>has Ex3Greeting.class?"}
    E2 -- "yes" --> USE2["loaded from out/"]
    E2 -- "no" --> FAIL["NoClassDefFoundError"]
```

### First match wins

[Exercise 3](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex3Classpath.java) uses a helper class `Ex3Greeting` and prints where it was loaded from. A copy of the helper also goes into a jar (all under `out/`, which is git-ignored):

```bash
javac -d out *.java
mkdir -p out/lib out/main-only
jar --create --file out/lib/greeting.jar -C out Ex3Greeting.class
cp out/Ex3Classpath.class out/main-only/
```

With both copies on the classpath, the order decides:

```text
$ java -cp out/lib/greeting.jar:out Ex3Classpath
classpath: out/lib/greeting.jar:out
hello from Ex3Greeting
loaded from: out/lib/greeting.jar

$ java -cp out:out/lib/greeting.jar Ex3Classpath
classpath: out:out/lib/greeting.jar
hello from Ex3Greeting
loaded from: out
```

The later copy is never looked at. Here both copies are identical, but with two *different* versions of a library on the classpath, the one listed first silently wins. That "wrong version" problem is a big reason build tools exist (lessons 27–28).

### `CLASSPATH`, the default, and wildcards

- With **no** `-cp` and no `CLASSPATH` variable, the classpath is `.`, the current directory.
- The **`CLASSPATH` environment variable** is used when there is no `-cp`. If both are given, `-cp` wins and the variable is ignored:

```text
$ CLASSPATH=out/lib/greeting.jar:out java -cp out Ex3Classpath
classpath: out
hello from Ex3Greeting
loaded from: out
```

A `CLASSPATH` left over in a shell profile is a classic source of confusion, so most people leave it unset and always pass `-cp`.

- **Wildcard**: an entry `dir/*` means "every `.jar` in `dir`". The `java` launcher expands it, so the program sees the jar names. It must be quoted, or the shell tries to expand it first:

```text
$ java -cp 'out/lib/*:out/main-only' Ex3Classpath
classpath: out/lib/greeting.jar:out/main-only
hello from Ex3Greeting
loaded from: out/lib/greeting.jar
```

The wildcard matches jars only, not `.class` files or subfolders: `java -cp 'out/*' Ex3Classpath` fails with `ClassNotFoundException: Ex3Classpath`, even though `out/Ex3Classpath.class` exists.

### `ClassNotFoundException` vs `NoClassDefFoundError`

The two names look alike but come from different situations:

```text
$ java -cp out/lib/greeting.jar Ex3Classpath
Error: Could not find or load main class Ex3Classpath
Caused by: java.lang.ClassNotFoundException: Ex3Classpath

$ java -cp out/main-only Ex3Classpath
classpath: out/main-only
Exception in thread "main" java.lang.NoClassDefFoundError: Ex3Greeting
	at Ex3Classpath.main(Ex3Classpath.java:10)
Caused by: java.lang.ClassNotFoundException: Ex3Greeting
	at java.base/jdk.internal.loader.BuiltinClassLoader.loadClass(BuiltinClassLoader.java:580)
	at java.base/java.lang.ClassLoader.loadClass(ClassLoader.java:490)
	... 1 more
```

| | When | Typical cause |
|---|---|---|
| `ClassNotFoundException` (checked exception) | a class is requested **by name** at run time: the main class from the command line, `Class.forName("...")` (lesson 20) | wrong name, or missing classpath entry |
| `NoClassDefFoundError` (an `Error`) | compiled code **refers to** a class that was there at compile time but is missing now | a jar left off the classpath at run time |

In the second run `main` starts fine and prints its first line; it fails only at line 10, the first use of `Ex3Greeting`, because loading is lazy. The `Caused by` shows the loader's own `ClassNotFoundException` underneath.

---

## Memory: stack, heap and metaspace

A running JVM keeps data in three main areas:

- **Stacks.** Each thread has its own stack. Every method call pushes a **frame** with that call's local variables and parameters (primitives directly, objects as references); returning pops it. Stack memory is freed automatically, in order.
- **The heap.** Every object and array created with `new` lives here, shared by all threads. Nothing is freed when a method returns: the garbage collector reclaims objects later, once nothing refers to them.
- **Metaspace.** Data *about* classes: their methods, fields and bytecode, loaded by the class loaders above. It lives in native memory outside the heap and grows as classes are loaded.

```java
static int area(Point p) { int a = p.x() * p.y(); return a; }   // a lives in area's frame

Point p = new Point(3, 4);   // in main: the reference p is in main's frame, the object on the heap
int result = area(p);        // area's frame gets a copy of the reference, not of the object
```

```mermaid
flowchart LR
    subgraph Stacks["stack of the main thread"]
        F2["frame: area<br/>p = reference<br/>a = 12"]
        F1["frame: main<br/>args = reference<br/>p = reference"]
    end
    subgraph HeapArea["heap (shared by all threads)"]
        PT["Point object<br/>x = 3, y = 4"]
        ARR["String array<br/>for args"]
    end
    subgraph Meta["metaspace"]
        PC["class data for Point:<br/>fields, methods, bytecode"]
    end
    F1 --> PT
    F2 --> PT
    F1 --> ARR
    PT -. "is an instance of" .-> PC
```

### Too deep: `StackOverflowError`

A thread's stack has a fixed size, 1 MB by default on 64-bit Linux, set with **`-Xss`**. Recursion without a base case keeps pushing frames until it runs out. [Exercise 4](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex4StackDepth.java) recurses with `down(n + 1)` forever; run with the argument `crash`, it lets the error escape and **throws `StackOverflowError`**:

```text
$ java -cp out Ex4StackDepth crash
Exception in thread "main" java.lang.StackOverflowError
	at Ex4StackDepth.down(Ex4StackDepth.java:11)
	at Ex4StackDepth.down(Ex4StackDepth.java:11)
	at Ex4StackDepth.down(Ex4StackDepth.java:11)
	... (1,024 "at" lines in total)
```

The JVM records at most 1,024 frames in a stack trace by default, so the output stops there even though the real stack is much deeper. Without `crash`, the program catches the error and reports the depth it reached: about 21,000 calls with the default stack, about 100,000 (sometimes twice that) with `-Xss4m` (Exercise 4). An overflow is almost always a bug, a missing or unreachable base case; raising `-Xss` is rarely the fix.

### Too much: `OutOfMemoryError`

The heap has a maximum size, **`-Xmx`**; **`-Xms`** sets the initial size. Without them, the JVM picks defaults from the machine: on this 16 GB machine, a maximum of about 4 GB (a quarter of the RAM) and a start of about 250 MB. `Runtime` reports three figures:

| Method | Meaning |
|---|---|
| `Runtime.getRuntime().maxMemory()` | the most the heap may grow to (about `-Xmx`) |
| `totalMemory()` | the heap currently **committed**: claimed from the operating system |
| `freeMemory()` | the unused part of `totalMemory()` |

[Exercise 5](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex5HeapLimits.java) keeps adding 256 KB arrays to a list. Every array stays reachable through the list, so none can be freed. With a 32 MB heap and the argument `crash`, it **throws `OutOfMemoryError: Java heap space`**:

```text
$ java -Xmx32m -cp out Ex5HeapLimits crash
at start:    max   32 MB, total  32 MB, free  30 MB
Exception in thread "main" java.lang.OutOfMemoryError: Java heap space
	at Ex5HeapLimits.fill(Ex5HeapLimits.java:20)
	at Ex5HeapLimits.main(Ex5HeapLimits.java:28)
```

The usual causes are a heap that is too small for the job, or a **memory leak**: objects kept reachable by mistake, such as a `static` list or cache that only ever grows. A bigger `-Xmx` cures the first and only delays the second.

---

## Garbage collection

### Reachability

The garbage collector (GC) doesn't count references. It starts from the **GC roots** (local variables in every thread's live frames, `static` fields of loaded classes, and a few JVM-internal references) and follows every reference it can. Whatever it reaches is **live**; everything else is **garbage**, and its memory can be reused.

```mermaid
flowchart LR
    subgraph Roots["GC roots"]
        LV["local variable<br/>cart in main"]
        SF["static field<br/>Shop.CACHE"]
    end
    LV --> A["Cart"]
    A --> B["ArrayList"]
    B --> C["Item: book"]
    SF --> D["HashMap"]
    E["Item: pen"] --> F["Item: ink"]
    F --> E
    G["old Cart<br/>(variable set to null)"]
    classDef dead fill:#f5d5d5,stroke:#a33
    class E,F,G dead
```

The shaded objects are unreachable. `pen` and `ink` refer to each other, but no path leads to them from a root, so they are garbage anyway: cycles are no problem for a tracing collector.

### Dropping a reference doesn't free memory by itself

[Exercise 6](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex6GarbageCollection.java) keeps about 40 MB in a list, sets the variable to `null`, then calls `System.gc()`. With `-Xlog:gc`, the JVM logs every collection:

```text
$ java -Xlog:gc -cp out Ex6GarbageCollection
[0.002s][info][gc] Using G1
collectors: [G1 Young Generation, G1 Concurrent GC, G1 Old Generation]
[0.063s][info][gc] GC(0) Pause Young (Normal) (G1 Evacuation Pause) 49M->1M(252M) 1.891ms
[0.091s][info][gc] GC(1) Pause Young (Normal) (G1 Evacuation Pause) 115M->1M(252M) 0.988ms
0. made about 195 MB of short-lived garbage, used now about 41 MB
1. reachable through data:   used about 81 MB
2. after data = null:        used about 81 MB
[0.105s][info][gc] GC(2) Pause Full (System.gc()) 81M->1M(34M) 5.460ms
3. after System.gc():        used about 1 MB
```

Read a GC line as *heap used before -> after (heap committed) pause time*. Step 2 shows that `data = null` changes nothing on its own; the memory is freed only when a collection runs (step 3). The timings and exact sizes **vary** between runs.

`System.gc()` is only a **request**. The JVM is free to ignore it, and with `-XX:+DisableExplicitGC` it does: step 3 then still reports `used about 81 MB`. Real code doesn't call it; the JVM collects when it needs to, as `GC(0)` and `GC(1)` show.

`Object.finalize()`, an old hook meant to run before an object is collected, was unreliable (no guarantee when, or whether, it runs) and is deprecated for removal: overriding it makes `javac` print `warning: [removal] finalize() in Object has been deprecated and marked for removal`. For files and connections, try-with-resources (lesson 12) is the right tool.

### Generations: most objects die young

Most objects live a very short time: a temporary string, an iterator, a lambda's captured values. Collectors exploit this by splitting the heap into a **young generation**, where new objects are created, and an **old generation** for objects that survive several collections. Young collections are frequent and cheap, because they only copy the few survivors out and treat the rest of the young area as empty.

```mermaid
flowchart LR
    ALLOC["new Item()"] --> EDEN["young: eden<br/>new objects"]
    EDEN -- "young GC:<br/>survivors copied" --> SURV["young: survivor"]
    EDEN -- "young GC:<br/>dead objects" --> GONE["space reused<br/>at no extra cost"]
    SURV -- "survived several<br/>young GCs" --> OLD["old generation<br/>long-lived objects"]
    OLD -- "collected less often<br/>(mixed or full GC)" --> GONE
```

That is exactly the `Pause Young` lines above: most of the 195 MB of short-lived arrays was cleaned up in two pauses of about 1–2 ms, with only about 1 MB surviving each time; the rest was still waiting in the young area at step 0.

### Collectors

The JVM ships several collectors, chosen with a flag:

| Collector | Flag | Idea |
|---|---|---|
| **G1** (Garbage-First) | `-XX:+UseG1GC` | the **default**: heap split into regions, short pauses with good throughput |
| Serial | `-XX:+UseSerialGC` | one thread, simple; for small heaps and single-CPU machines |
| Parallel | `-XX:+UseParallelGC` | many threads, aims for maximum throughput over short pauses |
| ZGC | `-XX:+UseZGC` | very short pauses even on huge heaps; does most work while the program runs |

Exercise 6 prints the names that `ManagementFactory.getGarbageCollectorMXBeans()` reports for each: `[Copy, MarkSweepCompact]` for Serial, `[PS MarkSweep, PS Scavenge]` for Parallel, and `[ZGC Minor Cycles, ZGC Minor Pauses, ZGC Major Cycles, ZGC Major Pauses]` for ZGC. G1 is the default on this machine, but it is an **ergonomic** choice, not a fixed one: told it has a single CPU (`-XX:ActiveProcessorCount=1`), the same JDK logs `Using Serial` instead, and HotSpot also picks Serial on machines with less than about 1.8 GB of memory. That matters for small containers. For most applications the default is the right choice; tuning collectors is a specialist topic.

---

## JDK tools at a glance

The JDK's `bin` folder has tools that look into running JVMs. `jps -l` lists them (process id and main class); `jcmd` alone prints the same list, and `jcmd <pid> <command>` sends a command to one of them: `VM.flags` (the flags in effect, including ones the JVM chose), `GC.heap_info` (the heap right now), `VM.metaspace`, and many more (`jcmd <pid> help` lists them). [Exercise 7](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex7JvmTools.java) sleeps for 20 seconds to give them something to look at.

Without a running program, `-XX:+PrintFlagsFinal` prints the value of every JVM flag; `grep` picks the interesting ones:

```text
$ java -XX:+PrintFlagsFinal -version 2>/dev/null | grep -E " UseG1GC | MaxHeapSize | ThreadStackSize "
   size_t MaxHeapSize                              = 4177526784                                {product} {ergonomic}
     intx ThreadStackSize                          = 1024                                   {pd product} {default}
     bool UseG1GC                                  = true                                      {product} {ergonomic}
```

`{ergonomic}` marks values the JVM picked for this machine: a 4 GB maximum heap and G1. `ThreadStackSize` is in KB, so 1 MB, the default `-Xss`. (`-version` makes the JVM exit right after printing the flags; `2>/dev/null` hides its version banner.)

---

## Full example

### [`JvmReport.java`](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/JvmReport.java)

A report about the JVM it runs in, read through the standard API: `System.getProperty` for version and classpath, `Runtime` for heap figures, the `java.lang.management` beans (`ManagementFactory`) for collectors and metaspace, and a loop over `getParent()` for the class-loader chain. With custom flags and a second classpath entry (the jar from Exercise 3):

```text
$ java -Xmx256m -XX:+UseSerialGC -cp out:out/lib/greeting.jar JvmReport
== Runtime
  Java version         25.0.5.1
  vendor               Eclipse Adoptium
  VM                   OpenJDK 64-Bit Server VM
  CPUs available       16
  JVM flags given      [-Xmx256m, -XX:+UseSerialGC]
== Garbage collectors
  Copy                 0 collections so far
  MarkSweepCompact     0 collections so far
== Memory
  heap max             247 MB  (the -Xmx limit)
  heap total           241 MB  (committed: claimed from the OS so far)
  heap free            237 MB  (unused part of total)
  metaspace used       661 KB  (class metadata, not heap)
== Class loaders
  JvmReport loaded by  app -> platform -> bootstrap
  String loaded by     null  (null means bootstrap)
== Classpath
  separator            ":"
  entry                out
  entry                out/lib/greeting.jar
```

`maxMemory()` reports 247 MB, a little under `-Xmx256m`: Serial keeps one of its two young-generation survivor spaces (8.5 MB here) empty at all times, and `maxMemory()` leaves it out. With plain `java -cp out JvmReport`, the same machine shows G1's three collectors, `heap max 3984 MB` and `heap total 252 MB`, the defaults from the machine's size. CPU count, heap and metaspace figures depend on the machine and JVM flags; the class-loader chain and the classpath entries follow from the command line.

---

## Exercises

All code for this lesson is in [`code/part-2-ecosystem/25-jvm-and-classpath-in-depth/`](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/). Compile and run it from there; the extra flags and setup for each exercise are shown with its output:

```bash
cd code/part-2-ecosystem/25-jvm-and-classpath-in-depth
javac -d out *.java
java -cp out JvmReport
java -cp out Ex1Bytecode      # ...and so on for each class
```

Memory sizes, timings, stack depths and process ids **vary** between runs and machines; class names, messages and the order of events don't.

### 1. Bytecode and the JIT: [`Ex1Bytecode.java`](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex1Bytecode.java)

```text
$ java -cp out Ex1Bytecode
result: 333833500
```

`javap -c` shows `square` as four instructions working on the operand stack. With `-XX:+PrintCompilation` (shown earlier), `square` and `sumOfSquares` are compiled at tier 3 and then tier 4 within the first few milliseconds.

### 2. Class loaders and lazy loading: [`Ex2ClassLoading.java`](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex2ClassLoading.java)

```text
String               -> bootstrap (null)
java.sql.Date        -> platform
Ex2ClassLoading      -> app
chain, starting at the application loader:
  app  (AppClassLoader)
  platform  (PlatformClassLoader)
  bootstrap  (built into the JVM, shown as null)
step 1: main is running, Ex2Lazy not used yet
  (Ex2Lazy static initializer runs)
step 2: hello from Ex2Lazy
step 3: hello from Ex2Lazy (no second initialization)
Class.forName -> java.lang.ClassNotFoundException: com.example.DoesNotExist
```

Core classes report a `null` loader (bootstrap). `Ex2Lazy` is initialized on first use, once. Asking for a missing class by name throws the checked `ClassNotFoundException`.

### 3. The classpath: [`Ex3Classpath.java`](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex3Classpath.java)

After the setup commands from the classpath section:

```text
$ java -cp out Ex3Classpath
classpath: out
hello from Ex3Greeting
loaded from: out
$ cd out && java Ex3Classpath
classpath: .
hello from Ex3Greeting
loaded from: .
```

Without `-cp` or `CLASSPATH`, the classpath is the current directory. Together with the runs above, this shows first match wins, `-cp` beating `CLASSPATH`, the jar wildcard, and the two "class not found" errors.

### 4. Stack depth: [`Ex4StackDepth.java`](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex4StackDepth.java)

Three runs with different stack sizes:

```text
$ java -cp out Ex4StackDepth
caught java.lang.StackOverflowError
frames before the stack was full: about 21590
after the catch: 7
$ java -Xss4m -cp out Ex4StackDepth
caught java.lang.StackOverflowError
frames before the stack was full: about 100343
after the catch: 7
$ java -Xss256k -cp out Ex4StackDepth
caught java.lang.StackOverflowError
frames before the stack was full: about 1765
after the catch: 7
```

The depths **vary** between runs (other default runs gave 21427, 21225 and 21679; another `-Xss256k` run gave 1905; `-Xss4m` runs gave either about 100,000 or about 200,000) because frame sizes depend on whether `down` is still interpreted or already JIT-compiled at that moment. With `-Xint` (interpreter only) the default stack held about 9837 frames, with `-Xcomp` (compile everything first) about 59024: compiled frames are much smaller. A quarter of the stack holds only about a twelfth of the frames, for two reasons: about 100 KB of every stack is reserved as guard space and never available to these calls, and with so few calls `down` is never JIT-compiled, so every frame is a large interpreter frame. Run in one mode only, a quarter of the stack holds about a sixth of the frames (`-Xint`: 9837 vs 1645). Once the error has unwound the frames, ordinary calls work again.

### 5. Heap limits: [`Ex5HeapLimits.java`](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex5HeapLimits.java)

```text
$ java -Xmx32m -cp out Ex5HeapLimits
at start:    max   32 MB, total  32 MB, free  30 MB
caught java.lang.OutOfMemoryError: Java heap space
256 KB arrays held when the heap was full: 93 (about 23 MB)
allocated 10 MB more after dropping the list
at the end:  max   32 MB, total  21 MB, free   8 MB
```

Only about 23 of the 32 MB could be filled: G1 splits this heap into 1 MB regions (Exercise 7), and each array is a little over 256 KB because of its header, so only three fit in a region and about a quarter of every region stays empty. The catch block sets the list to `null` **before** printing: an earlier version printed first and failed again with `OutOfMemoryError` inside the catch block, since building the message needs memory too. Once the list is unreachable, a 10 MB allocation succeeds.

### 6. Garbage collection: [`Ex6GarbageCollection.java`](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex6GarbageCollection.java)

The G1 run with `-Xlog:gc` is shown in the garbage collection section. The same program with the Serial collector:

```text
$ java -XX:+UseSerialGC -Xlog:gc -cp out Ex6GarbageCollection
[0.002s][info][gc] Using Serial
collectors: [Copy, MarkSweepCompact]
[0.068s][info][gc] GC(0) Pause Young (Allocation Failure) 67M->1M(241M) 0.756ms
[0.073s][info][gc] GC(1) Pause Young (Allocation Failure) 67M->1M(241M) 0.515ms
0. made about 195 MB of short-lived garbage, used now about 65 MB
[0.080s][info][gc] GC(2) Pause Young (Allocation Failure) 67M->3M(241M) 1.445ms
1. reachable through data:   used about 40 MB
2. after data = null:        used about 40 MB
[0.086s][info][gc] GC(3) Pause Full (System.gc()) 40M->1M(241M) 2.303ms
3. after System.gc():        used about 1 MB
```

Serial starts a young collection when its young area is full ("Allocation Failure" is the normal reason, not an error). The figures differ from G1's because the heap is laid out differently, but the story is the same: garbage counts as "used" until a collection runs.

### 7. `jps` and `jcmd`: [`Ex7JvmTools.java`](../../code/part-2-ecosystem/25-jvm-and-classpath-in-depth/Ex7JvmTools.java)

`java -Xmx64m -cp out Ex7JvmTools &` starts it in the background, then the tools run while it sleeps (pid 9813 in this run):

```text
pid 9813: running for 20 seconds
$ jps -l
9842 jdk.jcmd/sun.tools.jps.Jps
9813 Ex7JvmTools
$ jcmd 9813 VM.flags | tr ' ' '\n' | grep -E 'MaxHeapSize|UseG1GC'
-XX:MaxHeapSize=67108864
-XX:SoftMaxHeapSize=67108864
-XX:+UseG1GC
$ jcmd 9813 GC.heap_info
9813:
garbage-first heap   total reserved 65536K, committed 65536K, used 3215K [0x00000000fc000000, 0x0000000100000000)
 region size 1024K, 2 young (2048K), 0 survivors (0K)
$ jcmd 9813 VM.metaspace | head -3
9813:
Metaspace        used 361K, committed 576K, reserved 1114112K
 class space     used 27K, committed 128K, reserved 1048576K
pid 9813: done
```

`jps` lists itself too. `-Xmx64m` shows up as `MaxHeapSize=67108864` (64 × 1024 × 1024 bytes), and G1 divides that heap into 1 MB regions. Metaspace lives outside the heap and is measured separately.

## Recap

- `java -cp out Main`: the class loader finds the class file, the verifier checks it, the interpreter runs it, and the JIT compiles hot methods to native code (tier 3, then tier 4). Classes load lazily, on first use.
- Three built-in loaders: **bootstrap** (core JDK, shown as `null`), **platform**, **application** (the classpath). A loader asks its parent first. `-Xlog:class+load` shows every load.
- The classpath is an ordered list of directories and jars, separated by `:` (Linux, macOS) or `;` (Windows). The **first match wins**. `-cp` overrides the `CLASSPATH` variable; with neither, it is `.`. `dir/*` means all jars in `dir`.
- `ClassNotFoundException`: a class asked for by name isn't found. `NoClassDefFoundError`: compiled code refers to a class that is missing at run time.
- Each thread has a **stack** of frames (locals, sized by `-Xss`); objects live on the shared **heap** (`-Xms`, `-Xmx`); class data lives in **metaspace**, outside the heap. Overflows give `StackOverflowError` and `OutOfMemoryError: Java heap space`.
- The GC frees objects that are **unreachable** from the GC roots, cycles included. Young/old generations make cleaning up short-lived objects cheap. G1 is the default (Serial on a machine with one CPU or under about 1.8 GB of memory); Serial, Parallel and ZGC are the alternatives. `-Xlog:gc` logs collections. `System.gc()` is only a hint, and `finalize` is deprecated for removal.
- `jps`, `jcmd <pid> VM.flags | GC.heap_info | VM.metaspace` and `-XX:+PrintFlagsFinal` show what a JVM is actually doing.
- Next: lesson 26 packages classes into proper jars, and from lesson 27 Maven downloads libraries and builds the classpath for you.

---

<!-- nav -->
[← 24 — Concurrency basics (threads, executors, virtual threads)](../part-1-core-java/24-concurrency-basics.md) · [📋 Roadmap](../ROADMAP.md) · [26 — Packaging with `jar` →](26-packaging-with-jar.md)
<!-- /nav -->
