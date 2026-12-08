# 01 — How Your Hello World Actually Runs

> **Goal:** Understand what happens between writing `Main.java` and seeing `Hello, Java!` on screen.

## The code

```java
// code/01-how-hello-world-runs/Main.java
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
cd code/01-how-hello-world-runs   # run everything from the lesson's code folder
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
```

### Peek inside the `.class` file

It's binary, but you can look at it. Every class file starts with the "magic number" `CAFEBABE`:

```bash
$ xxd out/Main.class | head -1
00000000: cafe babe 0000 0045 ...
```

`0x45` = 69, the class-file version for **Java 25**. A JVM older than 25 will refuse to run this file.

To see the actual instructions, *disassemble* it with `javap`:

```bash
$ javap -c -cp out Main
public static void main(java.lang.String[]);
  Code:
     0: getstatic     #7   // Field java/lang/System.out:Ljava/io/PrintStream;
     3: ldc           #13  // String Hello, Java!
     5: invokevirtual #15  // Method java/io/PrintStream.println:(Ljava/lang/String;)V
     8: return
```

Read it like this:

1. `getstatic`: fetch the static field `System.out` (a `PrintStream` connected to your terminal).
2. `ldc`: load the constant string `"Hello, Java!"`.
3. `invokevirtual`: call `println` on `System.out` with that string.
4. `return`: done.

That's your one line of Java, expressed in JVM instructions.

> 💡 `javap` also shows a `public Main()` constructor you never wrote. If you don't write a constructor, the compiler adds a default one for you.

---

## Step 2 — Run with `java`

```bash
java -cp out Main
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
3. **Execution:** the JVM looks for the exact method `public static void main(String[] args)` and calls it.
   - At first the bytecode is **interpreted** (one instruction at a time).
   - Code that runs often ("hot" code) is compiled to native machine code by the **JIT (Just-In-Time) compiler**, which makes it fast. For Hello World this never kicks in, but it matters a lot for servers like Spring Boot apps.
4. **Exit:** when `main` finishes (and no other threads are running), the JVM shuts down.

---

## Why `main` looks the way it does

```java
public static void main(String[] args)
```

| Keyword | Why it's needed |
|---|---|
| `public` | The JVM is calling it from "outside", so it must be visible |
| `static` | It belongs to the class itself, so the JVM can call it **without creating a `Main` object** first |
| `void` | Returns nothing (exit codes go through `System.exit(n)` instead) |
| `main` | The JVM looks for this exact name |
| `String[] args` | Command-line arguments: `java -cp out Main foo bar` → `args = ["foo", "bar"]` |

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
java Main.java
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

## Try it yourself

1. Change the message, recompile, and run it again. What happens if you run `java -cp out Main` **without** recompiling first?
2. Print the command-line arguments:
   ```java
   System.out.println("You passed " + args.length + " args");
   ```
   Then run `java -cp out Main hello world`.
3. Delete a semicolon and compile. Read the error message carefully.
4. Run `javap -c -cp out Main` again after your changes and find your new string in the bytecode.
5. Try `jshell`, the Java REPL. Type `1 + 2` or `"hi".toUpperCase()`, then `/exit` to quit.

## Recap

- `javac` turns **source → bytecode** and catches errors early.
- `java` starts the **JVM**, which loads, verifies, and executes bytecode, and JIT-compiles hot code.
- `-cp` (classpath) tells the JVM **where to find classes**.
- The entry point is `public static void main(String[] args)`.
