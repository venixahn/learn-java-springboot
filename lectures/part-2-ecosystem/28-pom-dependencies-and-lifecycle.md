# 28 — `pom.xml`, dependencies & the Maven lifecycle

<!-- nav -->
[← 27 — Why build tools? Maven basics & project layout](27-maven-basics-and-project-layout.md) · [📋 Roadmap](../ROADMAP.md) · [29 — Unit testing with JUnit →](29-unit-testing-with-junit.md)
<!-- /nav -->

> **Goal:** Add libraries to a Maven project and read the dependency tree it produces, control what lands on which classpath (transitive dependencies, conflicts, exclusions, scopes), and understand what `mvn package` actually runs: lifecycle phases, plugin goals, and the plugins that build a runnable fat jar.

[Lesson 27](27-maven-basics-and-project-layout.md) built a project with no dependencies. Real projects use libraries, and managing them is the main reason Maven exists. All Maven output below is real but **trimmed** to the relevant lines: blank `[INFO]` lines and routine detail lines are dropped, and `...` marks where a block was cut. Absolute paths inside the repo are shortened to `.../`, and the home directory is shown as `~`. Timings vary.

## Adding a dependency

A dependency is named by the same three coordinates as your own project (GAV: `groupId`, `artifactId`, `version`). The full example, [`quote-app`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/quote-app/pom.xml), uses Google's JSON library, Gson:

```xml
<properties>
  ...
  <gson.version>2.15.0</gson.version>
</properties>

<dependencies>
  <dependency>
    <groupId>com.google.code.gson</groupId>
    <artifactId>gson</artifactId>
    <version>${gson.version}</version>
  </dependency>
</dependencies>
```

`${gson.version}` refers to a property, so the version is written once, at the top, where it is easy to find and change.

### Finding a library's coordinates

Adding a library takes no special command. The GAV is looked up and the `<dependency>` block is written into the pom by hand:

1. **Search Maven Central** at <https://central.sonatype.com>. Each library's page lists its versions and shows a ready-made `<dependency>` snippet (and the Gradle equivalent, lesson 31).
2. **Paste the snippet** into `<dependencies>`. Moving the version into `<properties>`, as above, is optional.
3. **Build.** The next `mvn compile` or `mvn package` sees the new entry and downloads whatever is missing (next section). IDEs do the same when they reload the pom.

Readers who know Node.js will look for an equivalent of `npm install <package>`, a command that edits `package.json` and downloads in one step. Maven has none. The rest maps closely:

| npm | Maven |
|---|---|
| `package.json` | `pom.xml` |
| `npm install <package>` | write the `<dependency>` into the pom |
| `npm install` (fetch everything listed) | nothing to run: every build downloads what is missing |
| `node_modules/` in each project | `~/.m2/repository/`, shared by every project on the machine |
| `devDependencies` | `<scope>test</scope>` (scopes, below) |
| `npm ls` | `mvn dependency:tree` (below) |
| `package-lock.json` | no lock file: the pom names exact versions, and conflicts are settled by a fixed rule (nearest wins, below) |

The name `mvn install` is a trap: it does **not** fetch dependencies. It builds your own project and copies its jar into `~/.m2`, so that other projects on the same machine can depend on it (the `mvn install` section below).

### Where it comes from

The first build that needs Gson downloads `gson-2.15.0.pom` and then `gson-2.15.0.jar` from **Maven Central** (the same `Downloading from central` lines [lesson 27](27-maven-basics-and-project-layout.md#where-the-plugins-come-from-m2repository) showed for plugins). The pom comes first: Maven has to read Gson's own dependencies before it knows what else to download. Both files are stored in `~/.m2/repository/com/google/code/gson/gson/2.15.0/`, and every later build, in every project on the machine, reuses them.

```mermaid
flowchart LR
    POM["pom.xml declares<br/>gson 2.15.0"] --> LOCAL{"in ~/.m2/repository?"}
    LOCAL -- "yes" --> CPATH["add the jar to the<br/>classpath"]
    LOCAL -- "no" --> CENTRAL["download pom and jar<br/>from Maven Central"]
    CENTRAL --> STORE["store under<br/>com/google/code/gson/gson/2.15.0/"]
    STORE --> CPATH
    CPATH --> JAVAC["javac -classpath ...<br/>compiles your code"]
```

Lesson 25 built classpaths by hand with `-cp`. Maven builds one for every step from the dependency list. The dependency plugin can print it:

```text
$ mvn dependency:build-classpath
...
[INFO] Dependencies classpath:
~/.m2/repository/com/google/code/gson/gson/2.15.0/gson-2.15.0.jar:~/.m2/repository/com/google/errorprone/error_prone_annotations/2.50.0/error_prone_annotations-2.50.0.jar
```

Two jars, although the pom names only one. The second one is a **transitive** dependency.

---

## Transitive dependencies and `dependency:tree`

A library has its own pom with its own `<dependencies>`, and Maven follows them: if you need Gson and Gson needs `error_prone_annotations`, you get both. `mvn dependency:tree` shows the whole graph:

```text
$ mvn dependency:tree
...
[INFO] --- dependency:3.11.0:tree (default-cli) @ quote-app ---
[INFO] com.example:quote-app:jar:1.0
[INFO] \- com.google.code.gson:gson:jar:2.15.0:compile
[INFO]    \- com.google.errorprone:error_prone_annotations:jar:2.50.0:compile
```

Each line is `groupId:artifactId:type:version:scope`. Indentation is depth: gson is a **direct** dependency (depth 1), and the annotations jar is transitive (depth 2).

Transitive jars are on your compile classpath too, so your code *can* import them without declaring them. [Exercise 1](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex1-transitive/) does that on purpose: it declares only `commons-text`, but also uses `StringUtils` from `commons-lang3`, which arrives through `commons-text`. It compiles and runs, but `mvn dependency:analyze` flags it:

```text
$ mvn dependency:analyze
...
[WARNING] Used undeclared dependencies found:
[WARNING]    org.apache.commons:commons-lang3:jar:3.20.0:compile
```

The risk: if a future `commons-text` stops depending on `commons-lang3`, your code stops compiling. Declare what you import.

---

## Version conflicts: nearest wins

Two paths through the graph can ask for different versions of the same library. The classpath can only hold one, so Maven picks. [Exercise 2](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex2-nearest-wins/pom.xml) declares `commons-text` 1.15.0 (which wants `commons-lang3` 3.20.0) *and* `commons-lang3` 3.22.0 directly. With `-Dverbose`, the tree also shows the losers:

```text
$ mvn dependency:tree -Dverbose
...
[INFO] com.example:ex2-nearest-wins:jar:1.0
[INFO] +- org.apache.commons:commons-text:jar:1.15.0:compile
[INFO] |  \- (org.apache.commons:commons-lang3:jar:3.20.0:compile - omitted for conflict with 3.22.0)
[INFO] \- org.apache.commons:commons-lang3:jar:3.22.0:compile
```

```mermaid
flowchart TB
    APP["ex2-nearest-wins"] --> TEXT["commons-text 1.15.0<br/>depth 1"]
    APP --> L22["commons-lang3 3.22.0<br/>depth 1: wins"]
    TEXT --> L20["commons-lang3 3.20.0<br/>depth 2: omitted"]
```

Maven's rule is **nearest wins**: the version closest to your project in the tree is used. If two candidates are at the same depth, the one declared **first** in the pom wins (commons-text 1.15.0 and commons-compress 1.27.1 declared in that order give commons-lang3 3.20.0; in the opposite order, the older 3.16.0). Note what the rule is *not*: Maven does not pick the highest version. Had the direct declaration been 3.10.0, `commons-text` would have run against that older version, and calling a method it doesn't have would throw `NoSuchMethodError` at run time, not at compile time. The tree is where to look when that happens. A cleaner way to pin a version is `<dependencyManagement>`, below.

---

## Excluding a transitive dependency

`<exclusions>` cuts one branch out of the graph. The `error_prone_annotations` jar holds annotations used while Gson was compiled; Gson doesn't need them at run time. [Exercise 3](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex3-exclusions/pom.xml) drops it:

```xml
<dependency>
  <groupId>com.google.code.gson</groupId>
  <artifactId>gson</artifactId>
  ...
  <exclusions>
    <exclusion>
      <groupId>com.google.errorprone</groupId>
      <artifactId>error_prone_annotations</artifactId>
    </exclusion>
  </exclusions>
</dependency>
```

```text
$ mvn dependency:tree
...
[INFO] com.example:ex3-exclusions:jar:1.0
[INFO] \- com.google.code.gson:gson:jar:2.15.0:compile
```

An exclusion has no version: it removes that artifact from under this one dependency, whatever version was asked for. Typical uses are dropping something unneeded, or removing a library that clashes with another one you provide yourself. Excluding something the library really calls compiles fine and then fails at run time with `NoClassDefFoundError`.

---

## Scopes

A dependency's `<scope>` decides which classpaths it joins. The default is `compile`.

| Scope | Compile `src/main` | Compile and run tests | Run the app, put in a fat jar | Passed on transitively | Typical use |
|---|---|---|---|---|---|
| `compile` | yes | yes | yes | yes | most libraries (Gson) |
| `provided` | yes | yes | **no** | no | supplied by the environment at run time, e.g. a servlet API inside an app server |
| `runtime` | **no** | yes | yes | yes | needed only to run, e.g. a JDBC driver or a logging backend (lesson 30) |
| `test` | **no** | yes | no | no | JUnit, AssertJ (lesson 29) |
| `system` | | | | | a jar at a fixed path on disk; discouraged, use a repository instead |
| `import` | | | | | only inside `<dependencyManagement>`, for BOMs (below) |

[Exercise 4](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex4-scopes/pom.xml) has one dependency in each of the first four scopes, and the tree shows the scope at the end of every line. Transitive dependencies inherit it: everything under `junit-jupiter-api` is `test` too.

```text
$ mvn dependency:tree
...
[INFO] com.example:ex4-scopes:jar:1.0
[INFO] +- com.google.code.gson:gson:jar:2.15.0:compile
[INFO] |  \- com.google.errorprone:error_prone_annotations:jar:2.50.0:compile
[INFO] +- org.apache.commons:commons-lang3:jar:3.22.0:provided
[INFO] +- org.apache.commons:commons-text:jar:1.15.0:runtime
[INFO] \- org.junit.jupiter:junit-jupiter-api:jar:6.1.3:test
[INFO]    +- org.opentest4j:opentest4j:jar:1.3.0:test
...
```

### A test-scope class is invisible to main code

Importing JUnit's `Test` annotation in `src/main/java` fails, even though the jar is in `~/.m2` and in the pom. The output below came from a scratch copy of Exercise 4 with the commented-out import enabled (the file in the repo builds):

```text
$ mvn -q compile
[ERROR] COMPILATION ERROR : 
[ERROR] .../ScopeCheck.java:[8,29] package org.junit.jupiter.api does not exist
[ERROR] Failed to execute goal org.apache.maven.plugins:maven-compiler-plugin:3.16.0:compile (default-compile) on project ex4-scopes: Compilation failure
...
```

Importing `WordUtils` from the `runtime`-scope `commons-text` gives the same kind of error: `[6,31] package org.apache.commons.text does not exist`. Maven's message is javac's `error: package ... does not exist`, with the line and column in brackets. Test code under `src/test/java` sees all four scopes.

---

## The build lifecycle

[Lesson 27](27-maven-basics-and-project-layout.md#first-commands) ran `mvn compile`, `mvn package` and `mvn clean`. Those words are **phases**, steps of a **lifecycle**. Maven has three lifecycles:

- **default**: builds the project; its main phases are below.
- **clean**: `pre-clean`, `clean`, `post-clean`. Deletes `target/`.
- **site**: `pre-site`, `site`, `post-site`, `site-deploy`. Generates a documentation website for the project; rarely used in everyday work.

The main phases of the default lifecycle, in order:

```mermaid
flowchart LR
    V["validate<br/>is the pom correct?"] --> CO["compile<br/>src/main/java"]
    CO --> TE["test<br/>run unit tests"]
    TE --> PA["package<br/>build the jar"]
    PA --> VE["verify<br/>checks on the package"]
    VE --> IN["install<br/>copy to ~/.m2"]
    IN --> DE["deploy<br/>upload to a remote repository"]
```

There are smaller phases in between (`process-resources`, `test-compile`, `prepare-package`, `integration-test` and others, 23 in all). **Running a phase runs every phase before it**, in order: `mvn package` validates, compiles, tests and then packages. `mvn install` does all of that and then installs. You never need `mvn compile test package`; `mvn package` is enough.

### Phases are empty; plugin goals do the work

A phase does nothing on its own. Work is done by **goals** of **plugins** (`compiler:compile` is the `compile` goal of the `maven-compiler-plugin`), and each goal is **bound** to a phase. For `jar` packaging, the help plugin lists the bindings (trimmed; unlisted phases show `Not defined`):

```text
$ mvn help:describe -Dcmd=package
...
[INFO] 'package' is a phase corresponding to this plugin:
org.apache.maven.plugins:maven-jar-plugin:3.5.1:jar

It is a part of the lifecycle for the POM packaging 'jar'. This lifecycle includes the following phases:
...
* process-resources: org.apache.maven.plugins:maven-resources-plugin:3.5.0:resources
* compile: org.apache.maven.plugins:maven-compiler-plugin:3.16.0:compile
...
* install: org.apache.maven.plugins:maven-install-plugin:3.2.0:install
* deploy: org.apache.maven.plugins:maven-deploy-plugin:3.2.0:deploy
```

The cut lines bind `testResources`, `testCompile`, `surefire:test` and `jar:jar` in the same way; the diagram shows the full set.

```mermaid
flowchart TB
    subgraph PHASES["phases (default lifecycle, jar packaging)"]
        PR["process-resources"] --> CO["compile"] --> TC["test-compile"] --> TE["test"] --> PA["package"] --> IN["install"]
    end
    PR -.- G1["resources:resources"]
    CO -.- G2["compiler:compile"]
    TC -.- G3["compiler:testCompile"]
    TE -.- G4["surefire:test"]
    PA -.- G5["jar:jar"]
    IN -.- G6["install:install"]
```

This is exactly what the `--- resources:3.5.0:resources (default-resources) @ ... ---` lines in a build log are: one line per goal, in phase order. A goal can also be run directly, without the lifecycle. `mvn compiler:compile` runs only that goal; it doesn't copy resources first. `mvn dependency:tree` and `mvn help:describe` are goals run this way.

### Binding a goal of your own

A plugin's `<executions>` attach its goals to phases. [Exercise 5](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex5-lifecycle/pom.xml) binds `exec:java` (below) to `verify`, as a quick smoke run of the built program:

```xml
<execution>
  <id>smoke-run</id>
  <phase>verify</phase>
  <goals><goal>java</goal></goals>
  ...
</execution>
```

`mvn verify` now ends with `--- exec:3.8.0:java (smoke-run) @ ex5-lifecycle ---`, while `mvn package` stops one phase earlier, after `jar:jar`, and doesn't run it.

---

## `mvn install` and the local repository

`install` copies your jar (and pom) into `~/.m2/repository`, where any other project on the machine can use it as a dependency. [Exercise 6](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex6-install/) has two projects: `greeting-lib` and `greeting-app`, which depends on `com.example:greeting-lib:1.0`. Before the library is installed, the app can't resolve it:

```text
$ cd greeting-app && mvn compile
...
[ERROR] Failed to execute goal on project greeting-app: Could not resolve dependencies for project com.example:greeting-app:jar:1.0
[ERROR] dependency: com.example:greeting-lib:jar:1.0 (compile)
[ERROR] 	prefixes: Path com/example/greeting-lib/1.0/greeting-lib-1.0.jar NOT allowed from central
```

The `prefixes` line is Maven's quick check: it keeps a list of the path prefixes that Central actually hosts (the `Loaded ... auto-discovered prefixes` line at the start of each build), and `com/example` isn't one, so the artifact is refused instead of downloaded. After `mvn install` in `greeting-lib` (its log is in the exercise), the app builds and runs, loading `Greeter` from `~/.m2/repository/com/example/greeting-lib/1.0/greeting-lib-1.0.jar`.

`deploy`, the last phase, uploads to a **remote** repository instead, configured in the pom; teams use it to share their libraries. Building a library and an app that change together is also what **multi-module projects** are for: a parent pom with `<packaging>pom</packaging>` lists modules in `<modules>`, and one `mvn package` in the parent builds them all in dependency order, without needing `install` in between. This course doesn't build one; Maven's *Guide to Working with Multiple Modules* covers it.

---

## Plugins: `<build><plugins>`

Plugins are configured in `<build><plugins>`, each with a `groupId`, `artifactId` and `<version>`. Every project in this lesson pins each plugin it uses there, including the built-in ones (clean, resources, compiler, surefire, jar, install); without a pin Maven uses its own default, like the `maven-deploy-plugin:3.2.0` in the listing above. [Lesson 27](27-maven-basics-and-project-layout.md#pinning-plugin-versions)'s poms pin the same versions inside `<build><pluginManagement><plugins>` instead. Like `<dependencyManagement>` (below), `<pluginManagement>` only sets versions and configuration; it adds nothing to the build. That is enough for the built-in plugins, which the lifecycle uses anyway, but a plugin with its own `<executions>`, like shade, must also be listed in `<plugins>`, or its goal never runs.

Plugins are downloaded into `~/.m2` the same way dependencies are, but they are build tools, not libraries: they never end up on your program's classpath.

### `exec-maven-plugin`: run the program

`exec:java` runs a main class inside Maven's JVM, with the project's runtime classpath (`compile` and `runtime` scopes) built for you:

```xml
<plugin>
  <groupId>org.codehaus.mojo</groupId>
  <artifactId>exec-maven-plugin</artifactId>
  <version>3.8.0</version>
  <configuration><mainClass>com.example.quotes.QuoteApp</mainClass></configuration>
</plugin>
```

`exec:java` is a goal, not a phase, so it doesn't compile; the usual form is `mvn -q compile exec:java` (`-q` hides Maven's own log). Run this way, the full example reports `Gson loaded from: file:~/.m2/repository/com/google/code/gson/gson/2.15.0/gson-2.15.0.jar`: the jar straight from the local repository.

### `maven-shade-plugin`: a fat jar

The jar from `jar:jar` holds only your own classes. `java -jar` ignores `-cp` ([lesson 26](26-packaging-with-jar.md#java--jar-ignores--cp-and-classpath)), so a thin jar can't find its libraries. The shade plugin builds the **fat jar** from [lesson 26](26-packaging-with-jar.md#thin-jars-fat-jars) by unpacking every `compile` and `runtime` dependency into it. Its `shade` goal is bound to `package`, after `jar:jar`:

```xml
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-shade-plugin</artifactId>
  <version>3.6.2</version>
  <executions>
    <execution>
      <phase>package</phase>
      <goals><goal>shade</goal></goals>
      <configuration>
        ...
        <transformers>
          <transformer implementation="org.apache.maven.plugins.shade.resource.ManifestResourceTransformer">
            <mainClass>com.example.quotes.QuoteApp</mainClass>
          </transformer>
        </transformers>
      </configuration>
    </execution>
  </executions>
</plugin>
```

The transformer writes `Main-Class` into the manifest. The elided part of the configuration does two housekeeping jobs: a `<filters>` block drops each library's own `MANIFEST.MF` and `module-info.class` (Gson and the annotations jar both have one at the same path, and without the filter the plugin prints "overlapping resource" and "overlapping classes" warnings for them), and `createDependencyReducedPom` is turned off so that the plugin doesn't write an extra pom file next to `pom.xml`.

```mermaid
flowchart LR
    APPC["target/classes<br/>QuoteApp, quotes.json"] --> THIN["jar:jar<br/>thin jar: 6.5 KB"]
    THIN --> SHADE["shade:shade"]
    G["gson-2.15.0.jar"] --> SHADE
    EP["error_prone_annotations-2.50.0.jar"] --> SHADE
    SHADE --> FAT["quote-app-1.0.jar<br/>fat jar: 339 KB<br/>runs with java -jar"]
    SHADE --> ORIG["original-quote-app-1.0.jar<br/>the thin jar, renamed"]
```

---

## `<dependencyManagement>`, properties and BOMs

`<dependencyManagement>` lists **versions without adding dependencies**. A dependency declared later without a `<version>` takes it from there. [Exercise 7](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex7-bom/pom.xml) keeps the version numbers themselves in `<properties>` (`commons-lang3.version` is `3.22.0`, `junit.version` is `6.1.3`):

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.apache.commons</groupId>
      <artifactId>commons-lang3</artifactId>
      <version>${commons-lang3.version}</version>
    </dependency>
    <dependency>
      <groupId>org.junit</groupId>
      <artifactId>junit-bom</artifactId>
      <version>${junit.version}</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>

<dependencies>
  <dependency>
    <groupId>org.apache.commons</groupId>
    <artifactId>commons-lang3</artifactId>   <!-- no version -->
  </dependency>
  ...
</dependencies>
```

The second entry imports a **BOM** ("bill of materials"): a pom whose job is its `<dependencyManagement>` section. `junit-bom` 6.1.3 lists the version of every JUnit artifact (16 of them), so all JUnit jars a project uses stay on the same, matching version. Lesson 29 uses exactly this; Spring Boot (Part 3) works the same way on a much larger scale.

Managed versions also apply to **transitive** dependencies. In a scratch copy of Exercise 1 with `commons-lang3` 3.22.0 added to `<dependencyManagement>` only, the version that `commons-text` asks for is overridden, and the verbose tree says so:

```text
$ mvn dependency:tree -Dverbose
...
[INFO] com.example:ex1-transitive:jar:1.0
[INFO] \- org.apache.commons:commons-text:jar:1.15.0:compile
[INFO]    \- org.apache.commons:commons-lang3:jar:3.22.0:compile (version managed from 3.20.0)
```

This is the reliable way to settle a version conflict: it doesn't depend on tree depth or declaration order.

### What Maven really sees: `help:effective-pom`

Your pom is merged with Maven's built-in **super POM** (which supplies the defaults: Central as the repository, `src/main/java` as the source folder, and more), properties are filled in, and BOMs are expanded. `mvn help:effective-pom` prints the result; for Exercise 7 it is about 350 lines.

In it, the `commons-lang3` dependency has `<version>3.22.0</version>` and `<scope>compile</scope>` filled in, `<dependencyManagement>` has 17 entries (`commons-lang3` plus the 16 JUnit artifacts the BOM import expanded into), and further down the super POM's `https://repo.maven.apache.org/maven2` appears as the `central` repository.

---

## Full example

### [`quote-app`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/quote-app/)

[`QuoteApp.java`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/quote-app/src/main/java/com/example/quotes/QuoteApp.java) reads [`quotes.json`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/quote-app/src/main/resources/quotes.json) from the classpath, turns it into a `List<Quote>` of records with Gson (`TypeToken` tells Gson the generic element type, which erasure would otherwise hide; lesson 14), prints the quotes sorted by year, turns the oldest one back into pretty-printed JSON, and reports which jar the `Gson` class was loaded from. The [`pom.xml`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/quote-app/pom.xml) has everything from this lesson: a version property, the gson dependency, pinned plugins, `exec:java`, and the shade plugin.

```text
$ mvn clean package
...
[INFO] --- clean:3.5.0:clean (default-clean) @ quote-app ---
[INFO] --- resources:3.5.0:resources (default-resources) @ quote-app ---
[INFO] Copying 1 resource from src/main/resources to target/classes
...
[INFO] --- jar:3.5.1:jar (default-jar) @ quote-app ---
[INFO] Building jar: .../quote-app/target/quote-app-1.0.jar
[INFO] --- shade:3.6.2:shade (default) @ quote-app ---
[INFO] Replacing original artifact with shaded artifact.
[INFO] BUILD SUCCESS

$ wc -c target/*.jar
  6517 target/original-quote-app-1.0.jar
339333 target/quote-app-1.0.jar
345850 total

$ java -jar target/quote-app-1.0.jar
Loaded 4 quotes from quotes.json
  1971  Alan Kay: The best way to predict the future is to invent it.
  1974  Donald Knuth: Premature optimization is the root of all evil.
  1975  Edsger Dijkstra: Simplicity is prerequisite for reliability.
  1976  Grace Hopper: The most dangerous phrase is: we've always done it this way.
Oldest as JSON:
{
  "author": "Alan Kay",
  "text": "The best way to predict the future is to invent it.",
  "year": 1971
}
Gson loaded from: file:.../quote-app/target/quote-app-1.0.jar
Summary: {"count":4}
```

`mvn clean package` runs the clean lifecycle and then the default lifecycle up to `package`; the shade goal runs last because it was bound to `package` after the built-in `jar:jar`. The fat jar is about 50 times the size of the thin one: 286 entries, 252 of them classes (Gson's, the annotations', and our three). `Gson` now loads from the fat jar itself. The thin jar can't do any of this. It has no `Main-Class` (`java -jar` on it prints `no main manifest attribute`, as in lesson 27), and on a plain classpath it lacks Gson:

```text
$ java -cp target/original-quote-app-1.0.jar com.example.quotes.QuoteApp
Exception in thread "main" java.lang.NoClassDefFoundError: com/google/gson/Gson
	at com.example.quotes.QuoteApp.load(QuoteApp.java:43)
...
```

Gson isn't on the classpath, so it throws `NoClassDefFoundError` (lesson 25). Exact byte counts can differ slightly with the build.

---

## Exercises

Each exercise is its own small Maven project in [`code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/). They are run from inside the project folder; most need only:

```bash
cd code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex1-transitive
mvn -q compile exec:java
mvn dependency:tree
```

Exercise 5 is run with `mvn verify` and Exercise 6 with `mvn install` in `greeting-lib` first. Paths are shortened as above.

### 1. Transitive dependencies: [`ex1-transitive`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex1-transitive/src/main/java/com/example/transitive/TransitiveDemo.java)

```text
$ mvn -q compile exec:java
WordUtils:   The Pragmatic Programmer
StringUtils: The Pragmati...
commons-text  1.15.0
commons-lang3 3.20.0
```

`StringUtils` compiles and runs although only `commons-text` is declared, in the version `commons-text` chose (its tree is `commons-text` 1.15.0 with `commons-lang3` 3.20.0 below it). `getImplementationVersion()` reads each jar's manifest ([lesson 26](26-packaging-with-jar.md#version-information)). `mvn dependency:analyze` warns about this ("Used undeclared dependencies found"), as shown earlier.

### 2. Nearest wins: [`ex2-nearest-wins`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex2-nearest-wins/pom.xml)

```text
$ mvn -q compile exec:java
commons-text  1.15.0
commons-lang3 3.22.0
loaded from   file:~/.m2/repository/org/apache/commons/commons-lang3/3.22.0/commons-lang3-3.22.0.jar
```

The direct declaration (depth 1) beats the 3.20.0 that `commons-text` asks for (depth 2), and only the 3.22.0 jar is on the classpath. The verbose tree is in the conflicts section above.

### 3. Exclusions: [`ex3-exclusions`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex3-exclusions/src/main/java/com/example/exclusions/ExclusionDemo.java)

```text
$ mvn -q compile exec:java
gson works: [{"x":1,"y":2},{"x":3,"y":4}]
on the classpath:     com.google.gson.Gson
not on the classpath: com.google.errorprone.annotations.CanIgnoreReturnValue
```

With `error_prone_annotations` excluded, Gson still serializes records, and `Class.forName` confirms the excluded jar is gone.

### 4. Scopes: [`ex4-scopes`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex4-scopes/src/main/java/com/example/scopes/ScopeCheck.java)

```text
$ mvn -q compile exec:java
Gson: [1,2,3]
StringUtils: NoClassDefFoundError: org/apache/commons/lang3/StringUtils
At run time:
  compile   present  com.google.gson.Gson
  provided  missing  org.apache.commons.lang3.StringUtils
  runtime   present  org.apache.commons.text.WordUtils
  test      missing  org.junit.jupiter.api.Test
```

The `provided` jar was there for compiling, but `exec:java` uses the runtime classpath, where it is missing, so the `StringUtils` call throws `NoClassDefFoundError` (caught here). The `runtime` jar is the opposite: present when running, but not available to compile against (the real compile errors are in the source comments and the scopes section). The verbose tree (`mvn dependency:tree -Dverbose`) shows a side effect, `commons-lang3:jar:3.22.0:provided (scope not updated to runtime)`: the direct `provided` commons-lang3 also wins over the 3.20.0 that `commons-text` needs, so at run time `commons-text` has no commons-lang3 at all.

### 5. Lifecycle and bindings: [`ex5-lifecycle`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex5-lifecycle/pom.xml)

```text
$ mvn verify
...
[INFO] --- resources:3.5.0:resources (default-resources) @ ex5-lifecycle ---
[INFO] --- compiler:3.16.0:compile (default-compile) @ ex5-lifecycle ---
[INFO] --- resources:3.5.0:testResources (default-testResources) @ ex5-lifecycle ---
[INFO] --- compiler:3.16.0:testCompile (default-testCompile) @ ex5-lifecycle ---
[INFO] --- surefire:3.6.1:test (default-test) @ ex5-lifecycle ---
[INFO] --- jar:3.5.1:jar (default-jar) @ ex5-lifecycle ---
[INFO] --- exec:3.8.0:java (smoke-run) @ ex5-lifecycle ---
smoke run: BuildInfo works on Java 25
[INFO] BUILD SUCCESS
```

One phase, `verify`, runs six built-in goals and then the bound `smoke-run` execution. `mvn clean compiler:compile` runs only `clean:clean` and `compiler:3.16.0:compile (default-cli)`: a goal named on the command line runs alone. `help:describe -Dcmd=clean` lists the clean lifecycle as `pre-clean`, `clean` (bound to `clean:clean`) and `post-clean`.

### 6. `mvn install`: [`ex6-install`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex6-install/)

```text
$ cd greeting-lib && mvn install
...
[INFO] --- jar:3.5.1:jar (default-jar) @ greeting-lib ---
[INFO] --- install:3.2.0:install (default-install) @ greeting-lib ---
[INFO] Installing .../greeting-lib/pom.xml to ~/.m2/repository/com/example/greeting-lib/1.0/greeting-lib-1.0.pom
[INFO] Installing .../greeting-lib/target/greeting-lib-1.0.jar to ~/.m2/repository/com/example/greeting-lib/1.0/greeting-lib-1.0.jar
[INFO] BUILD SUCCESS

$ cd ../greeting-app && mvn -q compile exec:java
Hello, Maven! (from greeting-lib 1.0)
Greeter loaded from: file:~/.m2/repository/com/example/greeting-lib/1.0/greeting-lib-1.0.jar
```

`install` runs the whole lifecycle up to `install:install`, which copies the pom and jar into `~/.m2`. The app then finds the library there, exactly like a library from Central; before `install`, its build fails with the `Could not resolve dependencies` error shown earlier.

### 7. `<dependencyManagement>` and a BOM: [`ex7-bom`](../../code/part-2-ecosystem/28-pom-dependencies-and-lifecycle/ex7-bom/pom.xml)

```text
$ mvn -q compile exec:java
****managed****
commons-lang3 3.22.0

$ mvn dependency:tree
...
[INFO] com.example:ex7-bom:jar:1.0
[INFO] +- org.apache.commons:commons-lang3:jar:3.22.0:compile
[INFO] +- org.junit.jupiter:junit-jupiter-api:jar:6.1.3:test
[INFO] |  +- org.opentest4j:opentest4j:jar:1.3.0:test
...
[INFO] \- org.junit.jupiter:junit-jupiter-params:jar:6.1.3:test
```

None of the three dependencies has a `<version>` tag; all versions come from `<dependencyManagement>`, and both JUnit jars from the BOM. `junit-jupiter-params` also depends on `junit-jupiter-api`, which the tree lists only once, under the first place it appears.

## Recap

- A dependency is a GAV in `<dependencies>`, copied from its page on Maven Central (central.sonatype.com). There is no `npm install`-style command, and none is needed: every build downloads whatever is missing. Maven downloads its pom and jar from **Maven Central** into `~/.m2/repository/<group>/<artifact>/<version>/` once, and puts the jar on the classpath. `<properties>` keep versions in one place.
- Dependencies have dependencies: **transitive** ones arrive automatically. `mvn dependency:tree` shows the graph (`-Dverbose` shows what was omitted), and `dependency:analyze` flags imports you rely on without declaring.
- Conflicts are settled by **nearest wins** (then first declared), not by the highest version. `<exclusions>` remove a transitive branch; `<dependencyManagement>` pins a version everywhere, transitive ones included.
- Scopes: `compile` (everywhere), `provided` (compile but not run), `runtime` (run but not compile), `test` (tests only). Main code can't import test-scope classes: `package org.junit.jupiter.api does not exist`.
- Three lifecycles: **default** (`validate`, `compile`, `test`, `package`, `verify`, `install`, `deploy`), **clean** and **site**. Running a phase runs every earlier phase. Phases are empty; plugin **goals** bound to them do the work, and `<executions>` add bindings.
- `mvn install` puts your jar in `~/.m2`, where other local projects can depend on it; `deploy` uploads to a remote repository. Multi-module builds use a parent pom with `<modules>`.
- Pin every plugin in `<build><plugins>`. `exec:java` runs the app with its runtime classpath; `maven-shade-plugin` builds a fat jar that runs with `java -jar` (339 KB here, against 6.5 KB thin).
- A **BOM** imported with `<type>pom</type>` and `<scope>import</scope>` manages a whole family of versions (`junit-bom`, lesson 29). `mvn help:effective-pom` shows the merged result Maven actually uses.

---

<!-- nav -->
[← 27 — Why build tools? Maven basics & project layout](27-maven-basics-and-project-layout.md) · [📋 Roadmap](../ROADMAP.md) · [29 — Unit testing with JUnit →](29-unit-testing-with-junit.md)
<!-- /nav -->
