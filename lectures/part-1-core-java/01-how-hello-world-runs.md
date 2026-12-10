# 01 — How Your Hello World Actually Runs

<!-- nav -->
← Start · [📋 Roadmap](../ROADMAP.md) · [02 — Variables & primitive types →](02-variables-and-primitive-types.md)
<!-- /nav -->

> **Goal:** Understand what happens between writing `Main.java` and seeing `Hello, Java!` on screen.

## The code

File: [`code/part-1-core-java/01-how-hello-world-runs/Main.java`](../../code/part-1-core-java/01-how-hello-world-runs/Main.java)

```java
public class Main {
    public static void main(String[] args) {
        System.out.println("Hello, Java!");
    }
}
```

## The big picture: two steps

Java does **not** turn your code straight into machine code for your CPU. It takes two steps:

1. **Compile:** `javac` translates `.java` source into **bytecode** (`.class` files).
2. **Run:** `java` starts the **JVM** (Java Virtual Machine), which loads that bytecode and executes it.

```mermaid
flowchart LR
    A["Main.java<br/>(source code, human-readable)"] -->|javac| B["Main.class<br/>(bytecode, JVM-readable)"]
    B -->|java| C["JVM"]
    C --> D["Your CPU / OS<br/>(Linux, Windows, macOS…)"]
    D --> E["Hello, Java!"]
```

Why bother with a middle step? Bytecode is the same on every platform. You compile **once**, and the same `Main.class` runs on any machine that has a JVM. That's the old slogan *"Write once, run anywhere."*

---

## Step 1 — Compile with `javac`

```bash
cd code/part-1-core-java/01-how-hello-world-runs   # run everything from the lesson's code folder
javac -d out Main.java
```

| Part | Meaning |
|---|---|
| `javac` | The Java **c**ompiler (ships with the JDK) |
| `-d out` | Put the generated `.class` files in the `out/` directory |
| `Main.java` | The source file to compile |

Result: `out/Main.class`.

`javac` also **checks your code**. Typos, wrong types, and missing semicolons are caught here, *before* anything runs:

```text
Main.java:3: error: ';' expected
        System.out.println("Hello, Java!")
                                          ^
1 error
```

### Peek inside the `.class` file

It's binary, but you can look at it. Every class file starts with the "magic number" `CAFEBABE`:

```bash
$ xxd out/Main.class | head -1
00000000: cafe babe 0000 0045 001d 0a00 0200 0307  .......E........
```

`0x45` = 69, the class-file version for **Java 25**. A JVM older than 25 will refuse to run this file.

To see the actual instructions, *disassemble* it with `javap`:

```bash
$ javap -c -cp out Main
Compiled from "Main.java"
public class Main {
  public Main();
    Code:
         0: aload_0
         1: invokespecial #1                  // Method java/lang/Object."<init>":()V
         4: return

  public static void main(java.lang.String[]);
    Code:
         0: getstatic     #7                  // Field java/lang/System.out:Ljava/io/PrintStream;
         3: ldc           #13                 // String Hello, Java!
         5: invokevirtual #15                 // Method java/io/PrintStream.println:(Ljava/lang/String;)V
         8: return
}
```

Read the `main` part like this:

1. `getstatic`: fetch the static field `System.out` (a `PrintStream` connected to your terminal).
2. `ldc`: load the constant string `"Hello, Java!"`.
3. `invokevirtual`: call `println` on `System.out` with that string.
4. `return`: done.

That's your one line of Java, expressed in JVM instructions.

> 💡 `javap` also shows a `public Main()` constructor you never wrote. If you don't write a constructor, the compiler adds a default one for you.

---

## Step 2 — Run with `java`

```bash
$ java -cp out Main
Hello, Java!
```

| Part | Meaning |
|---|---|
| `java` | Launches the JVM |
| `-cp out` | **Classpath**: "look for classes in the `out/` directory" |
| `Main` | The **class name** to start (not a filename, so no `.class`!) |

### What the JVM does

```mermaid
sequenceDiagram
    participant You
    participant JVM
    participant ClassLoader
    participant Verifier
    participant Engine as Execution Engine<br/>(Interpreter + JIT)

    You->>JVM: java -cp out Main
    JVM->>ClassLoader: find class "Main" on the classpath
    ClassLoader->>ClassLoader: read out/Main.class
    ClassLoader->>Verifier: check bytecode is valid & safe
    Verifier-->>JVM: OK
    JVM->>Engine: call Main.main(args)
    Engine->>Engine: getstatic System.out<br/>ldc "Hello, Java!"<br/>invokevirtual println
    Engine-->>You: Hello, Java!
    JVM-->>You: main returns → JVM exits
```

1. **Class loading:** the JVM looks through the classpath for `Main.class`. It also loads the classes `Main` uses (`System`, `PrintStream`, `String`…) from the JDK's built-in modules.
2. **Verification:** the bytecode is checked so it can't do anything illegal (like corrupting memory).
3. **Execution:** the JVM finds the `main` method and calls it. Here that's the classic `public static void main(String[] args)`.
   - At first the bytecode is **interpreted** (one instruction at a time).
   - Code that runs often ("hot" code) is compiled to native machine code by the **JIT (Just-In-Time) compiler**, which makes it fast. Your `main` runs only once, so it's never JIT-compiled, but the JIT matters a lot for long-running servers like Spring Boot apps.
4. **Exit:** when `main` finishes (and no other threads are running), the JVM shuts down.

---

## Why `main` looks the way it does

```java
public static void main(String[] args)
```

This is the **classic** entry point. It's the one you'll see almost everywhere, including in Spring Boot apps.

| Keyword | What it does |
|---|---|
| `public` | Visible from anywhere, including the launcher calling it from "outside" |
| `static` | It belongs to the class itself, so the JVM can call it **without creating a `Main` object** first |
| `void` | Returns nothing (exit codes go through `System.exit(n)` instead) |
| `main` | The JVM looks for this exact name |
| `String[] args` | Command-line arguments: `java -cp out Main foo bar` → `args = ["foo", "bar"]` |

Java 25 relaxed these rules: `main` may also be non-`public`, non-`static`, and have no parameters. For an instance `main()` (no `static`), the launcher creates the object for you.

> 🆕 Since Java 25 you can write a much shorter "compact" program. This is a complete, valid program:
> ```java
> void main() {
>     IO.println("Hello, Java!");
> }
> ```
> It's designed for beginners. You'll still see the classic form in real-world code (and in Spring Boot), so it's worth knowing both.

---

## Shortcut: run a source file directly

For single-file programs you can skip the separate `javac` step:

```bash
$ java Main.java
Hello, Java!
```

This compiles **in memory** and runs it immediately. No `.class` file is written. It's handy for experiments, but real projects use a build tool (Maven or Gradle), which runs `javac` for you across hundreds of files. That's coming in a later lesson.

---

## JDK vs JRE vs JVM

```mermaid
flowchart TB
    subgraph JDK["JDK — Java Development Kit (what you installed: Temurin 25)"]
        tools["Dev tools: javac, javap, jar, jshell…"]
        subgraph JRE["Runtime — what's needed just to RUN Java"]
            lib["Standard library<br/>(java.lang, java.util, java.io…)"]
            JVM["JVM<br/>(class loader, verifier, interpreter, JIT, garbage collector)"]
        end
    end
```

- **JVM:** the engine that executes bytecode.
- **JRE** (runtime): the JVM plus the standard library.
- **JDK:** the runtime plus developer tools like `javac`. As a developer, you always want the JDK.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/01-how-hello-world-runs/`](../../code/part-1-core-java/01-how-hello-world-runs/). Compile and run it from there:

```bash
cd code/part-1-core-java/01-how-hello-world-runs
javac -d out *.java
java -cp out Ex1Args hello world      # ...and so on for each class
```

### 1. Command-line arguments: [`Ex1Args.java`](../../code/part-1-core-java/01-how-hello-world-runs/Ex1Args.java)

```text
$ java -cp out Ex1Args hello world
You passed 2 args
args[0] = hello
args[1] = world
$ java -cp out Ex1Args
You passed 0 args
$ java -cp out Ex1Args "hello world"
You passed 1 args
args[0] = hello world
```

Everything after the class name ends up in `args`. Spaces split arguments unless you put them in quotes.

### 2. Edit without recompiling: [`Ex2StaleClass.java`](../../code/part-1-core-java/01-how-hello-world-runs/Ex2StaleClass.java)

This transcript (from a scratch copy) compiles, changes `"Version 1"` to `"Version 2"` in the source, and runs again **without** `javac`:

```text
$ javac -d out Ex2StaleClass.java
$ java -cp out Ex2StaleClass
Version 1
$ sed -i 's/Version 1/Version 2/' Ex2StaleClass.java
$ java -cp out Ex2StaleClass
Version 1
$ javac -d out Ex2StaleClass.java
$ java -cp out Ex2StaleClass
Version 2
```

`java -cp out` runs the old `.class` file. It never looks at your `.java` source. Forgetting to recompile is a classic "why didn't my change do anything?" moment. (`java Ex2StaleClass.java` would always compile fresh.)

### 3. A missing semicolon: [`Ex3MissingSemicolon.java`](../../code/part-1-core-java/01-how-hello-world-runs/Ex3MissingSemicolon.java)

The broken line `System.out.println("Hello, Java!")` gives:

```text
Ex3MissingSemicolon.java:12: error: ';' expected
        System.out.println("Hello, Java!")
                                          ^
1 error
```

After putting the semicolon back:

```text
Hello, Java!
```

Read errors as **file:line: message**, and the `^` points to where the compiler got stuck. Because of the error, no `.class` file was written, so there was nothing to run.

### 4. Find your code in the bytecode: [`Ex4Javap.java`](../../code/part-1-core-java/01-how-hello-world-runs/Ex4Javap.java)

```text
$ java -cp out Ex4Javap
Bytecode is fun!
5
$ javap -c -cp out Ex4Javap
Compiled from "Ex4Javap.java"
public class Ex4Javap {
  public Ex4Javap();
    Code:
         0: aload_0
         1: invokespecial #1                  // Method java/lang/Object."<init>":()V
         4: return

  public static void main(java.lang.String[]);
    Code:
         0: getstatic     #7                  // Field java/lang/System.out:Ljava/io/PrintStream;
         3: ldc           #13                 // String Bytecode is fun!
         5: invokevirtual #15                 // Method java/io/PrintStream.println:(Ljava/lang/String;)V
         8: iconst_5
         9: istore_1
        10: getstatic     #7                  // Field java/lang/System.out:Ljava/io/PrintStream;
        13: iload_1
        14: invokevirtual #21                 // Method java/io/PrintStream.println:(I)V
        17: return
}
```

Your string shows up after `ldc`. There's no addition in the bytecode: `javac` already worked out `2 + 3` and stored `5` directly (`iconst_5`). Note also that this `println` takes an `(I)` (an `int`), not a `String`.

### 5. A compact program: [`Ex5Compact.java`](../../code/part-1-core-java/01-how-hello-world-runs/Ex5Compact.java)

```text
$ java -cp out Ex5Compact
Hello from a compact program!
$ javap -cp out Ex5Compact
Compiled from "Ex5Compact.java"
final class Ex5Compact {
  Ex5Compact();
  void main();
}
```

The short form is still a normal class underneath. `javac` names it after the file and adds the constructor for you.

### 6. The `jshell` REPL (no file needed)

`jshell` lets you type Java and see the result right away. Here the input was piped in, so the typed lines don't show after the `jshell>` prompts:

```bash
printf '1 + 2\n"hi".toUpperCase()\nint x = 10\nx * 2\nMath.sqrt(2)\n/exit\n' | jshell
```

```text
|  Welcome to JShell -- Version 25.0.5.1
|  For an introduction type: /help intro

jshell> $1 ==> 3

jshell> $2 ==> "HI"

jshell> x ==> 10

jshell> $4 ==> 20

jshell> $5 ==> 1.4142135623730951

jshell> |  Goodbye
```

No class, no `main`, no `javac`. Results you don't name are saved as `$1`, `$2`, and so on. The number is the snippet's ID: `int x = 10` was snippet 3, which is why the list jumps from `$2` to `$4`. Run plain `jshell` to type interactively, and `/exit` to quit. It's great for quick experiments.

## Recap

- `javac` turns **source → bytecode** and catches errors early.
- `java` starts the **JVM**, which loads, verifies, and executes bytecode, and JIT-compiles hot code.
- `-cp` (classpath) tells the JVM **where to find classes**.
- The classic entry point is `public static void main(String[] args)` (Java 25 also accepts simpler forms like `void main()`).

---

<!-- nav -->
← Start · [📋 Roadmap](../ROADMAP.md) · [02 — Variables & primitive types →](02-variables-and-primitive-types.md)
<!-- /nav -->
