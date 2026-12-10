# 27 — Why build tools? Maven basics & project layout

<!-- nav -->
[← 26 — Packaging with `jar`](26-packaging-with-jar.md) · [📋 Roadmap](../ROADMAP.md) · [28 — `pom.xml`, dependencies & the Maven lifecycle →](28-pom-dependencies-and-lifecycle.md)
<!-- /nav -->

> **Goal:** See what a build tool does for you, lay out a project the way Maven expects, read a minimal `pom.xml` line by line, and build, run, package and clean a project with `mvn`.

## Why a build tool?

[Lessons 25](25-jvm-and-classpath-in-depth.md) and [26](26-packaging-with-jar.md) did everything by hand: `javac -d out`, a classpath typed out with `-cp`, `jar --create` with a manifest. That works for three classes. It stops working for a real project:

- **Many steps, every time.** Compile the main code, copy config files next to the classes, compile the tests, run them, build the jar. Forget one and the jar is stale or broken.
- **Libraries.** A real application uses dozens of jars. By hand you would find each one on a website, download it, find out which other jars *it* needs, download those too, and keep the whole list in your `-cp`. Then a new version comes out.
- **Repeatable builds.** "It compiles on my machine" is not enough. The build should give the same result on every laptop and on the CI server, from the same description.
- **IDE integration.** IntelliJ IDEA, Eclipse and VS Code can open a project from its build file: they read the source folders, the Java version and the libraries from it, so nobody configures the IDE by hand.

A **build tool** reads one description of the project and runs all of those steps. In the Java world there are two main ones:

| | Maven | Gradle |
|---|---|---|
| build file | `pom.xml` (XML, declarative) | `build.gradle.kts` or `build.gradle` (Kotlin or Groovy code) |
| since | 2004 | 2008 (1.0 in 2012) |
| style | fixed lifecycle, configured by plugins | flexible task graph |
| this course | lessons 27–30 | lesson 31 |

Both use the same directory layout and download libraries from the same place (Maven Central), so most of this lesson applies to Gradle too.

```mermaid
flowchart LR
    subgraph Manual["by hand (lessons 25-26)"]
        D["download jars<br/>from websites"] --> C["javac -d out -cp ..."]
        C --> R["copy config files"]
        R --> J["jar --create ..."]
    end
    subgraph Maven["with Maven"]
        P["pom.xml<br/>(one description)"] --> M["mvn package"]
        M --> T["target/app.jar"]
    end
    Manual -- "same steps, written down once" --> Maven
```

---

## Convention over configuration: the standard layout

Maven does not ask where your sources are. It **assumes** a fixed layout, and if you follow it, the `pom.xml` stays tiny. This is called *convention over configuration*: you only configure what differs from the convention.

```text
my-app/
├── pom.xml                      the project description
├── src/
│   ├── main/
│   │   ├── java/                application code, in package folders
│   │   │   └── com/example/app/
│   │   │       └── App.java
│   │   └── resources/           non-code files that ship with the app
│   └── test/
│       ├── java/                test code (lesson 29), never in the jar
│       └── resources/           files only the tests need
└── target/                      everything Maven generates (git-ignored)
    ├── classes/                 compiled main code + copied resources
    ├── test-classes/            compiled tests
    └── my-app-1.0-SNAPSHOT.jar
```

```mermaid
flowchart LR
    SJ["src/main/java<br/>.java files"] -- "compiled by javac" --> TC["target/classes"]
    SR["src/main/resources<br/>.properties, .txt, ..."] -- "copied as they are" --> TC
    TJ["src/test/java"] -- "compiled" --> TTC["target/test-classes"]
    TC -- "zipped" --> JAR["target/name-version.jar"]
    TTC -. "used to run tests,<br/>not packaged" .-> JAR
```

Two rules follow from this:

- **`src/` is yours, `target/` is Maven's.** Never edit anything in `target/`; it can be deleted and rebuilt at any time (that is what `mvn clean` does). It belongs in `.gitignore`.
- The folders below `src/main/java` are the **package** folders from lesson 18. `src/main/java` itself plays the role that the folder you ran `javac` from played before.

Every Maven project in the world has this shape, so you can open an unknown project and know where to look. Gradle and Spring Boot projects use it too.

---

## A minimal `pom.xml`, line by line

POM stands for **Project Object Model**. This is the `pom.xml` of this lesson's [`temperature-converter`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/temperature-converter/pom.xml), without its `<build>` section (shown later):

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.example</groupId>
    <artifactId>temperature-converter</artifactId>
    <version>1.0-SNAPSHOT</version>
    <packaging>jar</packaging>

    <properties>
        <maven.compiler.release>25</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>
</project>
```

| Line | Meaning |
|---|---|
| `<project xmlns=...>` | The root element. The namespace attributes only let editors validate and auto-complete the XML; they are copied from project to project. |
| `<modelVersion>4.0.0</modelVersion>` | The version of the POM format itself. It is `4.0.0` for every Maven 3 project; it has nothing to do with your project's version. |
| `<groupId>` | Who makes it: usually a reversed domain name, like a package name. |
| `<artifactId>` | What it is: the project's name. It becomes the jar's file name. |
| `<version>` | Which version. `1.0-SNAPSHOT` means "1.0, still in progress". |
| `<packaging>` | What to build: `jar` (the default, so this line is optional), `war` for old-style web apps, `pom` for parent projects. |
| `<maven.compiler.release>` | Passed to javac as `--release 25`: compile for Java 25 and check that only Java 25 APIs are used. |
| `<project.build.sourceEncoding>` | The encoding of the source and resource files. Spelling out UTF-8 makes the build the same on every machine, whatever its default encoding. |

### Coordinates: GAV

`groupId`, `artifactId` and `version` together are the project's **coordinates**, usually shortened to **GAV** and written with colons: `com.example:temperature-converter:1.0-SNAPSHOT`. Every library on Maven Central has such coordinates, and they are how a `pom.xml` asks for a library (lesson 28). The same three values name the jar and decide where it is stored:

```mermaid
flowchart TB
    G["groupId<br/>com.example"] --> GAV["com.example:temperature-converter:1.0-SNAPSHOT"]
    A["artifactId<br/>temperature-converter"] --> GAV
    V["version<br/>1.0-SNAPSHOT"] --> GAV
    GAV --> JAR["jar name:<br/>temperature-converter-1.0-SNAPSHOT.jar"]
    GAV --> REPO["repository path:<br/>com/example/temperature-converter/1.0-SNAPSHOT/"]
```

### SNAPSHOT versions

A version ending in `-SNAPSHOT` is a **work in progress**: the content of `1.0-SNAPSHOT` may change with every build. A version without it, like `1.0`, is a **release** and must never change once published. Maven treats them differently: it can look for a newer build of a snapshot dependency (by default at most once a day), but it downloads a release once and never checks it again. The usual cycle is to develop on `1.0-SNAPSHOT`, release `1.0`, then continue on `1.1-SNAPSHOT`.

### Why the properties matter

The properties are not decoration. In a scratch copy of a project with **only** `modelVersion` and the GAV (no `<properties>`), the compile step says `Compiling 1 source file with javac [debug target 1.8]` and prints warnings that `source value 8` and `target value 8` are obsolete. Without `maven.compiler.release`, maven-compiler-plugin 3.16.0 compiles for **Java 8**: `javap -v` on the class shows `major version: 52`, and a class with a record no longer compiles:

```text
[ERROR] .../src/main/java/com/example/bare/Bare.java:[4,5] records are not supported in -source 8
```

With the property, the same step says `[debug release 25]`.

### Pinning plugin versions

The real `pom.xml` files in this lesson also have a `<build>` section that names an exact version for each plugin Maven uses (`maven-compiler-plugin` 3.16.0, `maven-jar-plugin` 3.5.1, and so on), inside `<pluginManagement>`. Without it, the plugin versions come from the Maven installation: Maven 3.10.2 happens to pick the same versions, but a different Maven might pick others and build differently. Pinning keeps the build repeatable. Lesson 28 explains `<build>`, `<plugins>` and `<pluginManagement>` in full.

---

## Creating a project

### By hand

A Maven project is just folders and one XML file, so `mkdir -p src/main/java/com/example/...` and an editor are enough. All projects in this lesson were made this way.

### With an archetype

An **archetype** is a project template. `mvn archetype:generate` creates a new project from one; with `-DinteractiveMode=false` it asks no questions. Run in a scratch directory:

```bash
mvn archetype:generate \
    -DarchetypeGroupId=org.apache.maven.archetypes \
    -DarchetypeArtifactId=maven-archetype-quickstart \
    -DarchetypeVersion=1.5 \
    -DgroupId=com.example -DartifactId=hello-app \
    -DinteractiveMode=false
```

The run used maven-archetype-plugin 3.4.1 (the latest, since the command names no plugin version). It ends with `Project created from Archetype in dir: .../hello-app` and `BUILD SUCCESS` (plus three harmless warnings such as `[WARNING] Don't override file ...`). The generated files (`find hello-app -type f`):

```text
hello-app/.mvn/jvm.config
hello-app/.mvn/maven.config
hello-app/pom.xml
hello-app/src/main/java/com/example/App.java
hello-app/src/test/java/com/example/AppTest.java
```

`App.java` prints `Hello World!`, `AppTest.java` is a JUnit test that asserts `true`, and the two files in `.mvn/` are empty placeholders for Maven options. The template is dated: the run reports `junitVersion, Value: 5.11.0` and `javaCompilerVersion, Value: 17`, so its `pom.xml` sets `maven.compiler.release` to **17**, uses JUnit **5.11.0** and pins older plugins (maven-compiler-plugin 3.13.0, maven-jar-plugin 3.4.2). It builds and runs as generated (`Compiling 1 source file with javac [debug release 17]`, `Tests run: 1, Failures: 0`), but a real project would update those numbers first. The projects in this course use Java 25, JUnit 6 (lesson 29) and the current plugins.

---

## First commands

All commands run in the folder that contains `pom.xml`. In the outputs below, Maven's output is trimmed to the relevant lines (marked `...`), absolute paths are shortened to `.../`, and the `Total time` and `Finished at` lines vary from run to run.

### `mvn compile`

```text
$ mvn compile
[INFO] Scanning for projects...
...
[INFO] Building temperature-converter 1.0-SNAPSHOT
...
[INFO] --- resources:3.5.0:resources (default-resources) @ temperature-converter ---
[INFO] skip non existing resourceDirectory .../temperature-converter/src/main/resources
...
[INFO] --- compiler:3.16.0:compile (default-compile) @ temperature-converter ---
[INFO] Recompiling the module because of changed source code.
[INFO] Compiling 2 source files with javac [debug release 25] to target/classes
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  3.160 s
...
```

Each `--- plugin:version:goal ---` line is one step. Two ran: the resources plugin (nothing to copy, there is no `src/main/resources`) and the compiler plugin, which ran javac. The classes land in `target/classes`, in their package folders (`com/example/temperature/Converter.class` and `TemperatureApp.class`), exactly as `javac -d out` put them in `out/`.

Next to `classes/`, `target/` also holds `generated-sources/` (empty here) and `maven-status/`. That last one is the compiler plugin's bookkeeping: which sources it compiled and which classes it made. A second `mvn compile` with no changes uses it to skip javac and prints `Nothing to compile - all classes are up to date.`

`target/classes` is an ordinary classpath directory (lesson 25), so the program runs with plain `java`:

```text
$ java -cp target/classes com.example.temperature.TemperatureApp
  100.0 C =   212.0 F
   37.0 C =    98.6 F
  -40.0 F =   -40.0 C
  451.0 F =   232.8 C
```

### `mvn package`

`package` runs every step needed to produce the jar:

```text
$ mvn package
...
[INFO] --- resources:3.5.0:resources (default-resources) @ temperature-converter ---
...
[INFO] --- compiler:3.16.0:compile (default-compile) @ temperature-converter ---
[INFO] Nothing to compile - all classes are up to date.
...
[INFO] --- resources:3.5.0:testResources (default-testResources) @ temperature-converter ---
...
[INFO] --- compiler:3.16.0:testCompile (default-testCompile) @ temperature-converter ---
[INFO] No sources to compile
...
[INFO] --- surefire:3.6.1:test (default-test) @ temperature-converter ---
[INFO] No tests to run.
...
[INFO] --- jar:3.5.1:jar (default-jar) @ temperature-converter ---
[INFO] Building jar: .../temperature-converter/target/temperature-converter-1.0-SNAPSHOT.jar
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
```

```mermaid
flowchart LR
    R["resources<br/>copy main resources"] --> C["compile<br/>javac main code"]
    C --> TR["testResources<br/>copy test resources"]
    TR --> TC["testCompile<br/>javac test code"]
    TC --> T["test<br/>run the tests"]
    T --> J["jar<br/>zip target/classes"]
    J --> OUT["target/...-1.0-SNAPSHOT.jar"]
```

Asking for `package` also runs everything before it: you cannot get a jar without compiling and testing first. These steps are **phases** of Maven's build **lifecycle**; lesson 28 lists them all and shows which plugin runs in each.

`jar --list --file target/temperature-converter-1.0-SNAPSHOT.jar` shows the two classes, `META-INF/MANIFEST.MF`, and a copy of the project's `pom.xml` and a `pom.properties` file under `META-INF/maven/com.example/temperature-converter/`.

### Running the jar: `-cp` and `java -jar`

`java -cp target/temperature-converter-1.0-SNAPSHOT.jar com.example.temperature.TemperatureApp` always works: the jar is a classpath entry and the main class is named on the command line. For `java -jar`, the manifest needs a `Main-Class` line ([lesson 26](26-packaging-with-jar.md#executable-jars-main-class-and-java--jar)). Maven writes the manifest, so the main class is configured on the **maven-jar-plugin** in the `<build>` section:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-jar-plugin</artifactId>
    <version>3.5.1</version>
    <configuration>
        <archive>
            <manifest>
                <mainClass>com.example.temperature.TemperatureApp</mainClass>
            </manifest>
        </archive>
    </configuration>
</plugin>
```

The resulting `META-INF/MANIFEST.MF` (read with `unzip -p target/temperature-converter-1.0-SNAPSHOT.jar META-INF/MANIFEST.MF`):

```text
Manifest-Version: 1.0
Created-By: Maven JAR Plugin 3.5.1
Java-Version: 25
Build-Jdk-Spec: 25
Main-Class: com.example.temperature.TemperatureApp
```

This works only because the jar needs nothing but the JDK. A jar that uses libraries also needs them on the classpath at run time; lesson 28 deals with that.

### `mvn clean`

`clean` deletes `target/`:

```text
$ mvn clean
...
[INFO] --- clean:3.5.0:clean (default-clean) @ temperature-converter ---
[INFO] Deleting .../temperature-converter/target
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
```

Goals can be combined, and run in order: `mvn clean package` throws away the old output and builds from scratch. It is the safe choice when something looks stale ([Exercise 6](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/ex6-clean-vs-not/) shows a case where it matters).

### `BUILD FAILURE`

When a step fails, Maven stops and prints `BUILD FAILURE`. A scratch copy of [Exercise 5](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/ex5-compile-failure/) with `double total` changed to `int total`:

```text
$ mvn compile
...
[INFO] --- compiler:3.16.0:compile (default-compile) @ ex5-compile-failure ---
[INFO] Recompiling the module because of changed source code.
[INFO] Compiling 1 source file with javac [debug release 25] to target/classes
[INFO] -------------------------------------------------------------
[ERROR] COMPILATION ERROR :
[INFO] -------------------------------------------------------------
[ERROR] .../src/main/java/com/example/failure/Invoice.java:[17,31] incompatible types: possible lossy conversion from double to int
[INFO] 1 error
...
[ERROR] BUILD FAILURE
...
[ERROR] Failed to execute goal org.apache.maven.plugins:maven-compiler-plugin:3.16.0:compile (default-compile) on project ex5-compile-failure: Compilation failure
[ERROR] .../src/main/java/com/example/failure/Invoice.java:[17,31] incompatible types: possible lossy conversion from double to int
[ERROR] -> [Help 1]
...
```

It is the same kind of javac message as in lesson 2; Maven adds the position as `[line,column]`. The exit code is `1`, so scripts and CI servers see the failure. `mvn package` would stop at the same place, so no jar is built from broken code.

---

## Where the plugins come from: `~/.m2/repository`

Maven itself is small. Compiling, copying, testing and jarring are all done by **plugins**, which are jars downloaded on demand, together with the jars they need. They are stored in the **local repository**, `~/.m2/repository` in your home folder, and every project on the machine shares it.

```mermaid
flowchart LR
    MVN["mvn compile<br/>needs maven-compiler-plugin 3.16.0"] --> LOCAL{"in ~/.m2/repository?"}
    LOCAL -- "yes" --> USE["use it<br/>(no network)"]
    LOCAL -- "no" --> CENTRAL["download from Maven Central<br/>repo.maven.apache.org"]
    CENTRAL --> SAVE["save in ~/.m2/repository"]
    SAVE --> USE
```

The very first build on a machine downloads a lot. The same `mvn compile`, run with `-B` (batch mode: no progress bars) against an empty scratch repository (`-Dmaven.repo.local=/tmp/l27-maven/m2`):

```text
[INFO] Downloading from central: https://repo.maven.apache.org/maven2/org/apache/maven/plugins/maven-resources-plugin/3.5.0/maven-resources-plugin-3.5.0.pom
[INFO] Downloaded from central: https://repo.maven.apache.org/maven2/org/apache/maven/plugins/maven-resources-plugin/3.5.0/maven-resources-plugin-3.5.0.pom (7.7 kB at 35 kB/s)
...
[INFO] Downloaded from central: https://repo.maven.apache.org/maven2/org/apache/maven/plugins/maven-compiler-plugin/3.16.0/maven-compiler-plugin-3.16.0.jar (98 kB at 181 kB/s)
...
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  17.169 s
```

That run downloaded 83 files (21 jars, the rest `.pom` descriptions, 5.8 MB) just for two plugins, and took about 17 seconds instead of about 3. Later builds find everything locally. The folders follow the coordinates, with dots in the `groupId` turned into folders: `~/.m2/repository/org/apache/maven/plugins/maven-compiler-plugin/3.16.0/` holds `maven-compiler-plugin-3.16.0.jar` and its `.pom`, plus checksum files (`.sha1`, `.md5`) and Maven's own bookkeeping.

Libraries your code uses (lesson 28) arrive the same way and live in the same place. Deleting `~/.m2/repository` only costs time: Maven downloads again whatever it needs.

---

## Useful command-line options

`mvn -v` prints the Maven version (`Apache Maven 3.10.2`), its install folder, the JDK it runs on (`Java version: 25.0.5.1, vendor: Eclipse Adoptium`), the default locale and the OS.

| Option | Effect |
|---|---|
| `-q` (quiet) | Only warnings and errors. A successful `mvn -q package` prints nothing at all. |
| `-X` (debug) | Everything, including each plugin's settings. `mvn -X clean compile` on the example printed 528 lines. |
| `-B` (batch) | No progress bars or colours; meant for scripts and CI logs. |

`-X` is how to see what Maven really passed to javac. Among those 528 lines (paths shortened):

```text
[DEBUG] Command line options:
[DEBUG] -d .../target/classes -classpath .../target/classes: -sourcepath .../src/main/java: -s .../target/generated-sources/annotations -g --release 25 -encoding UTF-8 -XDuseUnsharedTable=true
```

It is the same `javac -d ... -cp ...` from lesson 25, with `--release 25` coming straight from the `maven.compiler.release` property.

**The Maven wrapper.** Many projects ship a small script, `mvnw` (`mvnw.cmd` on Windows), plus a `.mvn/wrapper/maven-wrapper.properties` file naming a Maven version. `./mvnw package` downloads that exact Maven on first use and then runs it, so a project builds without Maven installed and everyone uses the same version. Projects generated by Spring Initializr (lesson 32) include it.

---

## Full example

### [`temperature-converter`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/temperature-converter/)

Two classes in `com.example.temperature`: [`Converter.java`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/temperature-converter/src/main/java/com/example/temperature/Converter.java) holds the formulas, and [`TemperatureApp.java`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/temperature-converter/src/main/java/com/example/temperature/TemperatureApp.java) parses arguments like `100C` or `-40F`, with a few sample values when there are none. The [`pom.xml`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/temperature-converter/pom.xml) pins the plugin versions and sets `Main-Class` for `java -jar`. The output is formatted with `String.format(Locale.ROOT, ...)`, so the decimal separator is a `.` in every locale.

```text
$ cd code/part-2-ecosystem/27-maven-basics-and-project-layout/temperature-converter
$ mvn -q package
$ java -jar target/temperature-converter-1.0-SNAPSHOT.jar
  100.0 C =   212.0 F
   37.0 C =    98.6 F
  -40.0 F =   -40.0 C
  451.0 F =   232.8 C
$ java -jar target/temperature-converter-1.0-SNAPSHOT.jar 20C 0F 98.6f 25K abcC
   20.0 C =    68.0 F
    0.0 F =   -17.8 C
   98.6 F =    37.0 C
25K -> unknown unit 'K' (use C or F)
abcC -> not a number
$ mvn -q clean
```

`mvn -q package` printed nothing: quiet mode shows only problems. The jar ran without `-cp` or a class name thanks to the manifest, and `mvn -q clean` removed `target/` again.

---

## Exercises

Each exercise is its own small Maven project with its own `pom.xml` (same pinned plugins as the example). Every one is built and run from inside its folder, for example:

```bash
cd code/part-2-ecosystem/27-maven-basics-and-project-layout/ex1-minimal-pom
mvn -q compile
java -cp target/classes com.example.minimal.Hello
mvn -q clean
```

Absolute paths in the outputs are shortened to `.../`.

### 1. A first project: [`ex1-minimal-pom`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/ex1-minimal-pom/)

```text
$ mvn -q compile
$ java -cp target/classes com.example.minimal.Hello
Hello from a Maven build
classpath:   target/classes
loaded from: file:.../ex1-minimal-pom/target/classes/
Java:        25
```

One class, one `pom.xml` with coordinates, the two properties and the pinned plugins. The program confirms that Maven's output folder is just a classpath directory, like `out/` in lesson 25.

### 2. Resources: [`ex2-resources`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/ex2-resources/)

`src/main/resources/app.properties` is read with `getResourceAsStream("/app.properties")`, from the classpath instead of a file path. `mvn -q package` copies it unchanged to `target/classes/app.properties`, next to `com/`, and from there into the jar. Run once from the folder and once from the jar:

```text
$ java -cp target/classes com.example.resources.ResourceApp
found at: file:.../ex2-resources/target/classes/app.properties
app.name     = Resource Demo
app.greeting = Hello, 世界
max.items    = 3 (parsed as an int)
missing.txt  -> null
$ java -cp target/ex2-resources-1.0-SNAPSHOT.jar com.example.resources.ResourceApp
found at: jar:file:.../ex2-resources/target/ex2-resources-1.0-SNAPSHOT.jar!/app.properties
...                                     (the other four lines are the same)
```

The same code finds the file in both places, which a path like `src/main/resources/app.properties` would not: inside a jar it is not a file at all. A missing resource gives `null`, not an exception. The file is read with an explicit UTF-8 reader, so `世界` survives.

### 3. Several packages: [`ex3-multi-package`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/ex3-multi-package/)

Three classes in three packages: `com.example.library` (the app), `.model` (a `Book` record) and `.service` (a `Catalog`). After `mvn -q compile`:

```text
$ tree target/classes
target/classes
└── com
    └── example
        └── library
            ├── LibraryApp.class
            ├── model
            │   └── Book.class
            └── service
                └── Catalog.class
```

```text
$ java -cp target/classes com.example.library.LibraryApp
4 books in the catalog
published before 2005:
  1999  The Pragmatic Programmer (Andrew Hunt)
  2001  Effective Java (Joshua Bloch)
```

Maven compiles every `.java` file under `src/main/java`, with no file list. After touching only `Book.java`, `mvn compile` printed `Recompiling the module because of changed source code.` and `Compiling 3 source files`: the compiler plugin recompiles the whole module, not just the changed file.

### 4. An executable jar: [`ex4-executable-jar`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/ex4-executable-jar/)

```text
$ mvn -q package
$ java -jar target/ex4-executable-jar-1.0-SNAPSHOT.jar one "two words" 3
started from: .../ex4-executable-jar/target/ex4-executable-jar-1.0-SNAPSHOT.jar
classpath:    target/ex4-executable-jar-1.0-SNAPSHOT.jar
arguments:    [one, two words, 3]
```

With `java -jar`, the jar is the whole classpath and the manifest picks the class. A scratch copy without the `<configuration>` block builds a manifest with no `Main-Class` line:

```text
$ java -jar target/ex4-executable-jar-1.0-SNAPSHOT.jar
no main manifest attribute, in target/ex4-executable-jar-1.0-SNAPSHOT.jar
$ java -cp target/ex4-executable-jar-1.0-SNAPSHOT.jar com.example.launcher.Launcher x
started from: .../ex4-nomain/target/ex4-executable-jar-1.0-SNAPSHOT.jar
classpath:    target/ex4-executable-jar-1.0-SNAPSHOT.jar
arguments:    [x]
```

`java -jar` fails with exit code 1, while `-cp` plus a class name still works: the jar's content is fine, only the manifest entry is missing.

### 5. A compile failure: [`ex5-compile-failure`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/ex5-compile-failure/)

```text
$ java -cp target/classes com.example.failure.Invoice
3 x 19.99 = 59.97
```

The project in the repo builds; [`Invoice.java`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/ex5-compile-failure/src/main/java/com/example/failure/Invoice.java) keeps the broken line and Maven's real error in a comment. The full `BUILD FAILURE` output of the broken scratch copy is in the `BUILD FAILURE` section above; with `-q`, only the `[ERROR]` lines remain. `printf` with `%.2f` uses the default locale, which prints `59.97` on this machine (`en`); with `-Duser.language=de -Duser.country=DE` the same class prints `3 x 19,99 = 59,97`.

### 6. `mvn clean` vs not: [`ex6-clean-vs-not`](../../code/part-2-ecosystem/27-maven-basics-and-project-layout/ex6-clean-vs-not/)

`WhatIsInTarget` checks whether the class `Legacy` and the resource `old-notes.txt` are on the classpath. In the repo, both exist:

```text
class    com.example.stale.Legacy -> found
resource old-notes.txt -> found
```

A scratch copy is compiled, then `Legacy.java` and `old-notes.txt` are deleted from `src/`, and it is compiled again **without** `clean`:

```text
$ mvn compile
...
[INFO] Copying 0 resource from src/main/resources to target/classes
...
[INFO] Recompiling the module because of added or removed source files.
[INFO] Compiling 1 source file with javac [debug release 25] to target/classes
...
[INFO] BUILD SUCCESS
$ java -cp target/classes com.example.stale.WhatIsInTarget
class    com.example.stale.Legacy -> not found
resource old-notes.txt -> found
$ mvn -q clean compile
$ java -cp target/classes com.example.stale.WhatIsInTarget
class    com.example.stale.Legacy -> not found
resource old-notes.txt -> not found
```

The compiler plugin noticed the removed source and deleted `Legacy.class`, but the resources plugin only copies files and never deletes: the stale `old-notes.txt` stayed in `target/classes` (and would have gone into the jar) until `mvn clean` removed `target/`.

## Recap

- A build tool turns one project description into a repeatable build: compiling, copying resources, testing, packaging, and downloading libraries. Maven uses `pom.xml`; Gradle (lesson 31) is the main alternative.
- **Convention over configuration:** code in `src/main/java`, files that ship with it in `src/main/resources`, tests in `src/test/java`, and all output in `target/`, which is disposable and git-ignored.
- A minimal `pom.xml`: `modelVersion` 4.0.0, the **GAV** coordinates (`groupId`, `artifactId`, `version`), `packaging` (default `jar`), and the properties `maven.compiler.release` (without it, the build targets Java 8) and `project.build.sourceEncoding`. `-SNAPSHOT` marks a version still in progress.
- Projects can be created by hand or with `mvn archetype:generate`; the quickstart archetype generates Java 17 and JUnit 5.11 settings that need updating.
- `mvn compile` puts classes in `target/classes`; `mvn package` also runs the test steps and builds `target/<artifactId>-<version>.jar`; `mvn clean` deletes `target/`. `java -jar` needs `Main-Class`, set through the maven-jar-plugin's `<manifest>`.
- A failing step prints `BUILD FAILURE` with the javac message and position, and stops the build with exit code 1.
- Plugins and libraries are downloaded once from Maven Central into `~/.m2/repository` and shared by all projects. `mvnw` pins the Maven version itself.
- `mvn -v`, `-q`, `-X` and `-B` control what Maven prints. Next, lesson 28: dependencies, scopes, the full lifecycle and plugins.

---

<!-- nav -->
[← 26 — Packaging with `jar`](26-packaging-with-jar.md) · [📋 Roadmap](../ROADMAP.md) · [28 — `pom.xml`, dependencies & the Maven lifecycle →](28-pom-dependencies-and-lifecycle.md)
<!-- /nav -->
