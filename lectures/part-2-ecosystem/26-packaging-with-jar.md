# 26 — Packaging with `jar`

<!-- nav -->
[← 25 — JDK, JVM & classpath in depth (memory, garbage collection)](25-jvm-and-classpath-in-depth.md) · [📋 Roadmap](../ROADMAP.md) · [27 — Why build tools? Maven basics & project layout →](27-maven-basics-and-project-layout.md)
<!-- /nav -->

> **Goal:** Pack compiled classes and resources into a jar, make it runnable with `java -jar`, connect it to a library jar through its manifest, read resources and version information from inside it, and see why "fat jars" exist.

## What a jar is

So far every program ran from a folder: `javac -d out ...`, then `java -cp out ...`. That works on the machine that compiled it, but nobody ships a folder of `.class` files. The standard unit of shipping is a **jar** (Java ARchive): one file that holds

- the compiled `.class` files, in their package folders,
- **resources**: any other files the program reads at run time (text, `.properties`, images, ...),
- a small text file, `META-INF/MANIFEST.MF`, with information *about* the jar.

A jar is a plain **zip file**. Any zip tool can open it, and the JDK's `jar` tool can create and read it. Here is the jar of this lesson's full example, listed by `unzip`:

```text
$ unzip -l dist/wordstats.jar
Archive:  dist/wordstats.jar
  Length      Date    Time    Name
---------  ---------- -----   ----
        0  2026-12-09 17:05   META-INF/
      199  2026-12-09 17:05   META-INF/MANIFEST.MF
        0  2026-12-09 17:05   com/
        0  2026-12-09 17:05   com/example/
        0  2026-12-09 17:05   com/example/wordstats/
     4472  2026-12-09 17:05   com/example/wordstats/Main.class
      307  2026-12-09 17:05   com/example/wordstats/sample.txt
       82  2026-12-09 17:05   com/example/wordstats/stopwords.txt
---------                     -------
     5060                     8 files
```

(Dates and times vary.) `jar --list --file dist/wordstats.jar` prints the same eight names, one per line, without sizes and dates. The folder structure inside the jar is exactly the structure under `out/`: `com/example/wordstats/Main.class` is the class `com.example.wordstats.Main`, as in lesson 18. For the JVM a jar is just another classpath entry, like a directory (lesson 25).

```mermaid
flowchart TB
    J["wordstats.jar (a zip file)"]
    J --> M["META-INF/MANIFEST.MF<br/>facts about the jar:<br/>main class, class path, version"]
    J --> C["com/example/wordstats/Main.class<br/>compiled code, in package folders"]
    J --> R["com/example/wordstats/sample.txt<br/>com/example/wordstats/stopwords.txt<br/>resources"]
```

---

## Creating a jar: `jar --create`

The build has two steps: compile into `out/`, then archive `out/`:

```bash
javac -d out $(find src -name "*.java")
jar --create --file app.jar -C out .
```

| Option | Meaning |
|---|---|
| `--create` (`-c`) | make a new archive |
| `--file app.jar` (`-f`) | the archive's file name; missing parent folders are created |
| `-C out` | change into `out/` before adding the files that follow |
| `.` | add everything in the current folder (which is now `out/`) |

`-C` matters. Without it, the folder name `out/` itself ends up inside the jar, the package folders no longer start at the jar's root, and the class can't be found:

```text
$ jar --create --file x.jar out
$ jar --list --file x.jar
META-INF/
META-INF/MANIFEST.MF
out/
out/com/
...
$ java -cp x.jar com.example.wordstats.Main
Error: Could not find or load main class com.example.wordstats.Main
Caused by: java.lang.ClassNotFoundException: com.example.wordstats.Main
```

`-C` can be repeated, and the part after it can be a subfolder or a single file. The exercises use that to put one package into each jar, for example `-C out com/example/ex5`.

The `jar` tool also has the old one-letter forms, which look like `tar` and are still common in scripts and older articles:

| Long form | Short form |
|---|---|
| `jar --create --file app.jar -C out .` | `jar cf app.jar -C out .` |
| `jar --list --file app.jar` | `jar tf app.jar` |
| `jar --extract --file app.jar` | `jar xf app.jar` (into the current folder) |

```mermaid
flowchart LR
    S["src/**/*.java"] -- "javac -d out" --> O["out/<br/>package folders<br/>with .class files"]
    RES["resources/"] -- "cp -r resources/. out/" --> O
    O -- "jar --create -C out ." --> JAR["app.jar"]
    JAR -- "java -jar app.jar" --> RUN["running program"]
```

`javac` only compiles `.java` files; it does not copy other files. Resources have to be copied into `out/` before archiving (the full example does that with `cp`). Maven automates this step with its `src/main/resources` folder (lesson 27).

---

## The manifest

`jar` always writes `META-INF/MANIFEST.MF`, even when nothing is asked for. A manifest is a list of `Name: value` lines. `unzip -p` prints one entry of a zip to the screen:

```text
$ unzip -p x.jar META-INF/MANIFEST.MF
Manifest-Version: 1.0
Created-By: 25.0.5.1 (Eclipse Adoptium)
```

`Created-By` names the JDK that ran `jar`. The attributes this lesson uses:

| Attribute | Used by | Meaning |
|---|---|---|
| `Main-Class` | `java -jar` | the class whose `main` method starts the program |
| `Class-Path` | the class loader | other jars to add to the classpath, relative to this jar's folder |
| `Implementation-Title` | `Package.getImplementationTitle()` | the product's name |
| `Implementation-Version` | `Package.getImplementationVersion()` | the product's version |
| `Implementation-Vendor` | `Package.getImplementationVendor()` | who made it |

There are two ways to add attributes: `--main-class` for the main class, and `--manifest file` to merge in a text file with any other lines. The file needs a **newline after its last line**: without one, the last line is silently dropped (shown in Exercise 6). Lines longer than 72 bytes are wrapped onto continuation lines that start with a space; `jar` does that itself.

---

## Executable jars: `Main-Class` and `java -jar`

A jar without `Main-Class` can only be used as a classpath entry. `java -jar` refuses it:

```text
$ jar --create --file ex2-plain.jar -C out com/example/ex2
$ java -jar ex2-plain.jar
no main manifest attribute, in ex2-plain.jar
```

With `--main-class`, the jar names its own starting point ([Exercise 2](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex2/Ex2Hello.java)):

```text
$ jar --create --file ex2.jar --main-class com.example.ex2.Ex2Hello -C out com/example/ex2
$ java -jar ex2.jar one "two words"
hello from com.example.ex2.Ex2Hello
args: [one, two words]
java.class.path: ex2.jar

$ unzip -p ex2.jar META-INF/MANIFEST.MF
Manifest-Version: 1.0
Created-By: 25.0.5.1 (Eclipse Adoptium)
Main-Class: com.example.ex2.Ex2Hello
```

Everything after the jar's name goes to `main` as `args`. The user no longer needs to know a package name or the classpath: `java -jar file.jar` is the whole command. Spring Boot apps are started the same way (Part 3).

`jar` does not check that the main class exists. A typo is only found when the jar runs, and a wrong file name fails before that:

```text
$ java -jar ex2-typo.jar
Error: Could not find or load main class com.example.ex2.Ex2Helo
Caused by: java.lang.ClassNotFoundException: com.example.ex2.Ex2Helo

$ java -jar missing.jar
Error: Unable to access jarfile missing.jar
```

### Other classes in the same jar

`java -jar` always starts `Main-Class`. Any other class with a `main` method is started the lesson-18 way, with the jar as the classpath: `java -cp app.jar com.example.Other`. Writing `java -jar app.jar com.example.Other` does *not* do that; the class name just becomes the first argument of the main class ([Exercise 5](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex5/Ex5Tool.java)).

---

## `java -jar` ignores `-cp` and `CLASSPATH`

With `-jar`, the jar is the **only** source of application classes. A `-cp` option and the `CLASSPATH` variable are both ignored, without a warning ([Exercise 3](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex3/Ex3ClasspathCheck.java) looks for a class from `lib/ex3-helper.jar`):

```text
$ java -cp ex3.jar:lib/ex3-helper.jar com.example.ex3.Ex3ClasspathCheck
java.class.path: ex3.jar:lib/ex3-helper.jar
found Ex3Helper: helper loaded
$ java -cp lib/ex3-helper.jar -jar ex3.jar
java.class.path: ex3.jar
not found: com.example.ex3.helper.Ex3Helper
```

So how does an executable jar use a library? Its manifest lists the library jars in **`Class-Path`**: space-separated paths, relative to the folder the jar itself is in (not the current folder):

```text
Class-Path: lib/textkit.jar
```

```mermaid
flowchart TB
    CMD["java -jar dist/wordstats.jar"] --> MF["read META-INF/MANIFEST.MF"]
    MF --> MC{"Main-Class<br/>present?"}
    MC -- "no" --> ERR["no main manifest attribute"]
    MC -- "yes" --> CP["classpath = the jar itself<br/>plus each Class-Path entry,<br/>resolved next to the jar"]
    CP --> IGN["-cp and CLASSPATH:<br/>ignored"]
    CP --> RUN["load Main-Class, call main"]
```

`Class-Path` is also honoured when the jar is on a normal `-cp` classpath; Exercise 3 shows both, plus a run from another folder. If a listed jar is missing, nothing complains at start-up. The error comes at the first use of a class from it, as the `NoClassDefFoundError` from lesson 25 (shown in the full example).

---

## Resources inside a jar

Resources are found the same way as classes: through the class loader, which searches the classpath. That is why the same call works from `out/` and from a jar:

```java
InputStream in = Main.class.getResourceAsStream("/com/example/wordstats/stopwords.txt");
```

| Name | Resolved from | Example |
|---|---|---|
| `"/a/b/file.txt"` (leading `/`) | the classpath root | `/ex4-config.properties` |
| `"file.txt"` (no `/`) | the class's own package folder | `greeting.txt` next to `com/example/ex4/Ex4Resources.class` |
| `getClassLoader().getResourceAsStream("a/b/file.txt")` | always the root; no leading `/` | |

A resource that doesn't exist gives `null`, not an exception, so the code checks for it.

The tempting alternative is to treat the resource as a file: get its URL, turn it into a `Path`, and use `Files` (lesson 23). That works only while the resource is a real file on disk. Inside a jar the URL has the `jar:` scheme, and the default file system can't open it ([Exercise 4](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex4/Ex4Resources.java), same code, two runs; absolute paths shortened to `.../`):

```text
$ java -cp out com.example.ex4.Ex4Resources
URL protocol: file
URL:          file:.../exercises/out/com/example/ex4/greeting.txt
...
Files.readString: hello from greeting.txt

$ java -jar ex4.jar
URL protocol: jar
URL:          jar:file:.../exercises/ex4.jar!/com/example/ex4/greeting.txt
...
Files.readString failed: java.nio.file.FileSystemNotFoundException
```

The `!/` separates the jar file from the entry inside it. This is a classic bug: code that reads `Path.of(url.toURI())` passes every test run from the IDE or `out/`, then fails once packaged. `getResourceAsStream` works in both places.

```mermaid
flowchart LR
    ASK["Main.class.getResource(...)"] --> WHERE{"where is the<br/>classpath entry?"}
    WHERE -- "a folder" --> F["file: URL"]
    WHERE -- "a jar" --> JU["jar:file: URL<br/>(entry after !/)"]
    F --> OK1["getResourceAsStream: works<br/>Path plus Files: works"]
    JU --> OK2["getResourceAsStream: works<br/>Path plus Files: FileSystemNotFoundException"]
```

---

## Version information

The `Implementation-*` attributes give a program its own version number without hard-coding it. `Package` reads them from the manifest of the jar the package was loaded from ([Exercise 6](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex6/Ex6Version.java)):

```java
String version = Main.class.getPackage().getImplementationVersion();
```

From `out/` there is no manifest, so every value is `null`; a program should be ready for that. The full example prints the version of the app and of its library, each from its own jar. Maven can fill these attributes from `pom.xml` (lesson 36 shows them in a Spring Boot jar), and Spring Boot prints the version in its start-up log line when it is present.

## Modular jars, briefly

Lesson 18 mentioned modules. A **modular jar** is a jar with a compiled `module-info.class` at its root. `jar --describe-module` prints its module descriptor. This lesson's jars are plain (non-modular) jars, so the tool derives an **automatic module** name from the file name instead:

```text
$ jar --describe-module --file textkit/textkit.jar
No module descriptor found. Derived automatic module.

textkit automatic
requires java.base mandated
contains com.example.textkit
```

Plain jars on the classpath are what most applications, and all of this course's Spring Boot apps, use.

## Thin jars, fat jars

The full example ships as a **thin** jar: `wordstats.jar` holds only its own classes, and `lib/textkit.jar` must sit next to it. With one library that is easy. A real application often has dozens of library jars, and every one must be copied along and listed in `Class-Path`.

A **fat jar** (also called an **uber jar**) solves this by putting the application *and all its libraries* into one file, so `java -jar app.jar` is all that is needed on any machine with a JVM.

```mermaid
flowchart LR
    subgraph Thin["thin jar plus lib/"]
        T1["wordstats.jar<br/>Class-Path: lib/textkit.jar"] --> T2["lib/textkit.jar"]
    end
    subgraph Fat["one fat jar"]
        F1["wordstats-all.jar<br/>com/example/wordstats/...<br/>com/example/textkit/..."]
    end
    Thin -- "merge the libraries in" --> Fat
```

There are two common ways to build one, both done by build tools rather than by hand:

- **Unpack and repack**: the classes of every library are copied into the application jar, side by side. The Maven Shade plugin does this (lesson 28). Two libraries with a file of the same name inside them have to be merged or one is lost, so the plugin has rules for that.
- **Jars inside a jar**: Spring Boot's executable jar keeps each library as an untouched jar inside `BOOT-INF/lib/`, plus a small launcher as `Main-Class` that knows how to load classes from nested jars (Part 3). The standard class loader can't do that by itself.

---

## `jar` vs zip tools, and git

The `jar` tool writes a normal zip file, with two habits: it always adds a manifest, and it puts `META-INF/` first. Any zip tool can read a jar (`unzip -l` above), and the reverse works too: a zip with a `META-INF/MANIFEST.MF` entry, made by the `zip` command and named `ex7.zip`, runs with `java -jar ex7.zip` ([Exercise 7](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex7/Ex7ZipMade.java)). The `.jar` ending is a convention; Java tools look at the content.

Jars are **build output**, made from the sources at any time, so they are not committed. The repository's `.gitignore` says so:

```text
*.jar
!**/gradle/wrapper/gradle-wrapper.jar
```

The one exception is the small Gradle wrapper jar of lesson 31, which is a tool rather than build output. Libraries are not committed either: from lesson 27 on, Maven downloads them from Maven Central by name and version.

---

## Full example

### [`com.example.wordstats.Main`](../../code/part-2-ecosystem/26-packaging-with-jar/wordstats/src/com/example/wordstats/Main.java) and [`com.example.textkit.WordCounter`](../../code/part-2-ecosystem/26-packaging-with-jar/textkit/src/com/example/textkit/WordCounter.java)

Two separate projects in [`code/part-2-ecosystem/26-packaging-with-jar/`](../../code/part-2-ecosystem/26-packaging-with-jar/):

- **`textkit/`**, the library: `WordCounter` splits text into words and counts them. Its [`manifest.txt`](../../code/part-2-ecosystem/26-packaging-with-jar/textkit/manifest.txt) gives it `Implementation-Version: 2.1.0`.
- **`wordstats/`**, the CLI app: counts the words of a file (or of a bundled sample text), skips the stop words from a bundled list, and prints the top five. Both text files are resources under `resources/`. Its [`manifest.txt`](../../code/part-2-ecosystem/26-packaging-with-jar/wordstats/manifest.txt) holds `Class-Path: lib/textkit.jar` and `Implementation-Version: 1.0.0`.

The library is built first; the app is compiled **against** the library jar (`javac -cp`), then packaged into `dist/`, with the library copied to `dist/lib/`:

```bash
cd code/part-2-ecosystem/26-packaging-with-jar/textkit
javac -d out $(find src -name "*.java")
jar --create --file textkit.jar --manifest manifest.txt -C out .

cd ../wordstats
javac -cp ../textkit/textkit.jar -d out $(find src -name "*.java")
cp -r resources/. out/
mkdir -p dist/lib
jar --create --file dist/wordstats.jar --main-class com.example.wordstats.Main --manifest manifest.txt -C out .
cp ../textkit/textkit.jar dist/lib/
java -jar dist/wordstats.jar
```

```text
wordstats 1.0.0 (textkit 2.1.0)
source:   bundled sample
words:    62 (38 after stop words)
distinct: 27
top 5:
  class 5
  jar 4
  which 3
  files 2
  manifest 2
```

The manifest `jar` wrote combines `--main-class` with the lines from `manifest.txt`:

```text
$ unzip -p dist/wordstats.jar META-INF/MANIFEST.MF
Manifest-Version: 1.0
Class-Path: lib/textkit.jar
Implementation-Title: wordstats
Implementation-Version: 1.0.0
Created-By: 25.0.5.1 (Eclipse Adoptium)
Main-Class: com.example.wordstats.Main
```

Two more runs show what each piece contributes:

```text
$ java -cp out:../textkit/textkit.jar com.example.wordstats.Main
wordstats null (textkit 2.1.0)
source:   bundled sample
...

$ mv dist/lib/textkit.jar /tmp/        # (moved back afterwards)
$ java -jar dist/wordstats.jar
Exception in thread "main" java.lang.NoClassDefFoundError: com/example/textkit/WordCounter
	at com.example.wordstats.Main.main(Main.java:27)
Caused by: java.lang.ClassNotFoundException: com.example.textkit.WordCounter
	at java.base/jdk.internal.loader.BuiltinClassLoader.loadClass(BuiltinClassLoader.java:580)
	at java.base/java.lang.ClassLoader.loadClass(ClassLoader.java:490)
	... 1 more
```

- Run from `out/`, the app has no manifest, so its own version is `null`, while `textkit` still reports `2.1.0` from its jar. The resources load the same way in both runs.
- Without `lib/textkit.jar` the app starts, then fails at line 27, the first use of `WordCounter`. Line 27 builds the version line, so not even that line is printed.
- `java -cp ../textkit/textkit.jar -jar dist/wordstats.jar` fails with exactly the same error, because `java -jar` ignores `-cp`.

---

## Exercises

The exercises are one source tree under [`code/part-2-ecosystem/26-packaging-with-jar/exercises/`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/), one package per exercise, plus `resources/` and the small manifest files in `manifests/`. Compile once, then each exercise builds its own jar; its commands are shown with its output:

```bash
cd code/part-2-ecosystem/26-packaging-with-jar/exercises
javac -d out $(find src -name "*.java")
cp -r resources/. out/
jar --create --file ex1.jar --main-class com.example.ex1.Ex1JarInspector -C out com/example/ex1
java -jar ex1.jar      # ...and so on for each exercise
```

The jars land in `exercises/` (and `exercises/lib/`); they are git-ignored. Sizes and dates inside jars vary.

### 1. Looking inside a jar from Java: [`Ex1JarInspector.java`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex1/Ex1JarInspector.java)

```text
$ java -jar ex1.jar
inspecting: ex1.jar
entries (size -> compressed):
  META-INF/                                (directory)
  META-INF/MANIFEST.MF                       111 ->   107 bytes
  com/example/ex1/                         (directory)
  com/example/ex1/Ex1JarInspector.class     4350 ->  2152 bytes
manifest main attributes:
  Manifest-Version = 1.0
  Created-By = 25.0.5.1 (Eclipse Adoptium)
  Main-Class = com.example.ex1.Ex1JarInspector
Main-Class via constant: com.example.ex1.Ex1JarInspector
```

Run as `java -cp out com.example.ex1.Ex1JarInspector`, it prints `inspecting: out` and `not a jar: the class was loaded from a directory`. `JarFile` is a `ZipFile` that also parses the manifest. The entries are compressed, and with `-C out com/example/ex1` the jar holds only that folder, not `com/` and `com/example/`.

### 2. An executable jar: [`Ex2Hello.java`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex2/Ex2Hello.java)

The three jars and their runs are the ones in [Executable jars](#executable-jars-main-class-and-java--jar) above: `ex2-plain.jar` (no `Main-Class`), `ex2.jar` (`--main-class com.example.ex2.Ex2Hello`) and `ex2-typo.jar` (`--main-class com.example.ex2.Ex2Helo`):

```text
$ java -jar ex2-plain.jar
no main manifest attribute, in ex2-plain.jar
$ java -jar ex2.jar one "two words"
hello from com.example.ex2.Ex2Hello
args: [one, two words]
java.class.path: ex2.jar
$ java -jar ex2-typo.jar
Error: Could not find or load main class com.example.ex2.Ex2Helo
Caused by: java.lang.ClassNotFoundException: com.example.ex2.Ex2Helo
```

`--main-class` writes the `Main-Class` line that `java -jar` needs. The `jar` tool accepted the misspelled class name without complaint; only the run found the mistake.

### 3. `-cp` ignored, `Class-Path` honoured: [`Ex3ClasspathCheck.java`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex3/Ex3ClasspathCheck.java)

The helper class goes into its own jar; `ex3.jar` has no `Class-Path`, `ex3-cp.jar` gets one from [`manifests/ex3.mf`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/manifests/ex3.mf):

```bash
jar --create --file lib/ex3-helper.jar -C out com/example/ex3/helper
jar --create --file ex3.jar --main-class com.example.ex3.Ex3ClasspathCheck -C out com/example/ex3/Ex3ClasspathCheck.class
jar --create --file ex3-cp.jar --main-class com.example.ex3.Ex3ClasspathCheck --manifest manifests/ex3.mf -C out com/example/ex3/Ex3ClasspathCheck.class
```

```text
$ CLASSPATH=lib/ex3-helper.jar java -jar ex3.jar
java.class.path: ex3.jar
not found: com.example.ex3.helper.Ex3Helper
$ java -jar ex3-cp.jar
java.class.path: ex3-cp.jar
found Ex3Helper: helper loaded
$ cd .. && java -jar exercises/ex3-cp.jar
java.class.path: exercises/ex3-cp.jar
found Ex3Helper: helper loaded
$ cd exercises
$ java -cp ex3-cp.jar com.example.ex3.Ex3ClasspathCheck
java.class.path: ex3-cp.jar
found Ex3Helper: helper loaded
```

`CLASSPATH` fails here just like `-cp` did in [the section above](#java--jar-ignores--cp-and-classpath): neither reaches a `java -jar` program. `Class-Path` entries don't show up in `java.class.path`, but they are searched; they resolve next to the jar (the run from the parent folder still works), and they apply on a normal `-cp` too.

### 4. Resources from a folder and from a jar: [`Ex4Resources.java`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex4/Ex4Resources.java)

```bash
jar --create --file ex4.jar --main-class com.example.ex4.Ex4Resources -C out com/example/ex4 -C out ex4-config.properties
```

```text
$ java -jar ex4.jar
URL protocol: jar
URL:          jar:file:.../exercises/ex4.jar!/com/example/ex4/greeting.txt
relative:     hello from greeting.txt
absolute:     hello from greeting.txt
class loader: hello from greeting.txt
missing:      null
config:       ex4, green
Files.readString failed: java.nio.file.FileSystemNotFoundException
```

The run from `out/` (`java -cp out com.example.ex4.Ex4Resources`) prints the same middle lines; only the URL and the last line differ, as shown in [Resources inside a jar](#resources-inside-a-jar). All three ways of naming a resource, and loading `.properties` from the classpath root, work in both runs. Only the `Path` plus `Files` approach breaks inside the jar.

### 5. Two `main` methods in one jar: [`Ex5Main.java`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex5/Ex5Main.java), [`Ex5Tool.java`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex5/Ex5Tool.java)

```text
$ jar --create --file ex5.jar --main-class com.example.ex5.Ex5Main -C out com/example/ex5
$ java -jar ex5.jar a b
Ex5Main (the jar's Main-Class), args [a, b]
$ java -cp ex5.jar com.example.ex5.Ex5Tool a b
Ex5Tool (another class in the jar), args [a, b]
$ java -jar ex5.jar com.example.ex5.Ex5Tool
Ex5Main (the jar's Main-Class), args [com.example.ex5.Ex5Tool]
```

`java -jar` always means `Main-Class`, and extra words are only arguments. With `-cp`, any class in the jar can be started by its full name.

### 6. Version from the manifest: [`Ex6Version.java`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex6/Ex6Version.java)

[`manifests/ex6.mf`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/manifests/ex6.mf) has three `Implementation-*` lines; [`ex6-no-newline.mf`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/manifests/ex6-no-newline.mf) is the same text without the final newline:

```text
$ java -cp out com.example.ex6.Ex6Version
package: com.example.ex6
Implementation-Title:   null
Implementation-Version: null
Implementation-Vendor:  null
$ jar --create --file ex6.jar --main-class com.example.ex6.Ex6Version --manifest manifests/ex6.mf -C out com/example/ex6
$ java -jar ex6.jar
package: com.example.ex6
Implementation-Title:   ex6-demo
Implementation-Version: 3.4.1
Implementation-Vendor:  Example Corp
$ jar --create --file ex6-bad.jar --main-class com.example.ex6.Ex6Version --manifest manifests/ex6-no-newline.mf -C out com/example/ex6
$ java -jar ex6-bad.jar
package: com.example.ex6
Implementation-Title:   ex6-demo
Implementation-Version: 3.4.1
Implementation-Vendor:  null
```

From a folder there is no manifest, so all values are `null`. Without the final newline, `jar` drops the `Implementation-Vendor` line with no warning.

### 7. A jar made with `zip`: [`Ex7ZipMade.java`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/src/com/example/ex7/Ex7ZipMade.java)

The class and a hand-written manifest ([`manifests/ex7.mf`](../../code/part-2-ecosystem/26-packaging-with-jar/exercises/manifests/ex7.mf), one `Main-Class` line) are staged in `out/zip7/` and zipped with the ordinary `zip` command:

```bash
mkdir -p out/zip7/META-INF out/zip7/com/example
cp manifests/ex7.mf out/zip7/META-INF/MANIFEST.MF
cp -r out/com/example/ex7 out/zip7/com/example/
(cd out/zip7 && zip -r ../../ex7.zip .)
```

```text
$ jar --list --file ex7.zip
com/
com/example/
com/example/ex7/
com/example/ex7/Ex7ZipMade.class
META-INF/
META-INF/MANIFEST.MF
$ java -jar ex7.zip
running from ex7.zip
```

`jar` lists a zip, and `java -jar` runs it (so does `java -cp ex7.zip com.example.ex7.Ex7ZipMade`): the format is the same, and neither the tool that made the file nor its `.zip` ending matters. `zip` put `META-INF/` last; `jar` would have put it first.

## Recap

- A jar is a zip file holding `.class` files in package folders, resources, and `META-INF/MANIFEST.MF`. `jar --list` and `unzip -l` both show its contents.
- `jar --create --file app.jar -C out .` archives the contents of `out/`; forgetting `-C` puts an extra `out/` folder in the jar and breaks the class names. Resources must be copied into `out/` first, because `javac` doesn't.
- `--main-class` writes `Main-Class` into the manifest, which makes `java -jar app.jar` work; without it the error is `no main manifest attribute`. Other classes run with `java -cp app.jar com.example.Other`.
- `java -jar` ignores `-cp` and `CLASSPATH`. Libraries are listed in the manifest's `Class-Path`, relative to the jar's folder. A missing library shows up as `NoClassDefFoundError` at its first use.
- Read resources with `getResourceAsStream("/...")`: it works from folders and jars. `Path.of(url.toURI())` plus `Files` fails inside a jar with `FileSystemNotFoundException`.
- `Implementation-Version` (with `--manifest file`, which needs a final newline) is read by `getClass().getPackage().getImplementationVersion()`; it is `null` outside a jar.
- `jar --describe-module` shows a modular jar's descriptor, or the automatic module name of a plain jar.
- A fat (uber) jar puts the app and its libraries in one file: the Maven Shade plugin repacks the classes (lesson 28), and Spring Boot nests the library jars with its own launcher (Part 3).
- Jars are build output and git-ignored here; from lesson 27 on, Maven builds the jar and fetches the libraries.

---

<!-- nav -->
[← 25 — JDK, JVM & classpath in depth (memory, garbage collection)](25-jvm-and-classpath-in-depth.md) · [📋 Roadmap](../ROADMAP.md) · [27 — Why build tools? Maven basics & project layout →](27-maven-basics-and-project-layout.md)
<!-- /nav -->
