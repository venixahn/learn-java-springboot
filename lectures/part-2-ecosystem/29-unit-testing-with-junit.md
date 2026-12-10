# 29 — Unit testing with JUnit

<!-- nav -->
[← 28 — `pom.xml`, dependencies & the Maven lifecycle](28-pom-dependencies-and-lifecycle.md) · [📋 Roadmap](../ROADMAP.md) · [30 — Logging (SLF4J & Logback) →](30-logging-with-slf4j-and-logback.md)
<!-- /nav -->

> **Goal:** Write unit tests with JUnit's Jupiter API, run them with `mvn test`, read what a failure tells you, and use the tools that keep a test suite readable: lifecycle methods, nested and parameterized tests, and fluent assertions.

## Why unit tests?

A **unit test** is a small piece of code that calls one piece of your code (a method, a class) and checks the result automatically. Every lesson so far checked results by reading printed output. That works once; it doesn't work the fiftieth time, after a change somewhere else. Tests give **fast feedback** (hundreds run in seconds), **safe changes** (a broken refactoring fails a test that names the method and line), and **documentation that can't go stale** (`refusesOverdraft` shows how a class should behave, and fails if it drifts).

Lesson 20 built a mini test runner with reflection: find methods marked with an annotation, create an instance, call each method, and sort the outcomes into "passed", "failed" and "error" ([`MiniTestRunner.java`](../../code/part-1-core-java/20-reflection/MiniTestRunner.java)). **JUnit** is the real version of that idea, and the standard testing library in the Java world.

### JUnit 6, JUnit 5, Jupiter

JUnit 6 is the current major version (6.0.0 came out on 30 September 2025; this lesson uses 6.1.3). Its programming model is still called **Jupiter**, the API introduced by JUnit 5, in the same package `org.junit.jupiter.api`. Code written for JUnit 5 mostly runs unchanged, which is why most tutorials and answers online still say "JUnit 5". Two differences are easy to see:

- **Java 17 baseline.** JUnit 6 needs Java 17 or newer; its classes are compiled to class-file version 61 (Java 17). JUnit 5 ran on Java 8.
- **One version number.** In JUnit 5, the Jupiter artifacts were 5.x but the Platform artifacts (the launcher that runs tests) were 1.x, e.g. 5.14 next to 1.14. In JUnit 6, all of them are 6.1.3.

The **Platform** is the part that tools talk to: Maven's surefire plugin, IDEs and JUnit's own console launcher all start tests through it. The **Jupiter engine** is the part that understands `@Test`.

---

## Setting up: the pom and the layout

From lessons 27 and 28: tests go in `src/test/java`, test-only dependencies get `<scope>test</scope>`, and surefire runs in the `test` phase. All projects in this lesson use the same pom (Exercise 6 adds AssertJ; shown for [Exercise 1](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex1-first-test/pom.xml), plugin pins left out):

```xml
<dependencyManagement>
  <dependencies>
    <dependency>  <!-- the BOM: one version for every JUnit artifact -->
      <groupId>org.junit</groupId> <artifactId>junit-bom</artifactId> <version>6.1.3</version>
      <type>pom</type> <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
<dependencies>
  <dependency>    <!-- no version: the BOM supplies it -->
    <groupId>org.junit.jupiter</groupId> <artifactId>junit-jupiter</artifactId>
    <scope>test</scope>
  </dependency>
</dependencies>
```

`junit-jupiter` is an **aggregator**: an artifact with no code of its own that depends on three others, all 6.1.3: `junit-jupiter-api` (`@Test`, `Assertions`; needed to compile tests), `junit-jupiter-params` (`@ParameterizedTest` and its sources) and `junit-jupiter-engine` (needed to run tests). With only `-api` and `-engine` (a scratch copy of Exercise 5), the parameterized tests don't compile (first error line shown, path shortened):

```text
[ERROR] .../GradesTest.java:[10,32] package org.junit.jupiter.params does not exist
```

The test class lives in the **same package** as the class it tests, but under `src/test/java`: `src/main/java/com/example/testing/Calculator.java` is tested by `src/test/java/com/example/testing/CalculatorTest.java`. Same package means the test can reach package-private members, without the test code ending up in the main jar. Surefire picks up test classes by name; by default it includes `Test*`, `*Test`, `*Tests` and `*TestCase`. A class called `CalculatorChecks` would compile and then be silently ignored.

```mermaid
flowchart LR
    M["src/main/java"] -- "compile" --> MC["target/classes"]
    T["src/test/java"] -- "test-compile" --> TC["target/test-classes"]
    MC --> SF["surefire<br/>classpath: both folders<br/>plus test-scope jars"]
    TC --> SF
    SF --> REP["target/surefire-reports"]
    MC -- "package" --> JAR["the jar:<br/>main classes only"]
```

---

## A first test

[`CalculatorTest.java`](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex1-first-test/src/test/java/com/example/testing/CalculatorTest.java):

```java
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CalculatorTest {

    @Test
    void addsTwoNumbers() {
        Calculator calc = new Calculator();
        assertEquals(5, calc.add(2, 3));      // expected first, actual second
    }
}
```

- `@Test` marks a test method. It must not be `private` or `static` and returns `void`; the class and methods may be package-private, as here.
- `assertEquals(expected, actual)` passes silently or throws an `AssertionFailedError`. The static import keeps the call short.
- **Argument order matters** for the message. Swapped, the code still works, but a failure reads "expected the buggy value, but was the right one", which sends you looking in the wrong place.

Running it (the output is trimmed to the relevant lines here and in the rest of the lesson; times vary between runs):

```text
$ mvn test
...
[INFO] --- surefire:3.6.1:test (default-test) @ ex1-first-test ---
[INFO] Using auto detected provider org.apache.maven.surefire.junitplatform.JUnitPlatformProvider
...
[INFO] Running com.example.testing.CalculatorTest
[WARNING] Tests run: 5, Failures: 0, Errors: 0, Skipped: 2, Time elapsed: 0.125 s -- in com.example.testing.CalculatorTest
...
[INFO] BUILD SUCCESS
```

Surefire saw the Jupiter engine on the test classpath and chose its JUnit Platform provider by itself. The two skipped tests are the deliberately broken ones below; skipped tests only produce a `[WARNING]`, and the build still succeeds.

### A failure, on purpose

The class also holds two broken tests. They carry `@EnabledIfSystemProperty`, so they run only when the property `demo.failure` is `true`; a plain `mvn test` skips them and the project builds. The output below comes from `mvn test -Ddemo.failure=true`:

```java
@Test
@EnabledIfSystemProperty(named = "demo.failure", matches = "true")
void wrongExpectationOnPurpose() {          // an assertion fails: a FAILURE
    assertEquals(6, new Calculator().add(2, 3));
}
// unexpectedExceptionOnPurpose, same annotations: calls divide(1, 0), an ERROR
```

```text
$ mvn test -Ddemo.failure=true
...
[ERROR] Tests run: 5, Failures: 1, Errors: 1, Skipped: 0, Time elapsed: 0.117 s <<< FAILURE! -- in com.example.testing.CalculatorTest
...
[ERROR] com.example.testing.CalculatorTest.wrongExpectationOnPurpose -- Time elapsed: 0.008 s <<< FAILURE!
org.opentest4j.AssertionFailedError: expected: <6> but was: <5>
	at org.junit.jupiter.api.Assertions.assertEquals(Assertions.java:569)
	at com.example.testing.CalculatorTest.wrongExpectationOnPurpose(CalculatorTest.java:34)
...
[ERROR] Failures: 
[ERROR]   CalculatorTest.wrongExpectationOnPurpose:34 expected: <6> but was: <5>
[ERROR] Errors: 
[ERROR]   CalculatorTest.unexpectedExceptionOnPurpose:40 » Arithmetic / by zero
[INFO] 
[ERROR] Tests run: 5, Failures: 1, Errors: 1, Skipped: 0
...
[ERROR] Failed to execute goal org.apache.maven.plugins:maven-surefire-plugin:3.6.1:test (default-test) on project ex1-first-test: There are test failures.
```

The summary names the test method and the line (`:34`) and shows expected against actual. The same split as in lesson 20's runner appears here: an `AssertionFailedError` is a **failure** (the code ran and gave the wrong answer), any other exception is an **error** (the test didn't get as far as its check). A failing test fails the `test` phase, so `mvn package` would stop there too and build no jar.

```mermaid
flowchart TB
    RUN["run one test method"] --> EN{"enabled?<br/>(@Disabled, conditions)"}
    EN -- "no" --> SK["skipped"]
    EN -- "yes" --> EX{"how did it end?"}
    EX -- "returned normally" --> OK["passed"]
    EX -- "AssertionFailedError" --> FA["failure"]
    EX -- "any other exception" --> ER["error"]
    FA --> BF["mvn test: BUILD FAILURE"]
    ER --> BF
```

### Running one test

`-Dtest` tells surefire to run only some tests: a class, `Class#method`, or a pattern with `*` (`'CalculatorTest#adds*'` ran 2 tests):

```text
$ mvn test -Dtest='CalculatorTest#addsTwoNumbers'
...
[INFO] Running com.example.testing.CalculatorTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.114 s -- in com.example.testing.CalculatorTest
```

The quotes stop the shell from treating `#` or `*` specially.

---

## Assertions

`org.junit.jupiter.api.Assertions` holds static methods; the common ones, from [Exercise 2](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex2-assertions/src/test/java/com/example/testing/AssertionsTourTest.java):

| Assertion | Passes when |
|---|---|
| `assertEquals(exp, act)` / `assertNotEquals` | `exp.equals(act)` (or `==` for primitives; doubles also count `NaN` as equal to `NaN`) / the opposite |
| `assertTrue(cond)` / `assertFalse(cond)` | the condition is `true` / `false` |
| `assertNull(x)` / `assertNotNull(x)` | `x` is / isn't `null` |
| `assertEquals(exp, act, delta)` | two `double`s differ by at most `delta` |
| `assertIterableEquals(exp, act)` | same elements in the same order |
| `assertThrows(Type.class, code)` | the lambda throws that type (or a subtype); returns the exception |
| `assertAll(checks...)` | every check passes; runs all of them, even after a failure |
| `assertTimeout(duration, code)` | the code finishes within the duration |

**`assertThrows` returns what was thrown:**

```java
IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
        () -> TextTools.parsePercent("50"));
assertEquals("not a percentage: 50", e.getMessage());
```

The code under test goes in a lambda (lesson 15), so JUnit can call it inside its own `try`. Getting the exception back makes it possible to check the message too. If nothing is thrown, the test fails with `Expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown.`

**Doubles need a delta.** `0.1 + 0.2` is `0.30000000000000004` (lesson 02), so `assertEquals(0.3, 0.1 + 0.2)` fails with `expected: <0.3> but was: <0.30000000000000004>`. `assertEquals(0.3, 0.1 + 0.2, 1e-9)` passes: the third argument is the allowed difference. The main example avoids the issue entirely by storing money as whole cents in a `long`.

**`assertAll` reports every failing check.** Normally the first failing assertion ends the test, so you only learn about one problem at a time. `assertAll` runs all its lambdas and reports every failure together:

```java
assertAll("words",
        () -> assertEquals(2, w.size()),
        () -> assertEquals("red", w.get(0)),
        () -> assertEquals("yellow", w.get(2)));
```

```text
org.opentest4j.MultipleFailuresError: 
words (2 failures)
	org.opentest4j.AssertionFailedError: expected: <2> but was: <3>
	org.opentest4j.AssertionFailedError: expected: <yellow> but was: <blue>
```

**Messages, as a `Supplier`.** Almost every assertion (not `assertAll`, whose heading comes first) takes an optional last argument: a message `String`, or a `Supplier<String>` that is only called when the assertion fails, so an expensive message costs nothing in the passing case:

```java
assertEquals(70, TextTools.parsePercent(input), () -> "parsing " + input);
// with input "7%", fails with: parsing 7% ==> expected: <70> but was: <7>
```

`assertTimeout(Duration.ofMillis(500), () -> ...)` runs the code in the test's own thread, waits for it to finish, then fails if it took too long, and returns the lambda's result. (`assertTimeoutPreemptively` aborts it instead, by running it in another thread.)

---

## The test lifecycle

| Annotation | Runs | Typical use |
|---|---|---|
| `@BeforeAll` | once, before all tests of the class (`static`) | expensive shared setup |
| `@BeforeEach` | before every test | a fresh object to test |
| `@AfterEach` | after every test, even a failed one | clean up files, reset state |
| `@AfterAll` | once, after all tests (`static`) | release shared resources |

JUnit also creates a **new instance of the test class for every test method**. Fields set by one test are gone in the next, so tests can't depend on each other's leftovers, and they can run in any order. That is also why `@BeforeAll` and `@AfterAll` are `static` by default: they belong to the class, not to any one of those instances. (`@TestInstance(Lifecycle.PER_CLASS)` switches to one shared instance, rarely needed.)

```mermaid
flowchart TB
    BA["@BeforeAll (static, once)"] --> C1["new instance #1"]
    C1 --> BE1["@BeforeEach"] --> T1["@Test firstTest"] --> AE1["@AfterEach"]
    AE1 --> C2["new instance #2"]
    C2 --> BE2["@BeforeEach"] --> T2["@Test secondTest"] --> AE2["@AfterEach"]
    AE2 --> AA["@AfterAll (static, once)"]
```

[Exercise 3](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex3-lifecycle/src/test/java/com/example/testing/LifecycleTest.java) prints from each place, including the constructor. Its `@BeforeEach` creates a new `Counter`; `secondTest` increments twice and sees `2`, not `3`:

```text
@BeforeAll   (once, static)
  constructor -> instance #1
  @BeforeEach  on instance #1
    @Test firstTest:  counter = 1
  @AfterEach   on instance #1
  constructor -> instance #2
  @BeforeEach  on instance #2
    @Test secondTest: counter = 2
  @AfterEach   on instance #2
@AfterAll    (once, static), instances created: 2
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.147 s -- in com.example.testing.LifecycleTest
```

Surefire shows the tests' `System.out` in the build output. The class has `@TestMethodOrder(MethodOrderer.MethodName.class)` so the order is by name; without it, JUnit's order is deterministic but deliberately not obvious, and good tests don't care about it.

---

## Organizing tests: `@DisplayName`, `@Nested`, `@Disabled`, `@Tag`

[Exercise 4](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex4-organizing/src/test/java/com/example/testing/PlaylistTest.java) tests a small `Playlist`:

```java
@DisplayName("A playlist")
class PlaylistTest {
    private Playlist playlist;            // new Playlist() in an outer @BeforeEach

    @Nested
    @DisplayName("after adding two songs")
    class AfterAddingTwo {
        @BeforeEach
        void addTwo() {                    // runs after the outer @BeforeEach
            playlist.add("Intro");
            playlist.add("Outro");
        }

        @Test @Tag("slow") @DisplayName("plays them in order")
        void playsInOrder() { ... }
    }

    @Test @Disabled("shuffle is not written yet")
    void shuffles() { }
}
```

- **`@DisplayName`** gives a test or class a readable name for reports.
- **`@Nested`** marks a non-static inner class (lesson 21) as a group of tests. Each inner test gets a fresh outer instance too, and the outer `@BeforeEach` runs before the inner one, so a nested class can describe a situation ("after adding two songs") once.
- **`@Disabled("reason")`** skips a test and records why.
- **`@Tag("slow")`** labels tests so a run can include or exclude them: `mvn test -Dgroups=slow` ran 1 test here, `mvn test -DexcludedGroups=slow` ran the other 4 (one of them skipped).

Surefire's console output only shows per-class counts. IDEs and JUnit's **console launcher** (`junit-platform-console-standalone`, a single runnable jar) show the tree with display names (the table of counts the launcher prints after it is left out here). The jar was copied into `target/` with the dependency plugin, then run over the compiled classes:

```bash
mvn -q test-compile
mvn -q org.apache.maven.plugins:maven-dependency-plugin:3.11.0:copy \
    -Dartifact=org.junit.platform:junit-platform-console-standalone:6.1.3 -DoutputDirectory=target
java -jar target/junit-platform-console-standalone-6.1.3.jar execute --disable-banner \
    --disable-ansi-colors --include-engine junit-jupiter \
    --class-path target/classes:target/test-classes --select-class com.example.testing.PlaylistTest
```

```text
╷
└─ JUnit Jupiter ✔
   └─ A playlist ✔
      ├─ shuffles() ↷ shuffle is not written yet
      ├─ is empty when created ✔
      ├─ when empty ✔
      │  └─ throws on next() ✔
      └─ after adding two songs ✔
         ├─ has size 2 ✔
         └─ plays them in order ✔
```

---

## Parameterized tests

Testing the same behaviour with many inputs by copying a test five times is tedious and hides the point. A **parameterized test** is one method that JUnit calls once per set of arguments. It is marked `@ParameterizedTest` instead of `@Test`, and a **source** annotation supplies the arguments. All of these live in `junit-jupiter-params`, which the `junit-jupiter` aggregator already includes. From [Exercise 5](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex5-parameterized/src/test/java/com/example/testing/GradesTest.java):

```java
@ParameterizedTest
@ValueSource(ints = {2000, 2024, 1996})        // one argument per run
void leapYears(int year) { assertTrue(Grades.isLeapYear(year)); }

@ParameterizedTest(name = "{0} -> {1}")
@CsvSource({"100, A", "90,  A", "89,  B", /* ... 8 rows in the file */ "0,   F"})
void letterForScore(int score, char expected) {
    assertEquals(expected, Grades.letter(score));
}

@ParameterizedTest
@MethodSource("outOfRange")                     // arguments from a static method
void rejectsOutOfRange(int score, String message) { ... }

static Stream<Arguments> outOfRange() {
    return Stream.of(
            Arguments.of(-1, "score out of range: -1"),
            Arguments.of(101, "score out of range: 101"),
            Arguments.of(Integer.MIN_VALUE, "score out of range: " + Integer.MIN_VALUE));
}
```

**`@ValueSource`** gives one argument per run (`ints`, `longs`, `strings`, ...). **`@CsvSource`** gives one comma-separated row per run; the values are text, converted to the parameter types (`int`, `char`). **`@MethodSource`** names a `static` method returning a `Stream` (or collection) of `Arguments`, for values that can't be written as text.

Each invocation is a separate test: surefire counts `Tests run: 17` for 4 methods. The console launcher shows each one, named with the `name` pattern (`{0}` is the first argument; the CSV text values appear in quotes):

```text
      ├─ letterForScore(int, char) ✔
      │  ├─ "100" -> "A" ✔
      │  ├─ "90" -> "A" ✔
      ...
      ├─ rejectsOutOfRange(int, String) ✔
      │  ├─ [1] -1, "score out of range: -1" ✔
      ...
```

---

## AssertJ: fluent assertions

**AssertJ** (`org.assertj:assertj-core`, 3.27.7 here) is a separate library, added with `<scope>test</scope>`, that replaces JUnit's assertions with a chain that starts from the *actual* value. JUnit still finds and runs the tests; only the checks change. From [Exercise 6](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex6-assertj/src/test/java/com/example/testing/ShelfTest.java):

```java
assertThat(shelf.titlesBy("Austen"))
        .hasSize(2)
        .containsExactly("Emma", "Persuasion")
        .doesNotContain("Dracula");
```

Starting from the actual value makes the expected-versus-actual order impossible to swap, the IDE suggests the checks that fit the type after the dot, and the failure messages describe the difference:

```text
Expecting actual:
  ["Emma", "Persuasion"]
to contain exactly (and in same order):
  ["Persuasion", "Emma"]
but there were differences at these indexes:
  - element at index 0: expected "Persuasion" but was "Emma"
  - element at index 1: expected "Emma" but was "Persuasion"
```

Both styles are common; Spring Boot's test starter (lesson 39) brings in AssertJ alongside JUnit.

---

## What makes a good unit test

```mermaid
flowchart LR
    AR["Arrange<br/>create the objects,<br/>put them in a known state"] --> AC["Act<br/>call the one method<br/>being tested"]
    AC --> AS["Assert<br/>check the result<br/>and any state change"]
```

- **Arrange, Act, Assert.** Three visible parts, in that order. Shared arranging moves into `@BeforeEach` or a nested class's setup.
- **One behaviour per test.** `refusesOverdraft` tests one rule. When it fails, the name alone says what broke. Several assertions are fine if they describe the same behaviour.
- **Names that state the behaviour**: `refusesOverdraft`, `canEmptyExactly`, not `test1` or `testWithdraw`. `@DisplayName` can turn them into sentences.
- **Edge cases.** Bugs live at the boundaries: zero, negative, empty, `null`, exactly the limit and one past it, `Integer.MIN_VALUE`. Exercise 5 tests both ends of every grade band; the main example withdraws exactly the balance and one cent more.
- **Independent, repeatable and fast.** No test relies on another having run, on the time of day, or on the network; hidden `static` state undoes the fresh instance per test. A test that needs a database or a web server is an integration test (lesson 39). For dependencies that are slow or awkward to create, **mocking** libraries such as Mockito make stand-in objects; they come with Spring testing in lesson 39.

---

## Full example

### [`BankAccountTest.java`](../../code/part-2-ecosystem/29-unit-testing-with-junit/bank-account/src/test/java/com/example/bank/BankAccountTest.java)

[`BankAccount`](../../code/part-2-ecosystem/29-unit-testing-with-junit/bank-account/src/main/java/com/example/bank/BankAccount.java) keeps a balance in whole cents, a history of changes, and these rules: an owner is required, amounts must be positive, a withdrawal can't exceed the balance (it throws [`InsufficientFundsException`](../../code/part-2-ecosystem/29-unit-testing-with-junit/bank-account/src/main/java/com/example/bank/InsufficientFundsException.java)), and a failed transfer must change neither account (a transfer to the same account is refused). The test class groups the rules with `@Nested` classes, one per operation:

```java
@Nested
@DisplayName("withdraw, with 1000 in the account")
class Withdraw {
    @BeforeEach
    void fund() { account.deposit(1_000); }

    ... // takesFromBalance, canEmptyExactly

    @Test
    @DisplayName("refuses one cent more than the balance, and changes nothing")
    void refusesOverdraft() {
        InsufficientFundsException e = assertThrows(InsufficientFundsException.class,
                () -> account.withdraw(1_001));
        assertEquals("balance 1000 is less than 1001", e.getMessage());
        assertEquals(1_000, account.balance());
    }
}
```

The `needsOwner` test adds `@NullSource` to a `@ValueSource`, so `null` is one of the inputs. `mvn test` reports the class under its display name:

```text
$ mvn test
...
[INFO] Running BankAccount
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.385 s -- in BankAccount
```

The console launcher (same commands as in the `@Nested` section, with `--select-class com.example.bank.BankAccountTest`) shows it as a specification (excerpt; the `a new account` group includes `needs an owner` with `[1] null`, `[2] ""`, `[3] "   "`):

```text
...
   └─ BankAccount ✔
      ├─ history records every change, in order ✔
      ├─ withdraw, with 1000 in the account ✔
      │  ├─ can empty the account exactly ✔
      │  ├─ takes from the balance ✔
      │  └─ refuses one cent more than the balance, and changes nothing ✔
      ...
      ├─ transferTo ✔
      │  ...
      │  └─ changes neither account when funds are short ✔
      └─ deposit ✔
         ├─ rejects amounts that are not positive ✔
         │  ├─ rejects 0 ✔
         ...
```

Read top to bottom, the tree is a description of how a bank account behaves. One nested group or one test can also run alone: `mvn test -Dtest='BankAccountTest$Withdraw'` ran 3 tests, `mvn test -Dtest='BankAccountTest#historyInOrder'` ran 1.

---

## Exercises

All code for this lesson is in [`code/part-2-ecosystem/29-unit-testing-with-junit/`](../../code/part-2-ecosystem/29-unit-testing-with-junit/). Each folder is its own Maven project, run from inside it. The broken-on-purpose tests in Exercises 1, 2 and 6 run only with `-Ddemo.failure=true`:

```bash
cd code/part-2-ecosystem/29-unit-testing-with-junit/bank-account
mvn test
cd ../ex1-first-test
mvn test                          # ...and so on for each ex folder
mvn test -Ddemo.failure=true      # Exercises 1, 2 and 6: include the failing demos
```

### 1. A first test: [`ex1-first-test/`](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex1-first-test/src/test/java/com/example/testing/CalculatorTest.java)

```text
$ mvn test
...
[WARNING] Tests run: 5, Failures: 0, Errors: 0, Skipped: 2, Time elapsed: 0.125 s -- in com.example.testing.CalculatorTest
```

Three passing tests (one checks that `divide(-7, 3)` gives `-2`, rounding toward zero) and the two conditional demos whose failure and error output appears in the first-test section.

### 2. Assertions: [`ex2-assertions/`](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex2-assertions/src/test/java/com/example/testing/AssertionsTourTest.java)

```text
$ mvn test
...
[WARNING] Tests run: 13, Failures: 0, Errors: 0, Skipped: 5, Time elapsed: 0.156 s -- in com.example.testing.AssertionsTourTest
$ mvn test -Ddemo.failure=true
...
[ERROR]   AssertionsTourTest.failingIterableEquals:99 iterable contents differ at index [1], expected: <be> but was: <bee>
...
[ERROR] Tests run: 13, Failures: 5, Errors: 0, Skipped: 0
```

Eight passing tests cover the assertions in the table; the five demos' failure messages are in the Assertions section, except this one: `assertIterableEquals` names the first index that differs.

### 3. Lifecycle: [`ex3-lifecycle/`](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex3-lifecycle/src/test/java/com/example/testing/LifecycleTest.java)

```text
$ mvn test
...
@AfterAll    (once, static), instances created: 2
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.147 s -- in com.example.testing.LifecycleTest
```

The full printout is in the lifecycle section: two tests, two instances, and a fresh `Counter` from `@BeforeEach` for each.

### 4. Display names, nesting, disabling, tags: [`ex4-organizing/`](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex4-organizing/src/test/java/com/example/testing/PlaylistTest.java)

```text
$ mvn test
...
[INFO] Running A playlist
[WARNING] Tests run: 5, Failures: 0, Errors: 0, Skipped: 1, Time elapsed: 0.151 s -- in A playlist
$ mvn test -Dgroups=slow
...
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
$ mvn test -DexcludedGroups=slow
...
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 1
```

Surefire counts the nested tests under the outer class's display name (the tree is in the `@Nested` section). Tag filters reach into nested classes.

### 5. Parameterized tests: [`ex5-parameterized/`](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex5-parameterized/src/test/java/com/example/testing/GradesTest.java)

```text
$ mvn test
...
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.391 s -- in com.example.testing.GradesTest
```

Four methods become 17 tests: 3 leap years, 3 non-leap years (1900 and 2100 are divisible by 100 but not by 400), 8 grade-band edges and 3 out-of-range scores.

### 6. AssertJ: [`ex6-assertj/`](../../code/part-2-ecosystem/29-unit-testing-with-junit/ex6-assertj/src/test/java/com/example/testing/ShelfTest.java)

```text
$ mvn test
...
[WARNING] Tests run: 4, Failures: 0, Errors: 0, Skipped: 1, Time elapsed: 0.226 s -- in com.example.testing.ShelfTest
$ mvn test -Ddemo.failure=true
...
[ERROR] Tests run: 4, Failures: 1, Errors: 0, Skipped: 0
```

Lists, strings, numbers and exceptions (`assertThatThrownBy(...).isInstanceOf(...).hasMessage(...)`) checked with AssertJ chains; the demo's index-by-index report is shown in the AssertJ section.

---

## Recap

- A unit test calls one piece of code and checks the result automatically. JUnit 6 (current, Java 17+, one version number for everything) keeps JUnit 5's **Jupiter** API in `org.junit.jupiter.api`. Import `junit-bom` and depend on the `junit-jupiter` aggregator (API, params, engine) with `test` scope.
- Tests live in `src/test/java`, in the same package as the code; surefire runs classes named `*Test` (also `Test*`, `*Tests`, `*TestCase`) during `mvn test`.
- `@Test` plus `assertEquals(expected, actual)`. A failed assertion is a **failure**, any other exception an **error**; both fail the build. `mvn test -Dtest='Class#method'` runs a single test.
- `assertThrows` returns the exception; `assertAll` reports every failing check; doubles need a delta; messages can be `Supplier`s, built only on failure.
- `@BeforeAll`/`@AfterAll` (static, once) and `@BeforeEach`/`@AfterEach` (around every test); every test method gets a new instance of the test class.
- `@DisplayName` and `@Nested` turn a test class into a readable specification; `@Disabled` skips with a reason; `@Tag` enables `-Dgroups` / `-DexcludedGroups`.
- `@ParameterizedTest` with `@ValueSource`, `@CsvSource` or `@MethodSource` runs one method for many inputs, each counted as its own test. AssertJ's `assertThat(actual)...` is a fluent alternative with detailed messages.
- Good tests: Arrange-Act-Assert, one behaviour each, names that state the behaviour, edge cases at every boundary, independent and fast. Mocking (Mockito) comes with Spring testing in lesson 39.

---

<!-- nav -->
[← 28 — `pom.xml`, dependencies & the Maven lifecycle](28-pom-dependencies-and-lifecycle.md) · [📋 Roadmap](../ROADMAP.md) · [30 — Logging (SLF4J & Logback) →](30-logging-with-slf4j-and-logback.md)
<!-- /nav -->
