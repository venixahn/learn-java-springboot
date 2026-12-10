# 15 — Lambdas & functional interfaces

<!-- nav -->
[← 14 — Generics](14-generics.md) · [📋 Roadmap](../ROADMAP.md) · [16 — Streams →](16-streams.md)
<!-- /nav -->

> **Goal:** Pass behaviour around as a value: write **lambdas** and **method references**, know where their type comes from, use the ready-made interfaces in `java.util.function`, and put them to work on collections and in methods that take or return functions.

## From an anonymous class to a lambda

Lesson 10 previewed a functional interface and an anonymous class that implements it:

```java
@FunctionalInterface
interface Ex1Check {
    boolean test(int n);
}

Ex1Check step1 = new Ex1Check() {
    @Override
    public boolean test(int n) {
        return n > 10;
    }
};
```

Six lines, and only `n` and `n > 10` say anything. Everything else, the interface name, the method name, `public boolean`, can be worked out by the compiler from the variable's type, because `Ex1Check` has exactly **one** abstract method to implement. A **lambda expression** keeps just the parameters and the body, joined by an arrow `->`:

```java
Ex1Check step2 = (int n) -> {
    return n > 10;
};
Ex1Check step3 = n -> n > 10;
```

```mermaid
flowchart TB
    S1["Step 1: anonymous class<br/>new Ex1Check() with an @Override<br/>public boolean test(int n)<br/>and a body that returns n greater than 10"]
    S2["Step 2: lambda with a type and a block<br/>(int n) arrow { return n greater than 10; }"]
    S3["Step 3: short lambda<br/>n arrow n greater than 10"]
    S1 -- "drop: new Ex1Check(), @Override,<br/>public, boolean, the method name test" --> S2
    S2 -- "drop: the parameter type,<br/>the parentheses, the braces and return" --> S3
```

All three objects behave the same: `step1.test(42)`, `step2.test(42)` and `step3.test(42)` are all `true` ([Exercise 1](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex1AnonymousToLambda.java)). A lambda is still an **object** that implements `Ex1Check`; calling it means calling `test`.

### Syntax forms

| Form | Example | Notes |
|---|---|---|
| No parameters | `() -> "hello"` | the `()` is required |
| One parameter | `n -> n > 10` | parentheses optional |
| Several parameters | `(a, b) -> a + b` | parentheses required |
| Declared types | `(int a, int b) -> a + b` | all parameters typed, or none |
| `var` | `(var a, var b) -> a + b` | all `var`, or none |
| Expression body | `(a, b) -> a + b` | the value **is** the result, no `return` |
| Block body | `(a, b) -> { if (a > b) { return a; } return b; }` | braces, statements, and `return` for a value |

An expression body's value is returned (for a `void` method it is just evaluated: `s -> System.out.println(s)`). Statements such as `if` or local variables need a block body, where `return` works as in a method.

---

## Where a lambda's type comes from

A lambda on its own has no type. `x -> x * 2` could work on `int`s, `long`s or `double`s. The compiler decides from the **target type**: the type of the variable it is assigned to, the parameter it is passed to, the return type it is returned from, or a cast. That target must be a **functional interface**, and its single abstract method fixes the parameter types and the return type:

```java
Ex2IntOp doubler = x -> x * 2;        // interface Ex2IntOp  { int apply(int x); }
Ex2TextOp shout = x -> x + "!";       // interface Ex2TextOp { String apply(String x); }

doubler.apply(21)                     // 42
shout.apply("hi")                     // hi!
```

In the first line `x` is an `int` and `*` is multiplication; in the second, `x` is a `String` and `+` is concatenation. Same shape of text, two different types.

```mermaid
flowchart LR
    L["lambda<br/>x arrow x * 2"] --> T{"what is the<br/>target type?"}
    T -- "Ex2IntOp variable<br/>or parameter" --> OK["x is an int,<br/>result must be an int:<br/>compiles"]
    T -- "Object" --> E1["error: Object is not<br/>a functional interface"]
    T -- "interface with two<br/>abstract methods" --> E2["error: not a<br/>functional interface"]
    T -- "var: no target" --> E3["error: cannot infer type<br/>for local variable"]
```

`Object` is a class, not a functional interface, so it is not a valid target ([Exercise 2](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex2TargetType.java)):

```text
Ex2TargetType.java:41: error: incompatible types: Object is not a functional interface
        Object o = x -> x + "?";
                   ^
1 error
```

An interface with two abstract methods fails too, because the compiler couldn't tell which method the lambda implements:

```text
Ex2TargetType.java:36: error: incompatible types: Ex2Shape is not a functional interface
        Ex2Shape s = () -> 1.0;
                     ^
    multiple non-overriding abstract methods found in interface Ex2Shape
1 error
```

And `var f = x -> x * 2;` gives `error: cannot infer type for local variable f` with the hint `(lambda expression needs an explicit target-type)`. A cast supplies the missing target: `Object o = (Ex2TextOp) x -> x + "?";` compiles, and `o instanceof Ex2TextOp` is `true`. (`@FunctionalInterface` is optional: it only makes javac check the one-method rule at the interface itself, lesson 10.)

---

## The standard functional interfaces

Writing `Ex2IntOp`, `Ex2TextOp`, `Ex1Check` for every case would get old fast. The package `java.util.function` already has generic interfaces (lesson 14) for the common shapes. Learn these seven and you can read most lambda code:

| Interface | Abstract method | Shape | Example |
|---|---|---|---|
| `Function<T, R>` | `R apply(T t)` | T to R | `Function<String, Integer> length = s -> s.length();` |
| `BiFunction<T, U, R>` | `R apply(T t, U u)` | (T, U) to R | `BiFunction<String, Integer, String> repeat = (s, n) -> s.repeat(n);` |
| `Predicate<T>` | `boolean test(T t)` | T to boolean | `Predicate<String> isLong = s -> s.length() > 5;` |
| `Consumer<T>` | `void accept(T t)` | T to nothing | `Consumer<String> printer = s -> System.out.println(s);` |
| `Supplier<T>` | `T get()` | nothing to T | `Supplier<String> greeting = () -> "hello";` |
| `UnaryOperator<T>` | `T apply(T t)` | T to T | `UnaryOperator<String> upper = s -> s.toUpperCase();` |
| `BinaryOperator<T>` | `T apply(T t1, T t2)` | (T, T) to T | `BinaryOperator<Integer> plus = (a, b) -> a + b;` |

`UnaryOperator<T>` is just a `Function<T, T>`, and `BinaryOperator<T>` a `BiFunction<T, T, T>`: they extend those interfaces. Each method name matters, because that is what you call: `length.apply("lambda")` is `6`, `isLong.test("java")` is `false`, `greeting.get()` is `"hello"`, `printer.accept(...)` prints.

Generics only work with reference types, so `Predicate<Integer>` boxes every `int` (lesson 14). For primitives there are **specializations** such as `IntPredicate` (`boolean test(int)`), `IntFunction<R>`, `ToIntFunction<T>`, `IntUnaryOperator` and `IntBinaryOperator`, plus `Long...` and `Double...` versions; same idea, no boxing.

### Composing functions

These interfaces have **default methods** (lesson 10) that build a new function out of existing ones, without running anything yet:

```java
Function<Integer, Integer> plusOne = x -> x + 1;
Function<Integer, Integer> times10 = x -> x * 10;

plusOne.andThen(times10).apply(4)    // 50: first plusOne, then times10
plusOne.compose(times10).apply(4)    // 41: first times10, then plusOne
Function.<String>identity().apply("same")   // same: returns its input
```

```mermaid
flowchart LR
    subgraph A["plusOne.andThen(times10)"]
        a1["4"] --> a2["plusOne<br/>5"] --> a3["times10<br/>50"]
    end
    subgraph C["plusOne.compose(times10)"]
        c1["4"] --> c2["times10<br/>40"] --> c3["plusOne<br/>41"]
    end
```

`andThen` reads left to right, in the order things happen; `compose` is the mathematical f(g(x)). The output type can change along the way: `length.andThen(times10).apply("abc")` is `30`. `Function.identity()` is the "do nothing" function, useful where an API wants a function but you have nothing to change.

Predicates combine like boolean operators:

| Method | Meaning |
|---|---|
| `p.and(q)` | both pass (short-circuit, like `&&`) |
| `p.or(q)` | at least one passes (like `\|\|`) |
| `p.negate()` | the opposite of `p` |
| `Predicate.not(p)` | static version of `negate`, handy with method references |

With `isLong` (more than 5 characters) and `startsWithJ`, `isLong.and(startsWithJ)` accepts only `"JavaScript"` out of `Java`, `JavaScript`, `Python`, `Go`, and `isLong.negate().or(startsWithJ)` rejects only `"Python"`. `Consumer` has `andThen` too, which runs both consumers in order ([Exercise 3](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex3CoreInterfaces.java)).

---

## Method references

Many lambdas just call one existing method and pass their parameters along: `s -> s.toUpperCase()`, `s -> Integer.parseInt(s)`. A **method reference** names that method with `::` instead:

```java
Function<String, Integer> parseL = s -> Integer.parseInt(s);
Function<String, Integer> parseR = Integer::parseInt;       // same thing
```

There are four kinds. They differ in where the object comes from:

| Kind | Method reference | Equivalent lambda | Target used in Ex4 |
|---|---|---|---|
| Static method | `Integer::parseInt` | `s -> Integer.parseInt(s)` | `Function<String, Integer>` |
| Bound instance (a specific object) | `prefix::concat` | `s -> prefix.concat(s)` | `Function<String, String>` |
| Unbound instance (any object of a type) | `String::toUpperCase` | `s -> s.toUpperCase()` | `Function<String, String>` |
| | `String::startsWith` | `(s, p) -> s.startsWith(p)` | `BiFunction<String, String, Boolean>` |
| Constructor | `ArrayList::new` | `() -> new ArrayList<>()` | `Supplier<List<String>>` |
| | `StringBuilder::new` | `s -> new StringBuilder(s)` | `Function<String, StringBuilder>` |

The two instance kinds look alike but work differently:

- **Bound**, `object::method`: the object is fixed when the reference is created. `prefix::concat` always calls `concat` on that one string `"Mr. "`, so `greetR.apply("Bean")` is `Mr. Bean`. `System.out::println` is bound too: `System.out` is the object.
- **Unbound**, `Type::method` for an instance method: the object is the **first argument** of the call. `String::toUpperCase` as a `Function<String, String>` calls `s.toUpperCase()` on whatever `s` it is given; `String::startsWith` as a `BiFunction` calls `s.startsWith(p)`.

For constructors, the target type picks which one: a `Function<String, StringBuilder>` takes one `String`, so `StringBuilder::new` calls `new StringBuilder(String)`.

A method reference is never required; it is a shorter way to write a lambda that only forwards. When a lambda does any extra work (`s -> s.trim().length()`), keep the lambda.

---

## Capturing variables

A lambda can use local variables of the method around it. Here `greeting` is **captured**:

```java
String greeting = "Hello";
Supplier<String> hello = () -> greeting + ", world";
hello.get()                           // Hello, world
```

The rule: a captured local must be **final** or **effectively final**, meaning it is never assigned again after its initialization. Adding `greeting = "Hi";` after the lambda breaks it ([Exercise 5](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex5Capturing.java)):

```text
Ex5Capturing.java:32: error: local variables referenced from a lambda expression must be final or effectively final
        Supplier<String> hello = () -> greeting + ", world";
                                       ^
1 error
```

### Why the rule exists

A local variable lives in its method's stack frame (lesson 05), which is popped when the method returns. A lambda can live much longer: `makeLater()` returns `() -> "code " + code + ...`, and the caller runs it after `makeLater`'s frame, and its `code`, are gone. So the lambda object can't point back to the variable; it gets its own **copy of the value** when it is created:

```mermaid
flowchart LR
    subgraph Frame["makeLater's frame (popped on return)"]
        code["code = 7"]
    end
    subgraph Heap["Heap"]
        lam["lambda object<br/>captured copy: code = 7"]
    end
    code -- "value copied when<br/>the lambda is created" --> lam
    later["later = ➜<br/>(in main)"] --> lam
```

If the local could still change afterwards, the copy and the variable would silently disagree. Requiring "effectively final" means there is only ever one value, so the copy can't be stale.

Two practical consequences:

- A **for-each** variable is a fresh variable each round, so `for (String w : list) { tasks.add(() -> "task " + w); }` is fine. A classic `for` counter is changed by `i++`, so capturing `i` is the same error; copy it into a new local first (`int copy = i;`).
- The rule is about the **variable**, not the object. A captured reference to a list, a `StringBuilder` or an array may be used to change that object. [Exercise 7](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex7HigherOrder.java) counts calls in an `int[] calls = {0}` this way. It works, but a lambda that quietly changes outside state is harder to follow; use it sparingly.

**Fields** are not copied. A lambda in an instance method reaches a field through `this`, like any code in that method, so `clicks++` inside a lambda is allowed.

### `this` in a lambda vs an anonymous class

A lambda does not create a new scope for `this`: inside it, `this` means the **enclosing object**. An anonymous class is a real class with its own objects, so `this` inside it means the anonymous object:

```java
void compareThis() {
    Runnable lambda = () -> System.out.println("lambda    this = " + this);
    Runnable anonymous = new Runnable() {
        public void run() { System.out.println("anonymous this = " + this); }
        public String toString() { return "the anonymous Runnable"; }
    };
    ...
}
```

The lambda prints `the Ex5Capturing object` (the enclosing object's `toString`), the anonymous class `the anonymous Runnable`. `Runnable` (from `java.lang`, `void run()`) is the classic "a piece of code to run later" interface. In a `static` method there is no `this` at all, inside a lambda or out.

---

## Lambdas with collections

The collections from lesson 13 have methods that take one of these interfaces. They do the loop for you; the lambda says what to do for each element ([Exercise 6](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex6CollectionLambdas.java)):

| Method | Takes | Does |
|---|---|---|
| `list.forEach(action)` | `Consumer<T>` | calls `action` for every element, in order |
| `list.removeIf(test)` | `Predicate<T>` | removes every element that passes `test` |
| `list.replaceAll(op)` | `UnaryOperator<T>` | replaces every element with `op.apply(element)` |
| `map.forEach(action)` | `BiConsumer<K, V>` | calls `action(key, value)` for every entry |
| `map.computeIfAbsent(key, f)` | `Function<K, V>` | if `key` is missing, stores `f.apply(key)`; returns the value now in the map |
| `map.merge(key, value, f)` | `BiFunction<V, V, V>` | if `key` is missing, stores `value`; otherwise stores `f.apply(old, value)` |

```java
List<String> words = new ArrayList<>(List.of("apple", "", "kiwi", "plum", " ", "fig", "pear"));
words.removeIf(String::isBlank);              // drops "" and " "
words.replaceAll(w -> w.toUpperCase());
words.forEach(w -> System.out.print("[" + w + "]"));   // [APPLE][KIWI][PLUM][FIG][PEAR]
```

`merge` turns a counting loop into one line, and `computeIfAbsent` a grouping loop:

```java
Map<Character, Integer> counts = new TreeMap<>();
for (char c : "mississippi".toCharArray()) {
    counts.merge(c, 1, Integer::sum);         // first time: 1, then old + 1
}
// counts: (i 4)(m 1)(p 2)(s 4)

Map<Integer, List<String>> byLength = new TreeMap<>();
for (String w : words) {
    byLength.computeIfAbsent(w.length(), len -> new ArrayList<>()).add(w);
}
// {3=[FIG], 4=[KIWI, PLUM, PEAR], 5=[APPLE]}
```

Without `computeIfAbsent` you would write the usual "get, check for `null`, create and put" steps by hand. Here the function runs only for a new key; for `PLUM` and `PEAR` the list made for `KIWI` comes back and they are added to it.

### Comparator chains

Lesson 13 sorted with `Comparator`. Its static and default methods take functions too, so a sort order can be built from **key extractors**, usually method references to record accessors:

```java
record Ex6Book(String title, String author, int year) { }

books.sort(Comparator.comparing(Ex6Book::author)        // first by author
        .thenComparing(Ex6Book::year));                  // ties: by year

books.sort(Comparator.comparingInt(Ex6Book::year).reversed());   // newest first
```

```mermaid
flowchart LR
    B["two books"] --> K1{"compare<br/>author()"}
    K1 -- "different" --> R1["that decides"]
    K1 -- "equal" --> K2{"compare<br/>year()"}
    K2 --> R2["that decides"]
    R1 -.-> REV["only if .reversed() follows:<br/>flip the final answer"]
    R2 -.-> REV
```

`comparingInt` avoids boxing the `int` key. `reversed()` reverses **everything before it** in the chain, so `comparing(Ex6Book::author).reversed().thenComparing(Ex6Book::title)` sorts authors Z to A but titles A to Z. To reverse just one key, pass a second comparator: `.thenComparing(Expense::cents, Comparator.reverseOrder())`, as the full example does.

A trap: the lambda form of the newest-first line doesn't compile.

```text
Ex6CollectionLambdas.java:58: error: cannot find symbol
        books.sort(Comparator.comparingInt(b -> b.year()).reversed());
                                                 ^
  symbol:   method year()
  location: variable b of type Object
1 error
```

`Comparator.comparingInt(...)` is the receiver of `.reversed()`, and a receiver expression gets **no** target type from `books.sort(...)`, so javac works out `T` from the arguments alone. An untyped lambda gives no clue there, so `T` becomes `Object`. The method reference `Ex6Book::year` names the type itself; so does a typed lambda, `(Ex6Book b) -> b.year()`.

---

## Higher-order functions

A **higher-order function** is a method that takes a function as a parameter, returns one, or both. You have been calling them all along (`removeIf`, `andThen`, `Comparator.comparing`); writing your own is just as easy ([Exercise 7](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex7HigherOrder.java)).

**Returning a function.** Each call makes a new lambda that captured its own `factor`:

```java
static IntUnaryOperator makeMultiplier(int factor) {
    return x -> x * factor;
}

IntUnaryOperator triple = makeMultiplier(3);
IntUnaryOperator tenTimes = makeMultiplier(10);
triple.applyAsInt(7)                        // 21
tenTimes.applyAsInt(7)                      // 70
```

```mermaid
flowchart LR
    M3["makeMultiplier(3)"] --> L3["lambda object<br/>x arrow x * factor<br/>captured factor = 3"]
    M10["makeMultiplier(10)"] --> L10["lambda object<br/>x arrow x * factor<br/>captured factor = 10"]
    t["triple = ➜"] --> L3
    ten["tenTimes = ➜"] --> L10
```

**Taking a function.** `retry` doesn't know what it is retrying; the caller passes the work as a `Supplier`:

```java
static <T> T retry(int attempts, Supplier<T> action) {
    RuntimeException last = null;
    for (int i = 1; i <= attempts; i++) {
        try {
            return action.get();
        } catch (RuntimeException e) {
            System.out.println("  attempt " + i + " failed: " + e.getMessage());
            last = e;
        }
    }
    throw last;
}
```

`retry(2, () -> Integer.parseInt("twelve"))` prints two failed attempts and then throws the last `NumberFormatException` (lesson 12). Note that `Integer.parseInt("twelve")` is **not** evaluated at the call site: the lambda is passed as an object, and `retry` decides when, and how often, to run it. That delay is a large part of why passing functions is useful.

A method can also take a function and return a new one, like `twice(f)` returning `x -> f.apply(f.apply(x))`, and a lambda can return a lambda: `Function<Integer, Function<Integer, Integer>> adder = a -> b -> a + b;` gives `adder.apply(2).apply(5)` = `7`.

---

## Lambdas aren't magic

For an anonymous class, javac writes a real class file, `Ex1AnonymousToLambda$1.class`. For a lambda it doesn't. It moves the body into a hidden private method in the same class (`javap -p` lists `private static boolean lambda$main$0(int);` for `step2` and `lambda$main$1(int)` for `step3`), and at the spot where the lambda appears it emits an **`invokedynamic`** instruction. The first time that instruction runs, the JVM creates a small class implementing `Ex1Check` that calls `lambda$main$1`, so `step3.getClass().getName()` begins with `Ex1AnonymousToLambda$$Lambda`, followed by a JVM-made suffix. In short: a lambda is an ordinary object of a class generated at run time, which is why it can be stored, passed and returned like any other object.

---

## Full example

### [`ExpenseReport.java`](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/ExpenseReport.java)

A list of `record Expense(String person, String category, int cents)`. The program drops zero entries with `removeIf`, counts with a higher-order `select(list, predicate)` and composed predicates, totals per person with `merge` and collects categories with `computeIfAbsent`, sorts with a comparator chain, and formats money with a `Function<Integer, String>` constant. The two lines worth a second look are `isBig.and(isFood.negate())` and the sort, `Comparator.comparing(Expense::category).thenComparing(Expense::cents, Comparator.reverseOrder())`:

```text
food:         3
big:          4
big, no food: 3
Ana spent 95.49 on [food, travel, office]
Ben spent 110.00 on [travel, food]
Cleo spent 7.80 on [food]
by category, biggest first:
  food    Ben      21.00
  food    Ana      12.50
  food    Cleo      7.80
  office  Ana      39.99
  travel  Ben      89.00
  travel  Ana      43.00
biggest single expense: BEN!
```

The totals come out in name order because they are in a `TreeMap`. Money is formatted with integer arithmetic (`"%d.%02d"`), so the `.` doesn't depend on your locale. The last line uses `Collections.max` with a comparator, and a `Function` chain `Expense::person` then `String::toUpperCase` then `s -> s + "!"`.

The loops in this lesson, filtering a list, counting, grouping into a map, are exactly what **streams** do in one pipeline of lambdas. That is lesson 16.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/15-lambdas-and-functional-interfaces/`](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/). Compile and run it from there:

```bash
cd code/part-1-core-java/15-lambdas-and-functional-interfaces
javac -d out *.java
java -cp out ExpenseReport
java -cp out Ex1AnonymousToLambda      # ...and so on for each class
```

### 1. From anonymous class to lambda: [`Ex1AnonymousToLambda.java`](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex1AnonymousToLambda.java)

```text
5: false false false
42: true true true
hello
5 5 5 3
anonymous class: Ex1AnonymousToLambda$1
lambda class:    Ex1AnonymousToLambda$$Lambda...
```

The three steps give the same answers, and the syntax forms (no parameters, typed, `var`, block body) all work. The anonymous class has a compiled name; the lambda's class is made at run time (its suffix varies, so the program prints only the start).

### 2. Target types: [`Ex2TargetType.java`](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex2TargetType.java)

```text
42 hi!
9
true
really?
```

The same lambda text becomes an `int` function or a `String` function depending on its target, a method parameter is a target too, and a cast gives a lambda a target when the variable is `Object`. The header shows the `Object`, two-method interface and `var` errors.

### 3. The core interfaces: [`Ex3CoreInterfaces.java`](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex3CoreInterfaces.java)

```text
apply:  6
apply:  ababab
test:   true false
  got a value
get:    hello
apply:  QUIET 5
test:   true false
plusOne.andThen(times10): 50
plusOne.compose(times10): 41
length.andThen(times10):  30
identity:                 same
Java       long and J: false  short or J: true
JavaScript long and J: true   short or J: true
Python     long and J: false  short or J: false
Go         long and J: false  short or J: true
not blank: false true
  got x
  and again x
```

One lambda for each of the seven interfaces plus `IntPredicate`, then `andThen` versus `compose`, predicate `and`/`or`/`negate`/`not`, and a `Consumer` chain.

### 4. Method references: [`Ex4MethodReferences.java`](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex4MethodReferences.java)

```text
static:      42 42
bound:       Mr. Bean / Mr. Bean
unbound:     ABC ABC true true
constructor: [] [first] cba
log:         one two
  "a" empty? false
  "" empty? true
  "b" empty? false
x
y
```

Each kind of method reference next to its lambda, with identical results. The bound `log::append` keeps appending to the one `StringBuilder` it was created with.

### 5. Capturing and `this`: [`Ex5Capturing.java`](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex5Capturing.java)

```text
Hello, world
code 7 outlived makeLater()
task a, task b, task c, number 0, number 1
lambda    this = the Ex5Capturing object
lambda    this = the Ex5Capturing object
anonymous this = the anonymous Runnable
clicks = 2
```

A captured value outlives its method, for-each variables and copied counters can be captured, a lambda may change a field, and `this` differs between a lambda and an anonymous class. The header shows both "effectively final" errors.

### 6. Lambdas with collections: [`Ex6CollectionLambdas.java`](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex6CollectionLambdas.java)

```text
[APPLE][KIWI][PLUM][FIG][PEAR]
(i 4)(m 1)(p 2)(s 4)
{3=[FIG], 4=[KIWI, PLUM, PEAR], 5=[APPLE]}
by author, then year: Austen 1813, Austen 1815, Austen 1817, Gibson 1984, Herbert 1965
newest first: 1984 Neuromancer, 1965 Dune, 1817 Persuasion, 1815 Emma, 1813 Pride and Prejudice
author Z to A, then title: Herbert Dune, Gibson Neuromancer, Austen Emma, Austen Persuasion, Austen Pride and Prejudice
```

`removeIf`, `replaceAll`, `forEach`, `merge` and `computeIfAbsent` replace hand-written loops, and three comparator chains sort the same records; a `Function` parameter chooses how `print` labels each book. In the last sort, `reversed()` flips only the author order; the titles stay A to Z.

### 7. Higher-order functions: [`Ex7HigherOrder.java`](../../code/part-1-core-java/15-lambdas-and-functional-interfaces/Ex7HigherOrder.java)

```text
triple(7) = 21, tenTimes(7) = 70
triple then tenTimes: 60
hey!! 81
longer than 4: 3
contains 'l':  4
  attempt 1 failed: not ready (call 1)
  attempt 2 failed: not ready (call 2)
connected on call 3
  attempt 1 failed: For input string: "twelve"
  attempt 2 failed: For input string: "twelve"
gave up: For input string: "twelve"
adder.apply(2).apply(5) = 7
```

`makeMultiplier` and `longerThan` return functions, `twice`, `countIf` and `retry` take them, and `adder` is a lambda that returns a lambda. `retry` succeeds on the third call in the first case and rethrows the last exception in the second.

## Recap

- A **lambda** `params -> body` is a short way to implement a **functional interface** (one abstract method). It replaces most anonymous classes.
- A lambda gets its type from its **target**: a variable, parameter, return type or cast of a functional interface type. `Object`, an interface with two abstract methods, or `var` give `error: ... is not a functional interface` or `cannot infer type`.
- `java.util.function` has the standard shapes: `Function`, `BiFunction`, `Predicate`, `Consumer`, `Supplier`, `UnaryOperator`, `BinaryOperator`, plus primitive versions like `IntPredicate`. Combine them with `andThen`, `compose`, `and`, `or`, `negate`, and use `Function.identity()` for "no change".
- **Method references** come in four kinds: `Integer::parseInt` (static), `prefix::concat` (bound), `String::toUpperCase` (unbound: the first argument is the object), `ArrayList::new` (constructor).
- A lambda may capture only **effectively final** locals, because it keeps a copy of the value. Fields are reached through `this`, and in a lambda `this` is the enclosing object, not the lambda.
- Collections take lambdas: `forEach`, `removeIf`, `replaceAll`, `Map.forEach`, `computeIfAbsent`, `merge`. `Comparator.comparing(...).thenComparing(...).reversed()` builds sort orders from accessors.
- **Higher-order functions** take or return functions; a passed lambda runs only when, and as often as, the receiving method decides.
- Lambdas compile to a private method plus an `invokedynamic`; at run time they are ordinary objects. Streams (lesson 16) build on all of this.

---

<!-- nav -->
[← 14 — Generics](14-generics.md) · [📋 Roadmap](../ROADMAP.md) · [16 — Streams →](16-streams.md)
<!-- /nav -->
