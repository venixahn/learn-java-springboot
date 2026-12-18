# 31 — Gradle at a glance (vs Maven)

<!-- nav -->
[← 30 — Logging (SLF4J & Logback)](30-logging-with-slf4j-and-logback.md) · [📋 Roadmap](../ROADMAP.md) · [32 — How the web works (HTTP, REST, JSON, `curl`) →](../part-3-spring-boot/32-how-the-web-works.md)
<!-- /nav -->

> **Goal:** Read and run a small Gradle build, map every part of it to the `pom.xml` you already know, and see what Gradle does differently: a task graph instead of a fixed lifecycle, up-to-date checks, a build cache and a background daemon.

## What Gradle is

Gradle is the other big build tool for Java. It does Maven's jobs (lessons 27–28): it downloads dependencies from Maven Central, compiles, runs tests and packages jars, with the same `src/main/java` / `src/test/java` layout. The differences are in *how* a build is described and run:

| | Maven | Gradle |
|---|---|---|
| Build file | `pom.xml`, XML **data** | `build.gradle.kts` (Kotlin) or `build.gradle` (Groovy), **code** |
| What runs | a fixed **lifecycle** of phases; plugins bind goals to them | a **graph of tasks**, built from what each task depends on |
| Second run, nothing changed | the steps run again, tests included | unchanged tasks are skipped: `UP-TO-DATE` |
| Process | a new JVM for every `mvn` command | a long-lived background JVM, the **daemon** |
| Output folder | `target/` | `build/` |

A build script is a program, but a good one reads almost like a configuration file. Gradle has two script languages (**DSLs**): the **Kotlin DSL** (`build.gradle.kts`, used in this course) and the older **Groovy DSL** (`build.gradle`), still very common. Kotlin is statically typed, so IDEs can complete and check it, and `gradle init` creates Kotlin scripts by default. Groovy needs fewer quotes and parentheses (`implementation 'com.google.code.gson:gson:2.15.0'`), and many existing projects and online answers use it. [Exercise 6](#6-the-groovy-dsl-ex6-groovy-dslbuildgradle) builds a project with a Groovy script.

---

## One project, two build files

The lesson folder holds the same small app twice, once built by Maven and once by Gradle, with identical Java sources: an app that turns two `Tool` records into JSON with **Gson** (the one dependency) and back, plus one **JUnit 6** test class.

```text
code/part-2-ecosystem/31-gradle-at-a-glance/
├── maven-version/
│   ├── pom.xml
│   └── src/main/java/...  src/test/java/...
└── gradle-version/
    ├── settings.gradle.kts            the build's name (and sub-projects, if any)
    ├── build.gradle.kts               what to build and how
    ├── gradle.properties              Gradle settings for this build
    ├── gradlew  gradlew.bat           wrapper scripts (Linux/macOS, Windows)
    ├── gradle/wrapper/                wrapper jar and the Gradle version to use
    └── src/main/java/...  src/test/java/...
```

[`gradle-version/build.gradle.kts`](../../code/part-2-ecosystem/31-gradle-at-a-glance/gradle-version/build.gradle.kts), with the Maven equivalent in each comment:

```kotlin
plugins {
    application                     // adds the java plugin, plus `run` and distributions
}

group = "com.example"               // Maven: <groupId>
version = "1.0.0"                   // Maven: <version>

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)   // Maven: <maven.compiler.release>
    }
}

repositories {
    mavenCentral()                  // Maven uses Central by default; Gradle must be told
}

dependencies {
    implementation("com.google.code.gson:gson:2.15.0")                // Maven: compile scope
    testImplementation(platform("org.junit:junit-bom:6.1.3"))         // Maven: BOM import
    testImplementation("org.junit.jupiter:junit-jupiter")             // Maven: test scope
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")     // Surefire brings its own
}

application {
    mainClass = "com.example.buildtools.BuildToolsApp"
}

tasks.test {
    useJUnitPlatform()              // run tests with JUnit Platform (Jupiter)
}
```

The artifact name comes from [`settings.gradle.kts`](../../code/part-2-ecosystem/31-gradle-at-a-glance/gradle-version/settings.gradle.kts): `rootProject.name = "build-tools"`. The [`pom.xml`](../../code/part-2-ecosystem/31-gradle-at-a-glance/maven-version/pom.xml) says the same in 87 lines, many of them pinning plugin versions; Gradle's `java` plugin ships with Gradle, so pinning the Gradle version pins it too.

| `pom.xml` | `build.gradle.kts` / `settings.gradle.kts` |
|---|---|
| `<groupId>com.example</groupId>` | `group = "com.example"` |
| `<artifactId>build-tools</artifactId>` | `rootProject.name = "build-tools"` (settings file) |
| `<version>1.0.0</version>` | `version = "1.0.0"` |
| `<maven.compiler.release>25</...>` | `java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }` |
| packaging `jar` (the default) | `plugins { java }` |
| exec-maven-plugin, `mvn exec:java` | `plugins { application }`, `./gradlew run` |
| Central is built in | `repositories { mavenCentral() }` |
| `<dependency>` with `<scope>` | `implementation(...)`, `testImplementation(...)`, ... |
| `<dependencyManagement>` BOM import | `platform("org.junit:junit-bom:6.1.3")` |

A **toolchain** says "compile, test and run with a JDK 25". Gradle looks for one among the installed JDKs (here it finds the one it runs on) and compiles with that JDK's own `javac` (`-source 25 -target 25`), which gives the same result as Maven's `--release 25`. If none is installed the build fails, unless a toolchain resolver plugin is configured to download one (`gradle init` adds one called `foojay-resolver`; this lesson doesn't use it).

### Configurations instead of scopes

Gradle puts dependencies into **configurations**. Each decides which classpaths a dependency lands on:

| Gradle configuration | Compile classpath | Runtime classpath | Closest Maven scope |
|---|---|---|---|
| `implementation` | yes | yes | `compile` |
| `compileOnly` | yes | no | `provided` |
| `runtimeOnly` | no | yes | `runtime` |
| `testImplementation` | tests only | tests only | `test` |
| `testRuntimeOnly` | no | tests only | `test` (no exact match) |

```mermaid
flowchart LR
    IMPL["implementation"] --> CC["compileClasspath"]
    IMPL --> RC["runtimeClasspath"]
    CO["compileOnly"] --> CC
    RO["runtimeOnly"] --> RC
    CC --> TCC["testCompileClasspath"]
    RC --> TRC["testRuntimeClasspath"]
    TI["testImplementation"] --> TCC
    TI --> TRC
    TRO["testRuntimeOnly"] --> TRC
```

The test classpaths include the main ones. Libraries also use `api` (from the `java-library` plugin), which passes a dependency on to the library's users at compile time where `implementation` keeps it private. [Exercise 3](#3-configurations-ex3-configurations) puts one dependency in each main configuration.

`junit-platform-launcher` is declared because Gradle 9 doesn't add the JUnit Platform launcher by itself (Surefire does). Without it, `./gradlew test` fails with (scratch copy, trimmed): `Failed to load JUnit Platform.  Please ensure that all JUnit Platform dependencies are available on the test's runtime classpath, including the JUnit Platform launcher.`

---

## The wrapper: `./gradlew`

Gradle isn't installed on this machine, and it doesn't need to be. The **wrapper** is four small files committed with the project:

| File | Role |
|---|---|
| `gradlew`, `gradlew.bat` | start scripts for Linux/macOS and Windows |
| `gradle/wrapper/gradle-wrapper.jar` | a tiny program (about 50 KB) that downloads and starts the right Gradle |
| `gradle/wrapper/gradle-wrapper.properties` | which Gradle: `distributionUrl=...gradle-9.9.3-bin.zip`, plus its `distributionSha256Sum` |

Committing them **pins the Gradle version**: every developer and CI server builds with exactly 9.9.3, and nobody installs anything except a JDK. Every Gradle command in this lesson is `./gradlew ...` (`gradlew.bat ...` on Windows). The files were generated once with a downloaded Gradle (`gradle wrapper --gradle-version 9.9.3 --gradle-distribution-sha256-sum ...`); `./gradlew wrapper --gradle-version X` upgrades them later. Gradle 9.9.3 runs on JDK 25 (supported since Gradle 9.1). Maven has the same idea in the **Maven Wrapper** (`mvnw`), which Spring Initializr also generates.

```mermaid
flowchart LR
    CMD["./gradlew build"] --> PROPS["read gradle-wrapper.properties:<br/>which version?"]
    PROPS --> HAVE{"Gradle 9.9.3 already in<br/>~/.gradle/wrapper/dists?"}
    HAVE -- "no" --> DL["download the zip,<br/>check its SHA-256, unpack"]
    DL --> DAEMON
    HAVE -- "yes" --> DAEMON{"an idle daemon of<br/>this version running?"}
    DAEMON -- "no" --> START["start a new daemon"]
    DAEMON -- "yes" --> RUN["the daemon runs the build"]
    START --> RUN
```

### The first build

The very first `./gradlew build` downloads Gradle itself and starts a daemon, then runs the build:

```text
$ ./gradlew build
Fetching distribution.
Downloading https://services.gradle.org/distributions/gradle-9.9.3-bin.zip
............10%.............20%.............30%.............40%.............50%.............60%.............70%............80%.............90%.............100%
Starting a Gradle Daemon, 1 stopped Daemon could not be reused, use --status for details
Calculating task graph as no cached configuration is available for tasks: build
> Task :processTestResources NO-SOURCE
> Task :processResources NO-SOURCE
> Task :compileJava
> Task :classes
> Task :jar
...
> Task :test
> Task :check
> Task :build

BUILD SUCCESSFUL in 30s
7 actionable tasks: 7 executed
Configuration cache entry stored.
```

- Each `> Task` line is one task. `NO-SOURCE` means nothing to do (there is no `src/main/resources`). Test results aren't listed: by default Gradle prints only failing tests ([Exercise 5](#5-test-output-and-a-failing-test-ex5-testing)).
- "1 stopped Daemon" appears because one had just been stopped for this capture; on a fresh machine the line reads `Starting a Gradle Daemon (subsequent builds will be faster)`. The first run of a new Gradle version also prints a short "Welcome to Gradle 9.9.3!" once; `org.gradle.welcome=never` in `gradle.properties` turns it off. This lesson leaves it on.
- All output here was captured with output piped, which gives Gradle's **plain** console (the same as `--console=plain`). An interactive terminal shows a live progress area instead; the final lines are the same. Times vary, and so does the order of independent tasks, since Gradle runs them in parallel when it can. Longer outputs below are trimmed, marked with `...`.

### `~/.gradle`: Gradle's home

Everything Gradle downloads lives in **`~/.gradle`** (the *Gradle user home*), shared by all projects, like `~/.m2` for Maven:

| Path | Contents |
|---|---|
| `~/.gradle/wrapper/dists/` | Gradle versions downloaded by wrappers (9.9.3 is about 150 MB unpacked) |
| `~/.gradle/caches/modules-2/` | dependency jars and poms, e.g. `.../gson/2.15.0/<hash>/gson-2.15.0.jar` |
| `~/.gradle/caches/build-cache-1/` | the local build cache (below) |
| `~/.gradle/daemon/` | daemon logs and registry |

Gradle does **not** read `~/.m2/repository` (unless a build adds `mavenLocal()` to its repositories), so a library used by both tools is downloaded twice.

---

## Tasks and the task graph

Maven runs **phases** in a fixed order: `mvn package` means validate, compile, test, package, always in that sequence. Gradle has no fixed lifecycle. A build is a set of **tasks**, each declaring which tasks it needs; for `./gradlew build` Gradle works out the graph and runs each task in it once, in a valid order. The `java` and `application` plugins register these tasks:

```mermaid
flowchart LR
    CJ["compileJava"] --> CL["classes"]
    PR["processResources"] --> CL
    CL --> JAR["jar"]
    CL --> CTJ["compileTestJava"]
    CTJ --> TC["testClasses"]
    TC --> TEST["test"]
    JAR --> SS["startScripts"]
    JAR --> DZ["distZip, distTar"]
    SS --> DZ
    JAR --> ASM["assemble"]
    DZ --> ASM
    TEST --> CHK["check"]
    ASM --> BLD["build"]
    CHK --> BLD
```

Asking for `test` runs only the compile and test chain; asking for `jar` runs no tests. `./gradlew build --dry-run` (`-m`) lists the 14 tasks it would run, each marked `SKIPPED`, without running them. A task of your own takes a few lines, and `dependsOn` adds arrows ([Exercise 1](#1-tasks-and-dependson-ex1-tasks)).

---

## Incremental builds: `UP-TO-DATE`

Every task declares its **inputs** (for `compileJava`: the source files, the classpath, the compiler settings) and its **outputs** (the class files). After a task runs, Gradle stores a fingerprint of both. `build` again, with no changes:

```text
$ ./gradlew build
Reusing configuration cache.
...
> Task :compileJava UP-TO-DATE
> Task :classes UP-TO-DATE
...
> Task :test UP-TO-DATE
> Task :check UP-TO-DATE
> Task :build UP-TO-DATE

BUILD SUCCESSFUL in 1s
7 actionable tasks: 7 up-to-date
Configuration cache entry reused.
```

Nothing ran, not even the tests: their inputs (the compiled classes and the test classpath) hadn't changed, so their result couldn't have either. Maven's `mvn test` runs the tests again every time. `./gradlew test --rerun` forces one task, `--rerun-tasks` all of them.

```mermaid
flowchart TB
    T["task about to run"] --> FP["fingerprint its inputs:<br/>file contents, settings, classpath"]
    FP --> SAME{"same inputs as last run,<br/>outputs still there and unchanged?"}
    SAME -- "yes" --> UTD["skip: UP-TO-DATE"]
    SAME -- "no" --> CACHE{"build cache on, and it holds<br/>outputs for these inputs?"}
    CACHE -- "yes" --> FC["copy them in: FROM-CACHE"]
    CACHE -- "no" --> EXEC["run the task,<br/>store the new fingerprint"]
```

The fingerprints are **content hashes**, not timestamps: `touch`-ing a source file leaves `compileJava` `UP-TO-DATE`, while a real edit makes it run ([Exercise 2](#2-inputs-outputs-and-up-to-date-ex2-incremental)).

### The build cache: `FROM-CACHE`

`UP-TO-DATE` needs the old outputs still in `build/`. The **build cache** goes further: it stores task outputs, keyed by the inputs' fingerprint, in `~/.gradle/caches/build-cache-1/`. It is off by default; `--build-cache` (or `org.gradle.caching=true` in `gradle.properties`) turns it on. After one `./gradlew clean build --build-cache` has filled it, the same command again:

```text
$ ./gradlew clean build --build-cache
Reusing configuration cache.
> Task :clean
...
> Task :compileJava FROM-CACHE
> Task :classes UP-TO-DATE
> Task :jar
> Task :compileTestJava FROM-CACHE
> Task :testClasses UP-TO-DATE
> Task :test FROM-CACHE
...
BUILD SUCCESSFUL in 2s
8 actionable tasks: 5 executed, 3 from cache
Configuration cache entry reused.
```

`build/` had just been deleted, yet compiling and testing were restored from the cache. (`jar` and the distribution tasks aren't cacheable: packing files into an archive is about as fast as fetching it.) Teams can share a remote build cache, so a class compiled on the CI server isn't compiled again on every laptop.

---

## The daemon and the configuration cache

`./gradlew` itself is a small client. The build runs in the **daemon**, a background JVM that stays alive between builds (it stops itself after 3 idle hours). It keeps loaded classes, compiled build scripts and JIT-compiled code warm (lesson 25), which together with the up-to-date checks is why the second build took 1 s:

```text
$ ./gradlew --status
   PID STATUS   INFO
 19017 IDLE     9.9.3
...
$ ./gradlew --stop
Stopping Daemon(s)
1 Daemon stopped
```

Every Gradle build has three phases:

```mermaid
flowchart LR
    INIT["Step 1: initialization<br/>read settings.gradle.kts:<br/>which projects?"] --> CONF["Step 2: configuration<br/>run the build scripts,<br/>work out the task graph"]
    CONF --> EXE["Step 3: execution<br/>run the tasks that are<br/>not UP-TO-DATE"]
    CC["configuration cache"] -. "same command, same<br/>build files: no scripts run,<br/>skip step 2" .-> EXE
```

The **configuration cache** stores the finished task graph (the result of step 2). On a hit, Gradle runs no settings or build scripts at all and goes straight to execution. That is what `Calculating task graph ...` / `Configuration cache entry stored.` and `Reusing configuration cache.` / `Configuration cache entry reused.` report. It is switched on by one line in [`gradle.properties`](../../code/part-2-ecosystem/31-gradle-at-a-glance/gradle-version/gradle.properties), the same line `gradle init` writes in Gradle 9:

```properties
org.gradle.configuration-cache=true
```

Without it, each build ends with a hint, `Consider enabling configuration cache to speed up this build`. The cache asks one thing of build scripts: a task's action must not reach back into the script when it runs, which [Exercise 2](#2-inputs-outputs-and-up-to-date-ex2-incremental) runs into.

---

## Everyday commands

| Maven | Gradle | What it does |
|---|---|---|
| `mvn compile` | `./gradlew classes` | compile the main code |
| `mvn test` | `./gradlew test` | compile and run the tests |
| `mvn package` | `./gradlew assemble` (or `jar`) | build the jar (Gradle: without running tests) |
| `mvn verify` | `./gradlew build` | everything, tests included |
| `mvn clean` | `./gradlew clean` | delete `target/` / `build/` |
| `mvn compile exec:java` | `./gradlew run` | run the main class with the runtime classpath |
| `mvn dependency:tree` | `./gradlew dependencies` | print the dependency tree |
| `mvn install` | `./gradlew publishToMavenLocal` | copy to `~/.m2` (needs the `maven-publish` plugin) |
| `mvn -q ...` | `./gradlew -q ...` | quiet: only program output and errors |

`./gradlew run` depends on `classes`, not `jar` (it compiles first; `exec:java` is a goal and doesn't, hence `compile` in front of it), and runs the main class with the runtime classpath (its output is in the [full example](#full-example)). `./gradlew tasks` lists everything the applied plugins offer, in groups such as "Application tasks" (`run`), "Build tasks" (`assemble`, `build`, `clean`, `jar`, ...), "Distribution tasks" (`installDist`, `distZip`, ...), "Help tasks" (`dependencies`, `tasks`, ...) and "Verification tasks" (`check`, `test`).

### `dependencies`

Each configuration has its own tree; this is the one the program runs with:

```text
$ ./gradlew dependencies --configuration runtimeClasspath
...
runtimeClasspath - Runtime classpath of source set 'main'.
\--- com.google.code.gson:gson:2.15.0
     \--- com.google.errorprone:error_prone_annotations:2.50.0
...
```

Maven prints all scopes in one tree, with the scope at the end of each line:

```text
$ mvn org.apache.maven.plugins:maven-dependency-plugin:3.11.0:tree
...
[INFO] com.example:build-tools:jar:1.0.0
[INFO] +- com.google.code.gson:gson:jar:2.15.0:compile
[INFO] |  \- com.google.errorprone:error_prone_annotations:jar:2.50.0:compile
[INFO] \- org.junit.jupiter:junit-jupiter:jar:6.1.3:test
[INFO]    +- org.junit.jupiter:junit-jupiter-api:jar:6.1.3:test
...
[INFO]    |  +- org.apiguardian:apiguardian-api:jar:1.1.2:test
[INFO]    |  \- org.jspecify:jspecify:jar:1.0.0:test
...
```

The two tools can resolve the same library slightly differently. JUnit also publishes **Gradle Module Metadata** (a `.module` file next to the `.pom`) that marks `apiguardian-api` and `jspecify` as compile-time only. Gradle reads it and leaves both off `testRuntimeClasspath`; Maven reads only the pom, where they are ordinary compile dependencies.

---

## The output folder: `build/` vs `target/`

| Maven `target/` | Gradle `build/` |
|---|---|
| `classes/` | `classes/java/main/` |
| `test-classes/` | `classes/java/test/` |
| `build-tools-1.0.0.jar` | `libs/build-tools-1.0.0.jar` |
| `surefire-reports/` (txt, xml) | `test-results/test/` (xml) and `reports/tests/test/index.html` |
| (none) | `distributions/build-tools-1.0.0.zip` and `.tar` (application plugin) |

Jars always go to `build/libs/`, named `<project name>-<version>.jar`. Gradle also keeps per-project state (configuration cache, file hashes) in a `.gradle/` folder next to the build files. `build/` and `.gradle/` are git-ignored, like `target/`.

---

## When to choose which

- **Maven** is the long-standing default in enterprise Java and in most Spring tutorials and books. Its XML is verbose but rigid, so Maven projects all look alike.
- **Gradle** is what Android Studio builds with, and common in large multi-module builds (Spring Boot's own source code is built with Gradle), where up-to-date checks and the build cache save a lot of time. The freedom of a script also means two Gradle builds can look very different.
- **Spring Initializr** offers both: "Gradle - Groovy", "Gradle - Kotlin" and "Maven". Part 3 of this course uses Maven from lesson 33 on; everything above maps across to a Gradle project.

---

## Full example

### [`maven-version/`](../../code/part-2-ecosystem/31-gradle-at-a-glance/maven-version/) and [`gradle-version/`](../../code/part-2-ecosystem/31-gradle-at-a-glance/gradle-version/)

[`BuildToolsApp.java`](../../code/part-2-ecosystem/31-gradle-at-a-glance/gradle-version/src/main/java/com/example/buildtools/BuildToolsApp.java) serializes two `Tool` records with [`ToolJson`](../../code/part-2-ecosystem/31-gradle-at-a-glance/gradle-version/src/main/java/com/example/buildtools/ToolJson.java) (Gson), parses the JSON back, compares, and reports which jar Gson was loaded from (lesson 25's code source). [`ToolJsonTest`](../../code/part-2-ecosystem/31-gradle-at-a-glance/gradle-version/src/test/java/com/example/buildtools/ToolJsonTest.java) checks the JSON text and the round trip. Both builds compile for Java 25, pass the two tests, and run the program the same way:

```text
$ cd code/part-2-ecosystem/31-gradle-at-a-glance/maven-version
$ mvn -q compile exec:java
JSON:  [{"name":"Maven","buildFile":"pom.xml","outputDir":"target"},{"name":"Gradle","buildFile":"build.gradle.kts","outputDir":"build"}]
back:  Tool[name=Gradle, buildFile=build.gradle.kts, outputDir=build]
equal: true
Java 25, Gson from gson-2.15.0.jar

$ cd ../gradle-version
$ ./gradlew -q run
JSON:  [{"name":"Maven","buildFile":"pom.xml","outputDir":"target"},{"name":"Gradle","buildFile":"build.gradle.kts","outputDir":"build"}]
back:  Tool[name=Gradle, buildFile=build.gradle.kts, outputDir=build]
equal: true
Java 25, Gson from gson-2.15.0.jar
```

Same sources, same dependency, same output. Only the jar's location differs: `~/.m2/repository/...` for Maven, `~/.gradle/caches/modules-2/...` for Gradle.

---

## Exercises

The exercises are six small Gradle projects that share **one wrapper**: the lesson folder itself is a **multi-project build**. Its [`settings.gradle.kts`](../../code/part-2-ecosystem/31-gradle-at-a-glance/settings.gradle.kts) includes `ex1-tasks` … `ex6-groovy-dsl` and declares `mavenCentral()` once for all of them, so each exercise has only its own build file and sources. `maven-version/` and `gradle-version/` are not included: each has its own settings file, which makes it a separate build. A task in a sub-project is addressed by its **path**, `:<project>:<task>`:

```bash
cd code/part-2-ecosystem/31-gradle-at-a-glance
./gradlew projects                     # lists the six exercise projects
./gradlew :ex1-tasks:greet             # ...and so on for each exercise
./gradlew build                        # builds every exercise
```

Times, absolute paths (shortened to `.../`) and the order of independent tasks vary between runs.

### 1. Tasks and `dependsOn`: [`ex1-tasks`](../../code/part-2-ecosystem/31-gradle-at-a-glance/ex1-tasks/build.gradle.kts)

```text
$ ./gradlew :ex1-tasks:greet
Calculating task graph as no cached configuration is available for tasks: :ex1-tasks:greet

> Task :ex1-tasks:prepare
prepare: runs first

> Task :ex1-tasks:compileNotes
compileNotes: needs prepare

> Task :ex1-tasks:greet
greet: hello from a task

BUILD SUCCESSFUL in 2s
...
```

`greet` depends on `prepare` and `compileNotes`, and `compileNotes` depends on `prepare` too; in the graph `prepare` is one node, so it runs once. Code in `doLast { }` runs when the task executes, and `group`/`description` put `greet` into the `tasks` listing under "Lesson tasks".

### 2. Inputs, outputs and `UP-TO-DATE`: [`ex2-incremental`](../../code/part-2-ecosystem/31-gradle-at-a-glance/ex2-incremental/build.gradle.kts)

```text
$ ./gradlew :ex2-incremental:writeMessage
Calculating task graph as no cached configuration is available for tasks: :ex2-incremental:writeMessage

> Task :ex2-incremental:writeMessage
wrote message.txt: HELLO
...
$ ./gradlew :ex2-incremental:writeMessage
Reusing configuration cache.
> Task :ex2-incremental:writeMessage UP-TO-DATE
...
$ ./gradlew :ex2-incremental:writeMessage -Pmessage=bye
Reusing configuration cache.

> Task :ex2-incremental:writeMessage
wrote message.txt: BYE
...
$ touch ex2-incremental/src/main/java/com/example/incremental/Counter.java
$ ./gradlew :ex2-incremental:compileJava
Reusing configuration cache.
> Task :ex2-incremental:compileJava UP-TO-DATE
...
```

The task declares the `message` property as input and `build/message.txt` as output, so it reruns only when `-Pmessage` changes the input. `touch` changes the timestamp but not the content, so `compileJava` stays `UP-TO-DATE`; with a comment line added to `Counter.java` (removed again afterwards), `--info` gives the reason it reran: `Input property 'stableSources' file .../Counter.java has changed.` A first version of the script read a script-level `val` inside `doLast`, and the configuration cache refused it: `cannot serialize Gradle script object references as these are not supported with the configuration cache.` Declaring the `val` inside the task's configuration block fixed it.

### 3. Configurations: [`ex3-configurations`](../../code/part-2-ecosystem/31-gradle-at-a-glance/ex3-configurations/build.gradle.kts)

```text
$ ./gradlew -q :ex3-configurations:run
GRADLE / NOTHING
[main] INFO com.example.configurations.ConfigurationsApp - logged through slf4j-api; slf4j-simple prints it
jars on the run-time classpath:
  commons-lang3-3.22.0.jar
  slf4j-simple-2.0.20.jar
  slf4j-api-2.0.20.jar

$ ./gradlew -q :ex3-configurations:dependencies --configuration compileClasspath
...
compileClasspath - Compile classpath for source set 'main'.
+--- org.jspecify:jspecify:1.0.0
+--- org.apache.commons:commons-lang3:3.22.0
\--- org.slf4j:slf4j-api:2.0.20
...
```

`commons-lang3` and `slf4j-api` are `implementation`, so they are on both classpaths. `jspecify` (`compileOnly`, for the `@Nullable` annotation) is needed to compile but absent at run time; `slf4j-simple` (`runtimeOnly`) is the opposite: the code never names it, yet it prints the log line (lesson 30 covers SLF4J with Logback). A `simplelogger.properties` resource sends that line to standard output so it doesn't interleave with `System.out`.

### 4. `run --args` and `installDist`: [`ex4-application`](../../code/part-2-ecosystem/31-gradle-at-a-glance/ex4-application/build.gradle.kts)

```text
$ ./gradlew -q :ex4-application:run --args="ada grace"
Hi, Ada and grace!
args: [ada, grace]

$ ./gradlew -q :ex4-application:installDist
$ find ex4-application/build/install -type f | sort
ex4-application/build/install/greeter/bin/greeter
ex4-application/build/install/greeter/bin/greeter.bat
ex4-application/build/install/greeter/lib/commons-lang3-3.22.0.jar
ex4-application/build/install/greeter/lib/ex4-application.jar
$ ex4-application/build/install/greeter/bin/greeter linus
Hi, Linus!
args: [linus]
$ JAVA_OPTS=-Dgreeting=Hey ex4-application/build/install/greeter/bin/greeter
Hey, Nobody!
args: []
```

`installDist` lays out a runnable app: `lib/` with the project jar and its dependencies, and `bin/` scripts that build the classpath from them. `applicationDefaultJvmArgs` bakes `-Dgreeting=Hi` into the script, and `JAVA_OPTS` overrides it. The jar has no version in its name because this project sets none, and `StringUtils.capitalize` changes only the first letter.

### 5. Test output and a failing test: [`ex5-testing`](../../code/part-2-ecosystem/31-gradle-at-a-glance/ex5-testing/build.gradle.kts)

```text
$ ./gradlew :ex5-testing:test -PbreakTest
...
> Task :ex5-testing:test FAILED

PriceCalculatorTest > notWrittenYet() SKIPPED

PriceCalculatorTest > rejectsMoreThanHundredPercent() PASSED

PriceCalculatorTest > tenPercentOff() FAILED
    org.opentest4j.AssertionFailedError: expected: <1000> but was: <900>
        at app//org.junit.jupiter.api.Assertions.assertEquals(Assertions.java:673)
        at app//com.example.testing.PriceCalculatorTest.tenPercentOff(PriceCalculatorTest.java:15)

3 tests completed, 1 failed, 1 skipped

FAILURE: Build failed with an exception.
...
> There were failing tests. See the report at: file:///.../ex5-testing/build/reports/tests/test/index.html
...
BUILD FAILED in 3s
```

`testLogging { events(...) }` lists passed and skipped tests too, and `exceptionFormat = FULL` adds the assertion message. `-PbreakTest` sets a Gradle property, which the build passes to the test JVM as the system property `breakTest`; it makes one expectation wrong on purpose; without it, all three lines read `SKIPPED`, `PASSED`, `PASSED` and the build succeeds. A failed test fails the `test` task and therefore `build`.

### 6. The Groovy DSL: [`ex6-groovy-dsl/build.gradle`](../../code/part-2-ecosystem/31-gradle-at-a-glance/ex6-groovy-dsl/build.gradle)

```text
$ ./gradlew -q :ex6-groovy-dsl:hello :ex6-groovy-dsl:run
hello from a Groovy DSL task
{"groovy":"build.gradle","kotlin":"build.gradle.kts"}
```

The build file is named `build.gradle`, so Gradle reads it as Groovy: `id 'application'` and `implementation 'group:name:version'`, with single quotes and no parentheses. It sits in the same multi-project build as five Kotlin scripts, and two tasks on one command line run in one build.

## Recap

- Gradle does Maven's jobs with the same project layout and Maven Central, but the build is **code**: `build.gradle.kts` (Kotlin DSL, used here) or `build.gradle` (Groovy DSL), plus `settings.gradle.kts` for the name and sub-projects.
- Mapping: `<groupId>`/`<version>` → `group`/`version`, `<artifactId>` → `rootProject.name`, release 25 → a Java **toolchain**, packaging `jar` → `plugins { java }`, exec plugin → `plugins { application }` and `run`.
- Scopes become **configurations**: `implementation` (compile), `compileOnly` (provided), `runtimeOnly` (runtime), `testImplementation`/`testRuntimeOnly` (test). `dependencies --configuration runtimeClasspath` shows one classpath's tree. Gradle 9 needs `junit-platform-launcher` declared.
- Instead of a fixed lifecycle, Gradle runs a **task graph** (`compileJava → classes → jar → assemble → build`, `test → check → build`); `dependsOn` adds edges for your own tasks.
- Tasks with unchanged inputs and outputs are skipped (**`UP-TO-DATE`**, based on content hashes); the **build cache** (`--build-cache`) restores outputs even after `clean` (**`FROM-CACHE`**).
- The **daemon** keeps a warm JVM between builds (`--status`, `--stop`); the **configuration cache** (`org.gradle.configuration-cache=true`, as `gradle init` writes) skips re-running the build scripts.
- The **wrapper** (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) is committed to pin the Gradle version (9.9.3 here); `./gradlew` downloads it into `~/.gradle`, where dependencies and caches live too.
- Output goes to `build/` (jars in `build/libs/`), not `target/`. Maven is the usual choice in enterprise and Spring tutorials, Gradle in Android and large builds; Spring Initializr offers both, and Part 3 uses Maven.

---

<!-- nav -->
[← 30 — Logging (SLF4J & Logback)](30-logging-with-slf4j-and-logback.md) · [📋 Roadmap](../ROADMAP.md) · [32 — How the web works (HTTP, REST, JSON, `curl`) →](../part-3-spring-boot/32-how-the-web-works.md)
<!-- /nav -->
