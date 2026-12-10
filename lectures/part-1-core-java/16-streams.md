# 16 — Streams

<!-- nav -->
[← 15 — Lambdas & functional interfaces](15-lambdas-and-functional-interfaces.md) · [📋 Roadmap](../ROADMAP.md) · [17 — `Optional` & null handling →](17-optional-and-null-handling.md)
<!-- /nav -->

> **Goal:** Describe "what to compute" over a collection as a pipeline of lambdas (filter, map, sort, group, sum), understand that the pipeline is lazy and runs element by element, and collect the results into lists, maps and strings without the classic stream traps.

## What a stream is

Lesson 15 ended with loops that filter, count and group. A **stream** (`java.util.stream.Stream<T>`) expresses the same jobs as a chain of method calls, each taking a lambda. The job from [Exercise 1](../../code/part-1-core-java/16-streams/Ex1LoopVsStream.java): the names of students who passed, in upper case, sorted.

```java
List<String> loopResult = new ArrayList<>();       // loop: say HOW
for (Ex1Student s : students) {
    if (s.score() >= 60) {
        loopResult.add(s.name().toUpperCase());
    }
}
Collections.sort(loopResult);

List<String> streamResult = students.stream()       // stream: say WHAT
        .filter(s -> s.score() >= 60)
        .map(s -> s.name().toUpperCase())
        .sorted()
        .toList();                                   // [AVA, MIA, SAM] both ways
```

The loop manages a result list, a condition and a sort call by hand. The stream reads top to bottom like the sentence: keep the passes, take the upper-case name, sort, make a list.

A stream is **not a collection**. It stores no elements of its own; it is a pipeline that data flows through once. Every pipeline has three parts:

```mermaid
flowchart LR
    S["source<br/>students.stream()"] --> F["filter(...)"]
    F --> M["map(...)"]
    M --> O["sorted()"]
    O --> T["terminal operation<br/>toList()"]
    T --> R["a result:<br/>List, number, Map,<br/>String, boolean, or nothing"]
    subgraph Mid["intermediate operations: each returns a new Stream"]
        F
        M
        O
    end
```

- A **source** creates the stream: `list.stream()`, `Stream.of(...)`, and others below.
- **Intermediate operations** (`filter`, `map`, `sorted`, ...) each return a new `Stream`, which is why they chain.
- One **terminal operation** (`toList`, `count`, `forEach`, `collect`, ...) produces the result and finishes the stream.

The source is left alone: after the pipeline, `students` still has its 5 records in their original order. Streams live in `java.util.stream`, so the code files import `java.util.stream.Collectors`, `IntStream` and so on; `list.stream()` itself needs no import.

---

## Laziness: nothing runs until the terminal operation

Intermediate operations don't do any work. They only record what *should* happen. [Exercise 2](../../code/part-1-core-java/16-streams/Ex2Laziness.java) puts a print inside each lambda:

```java
Stream<String> pipeline = List.of("kiwi", "apple", "fig", "banana", "plum").stream()
        .filter(w -> { System.out.println("  filter " + w); return w.length() > 3; })
        .map(w -> { System.out.println("  map    " + w); return w.toUpperCase(); });
System.out.println("pipeline built, nothing printed yet");
List<String> result = pipeline.toList();
```

```text
pipeline built, nothing printed yet
  filter kiwi
  map    kiwi
  filter apple
  map    apple
  filter fig
  filter banana
  map    banana
  filter plum
  map    plum
result [KIWI, APPLE, BANANA, PLUM]
```

Two things show here. First, building the pipeline printed nothing; the work started only at `toList()`. Second, the order is **not** "filter everything, then map everything". Each element travels down the whole pipeline before the next one starts, and `fig` never reaches `map` because `filter` dropped it:

```mermaid
flowchart TB
    subgraph E1["element 1"]
        K1["kiwi"] --> K2["filter: keep"] --> K3["map: KIWI"] --> K4["into the list"]
    end
    subgraph E2["element 2"]
        A1["apple"] --> A2["filter: keep"] --> A3["map: APPLE"] --> A4["into the list"]
    end
    subgraph E3["element 3"]
        F1["fig"] --> F2["filter: drop"]
    end
    E1 --> E2 --> E3 --> More["banana, plum ..."]
```

(`sorted` is the exception: it must see every element before it can pass on the first one, so it collects them all, sorts, and then continues.)

### Short-circuiting

Because elements flow one at a time, some terminal operations can stop as soon as they know the answer. `peek(action)` is an intermediate operation that runs an action on each element passing by, which makes it handy for watching a pipeline:

```java
words.stream()
        .peek(w -> System.out.println("  saw " + w))
        .filter(w -> w.length() > 4)
        .findFirst()                  // saw kiwi, saw apple, then stops
        .orElse("none");              // "apple"
```

`banana`, `fig` and `plum` are never looked at. `findFirst` returns an `Optional<String>`, a box that may be empty (here `Optional[apple]`); `.orElse("none")` unpacks it with a fallback. `Optional` gets its own lesson (17). Short-circuiting works the same way for `anyMatch(w -> w.equals("fig"))`, which stops at the third word, and for `allMatch` and `noneMatch`, which stop at the first element that settles the answer. `limit(n)` short-circuits too, which makes even an **endless** stream usable:

```java
Stream.iterate(1, n -> n * 2)     // 1, 2, 4, 8, ... with no end
        .limit(10)
        .toList();                // [1, 2, 4, 8, 16, 32, 64, 128, 256, 512]
```

Without the `limit`, `toList()` would keep collecting until memory ran out.

---

## The core operations

### `filter`, `map`, `distinct`, `sorted`, `limit`, `skip`

All of these take a stream and return a stream. On `nums = [5, 3, 8, 3, 1, 8, 9, 2]` ([Exercise 3](../../code/part-1-core-java/16-streams/Ex3CoreOps.java)):

| Operation | Takes | Does | Result |
|---|---|---|---|
| `filter(n -> n % 2 == 0)` | `Predicate<T>` | keeps elements that pass | `[8, 8, 2]` |
| `map(n -> n * 10)` | `Function<T, R>` | replaces each element | `[50, 30, 80, 30, 10, 80, 90, 20]` |
| `distinct()` | | drops repeats (using `equals`) | `[5, 3, 8, 1, 9, 2]` |
| `sorted()` | | natural order (lesson 13) | `[1, 2, 3, 3, 5, 8, 8, 9]` |
| `sorted(Comparator.reverseOrder())` | `Comparator<T>` | any order | `[9, 8, 8, 5, 3, 3, 2, 1]` |
| `skip(2).limit(3)` | `long` | skip the first 2, keep 3 | `[8, 3, 1]` |

`map` may change the element type: `words.stream().map(String::length)` turns a `Stream<String>` into a `Stream<Integer>`. Every lambda here is one of lesson 15's functional interfaces, so method references work wherever a lambda does, and comparator chains like `Comparator.comparingInt(Sale::totalCents).reversed()` plug straight into `sorted`.

### `flatMap`: one element to many

`map` makes exactly one output per input. When each element *contains* several values, `map` gives a stream of lists, and **`flatMap`** flattens them into one stream. The function given to `flatMap` must return a stream:

```java
record Ex3Team(String name, List<String> members) { }

teams.stream().map(Ex3Team::members).toList();              // [[Ana, Ben], [Cleo], [Dan, Eve, Ana]]
teams.stream().flatMap(t -> t.members().stream()).toList(); // [Ana, Ben, Cleo, Dan, Eve, Ana]
```

```mermaid
flowchart LR
    T1["red: [Ana, Ben]"] --> FM["flatMap:<br/>each team gives a stream<br/>of its members"]
    T2["blue: [Cleo]"] --> FM
    T3["green: [Dan, Eve, Ana]"] --> FM
    FM --> O["one stream:<br/>Ana, Ben, Cleo, Dan, Eve, Ana"]
    O --> D["distinct().count()<br/>5"]
```

### Terminal operations: `count`, `forEach`, `reduce`

`count()` returns a `long`. `forEach(action)` runs an action per element and returns nothing. **`reduce`** folds all elements into one value by applying a `BinaryOperator` again and again:

```java
nums.stream().reduce(0, (a, b) -> a + b)      // 39: ((((0 + 5) + 3) + 8) + ...
nums.stream().reduce(1, (a, b) -> a * b)      // 51840
nums.stream().reduce(Integer::max)            // Optional[9]
List.<Integer>of().stream().reduce(Integer::max)   // Optional.empty
```

With a starting value (the **identity**, `0` for `+`, `1` for `*`) the result is a plain `Integer`; an empty stream simply gives the identity. Without one, an empty stream has no answer, so the result is an `Optional`. For sums and maximums there are simpler tools, next.

---

## Number streams: `IntStream` and friends

`Stream<Integer>` holds boxed `Integer`s (lesson 13), and it has no `sum()`. A generic `Stream<T>` can't know how to add a `T`:

```text
Ex4NumberStreams.java:26: error: cannot find symbol
        int total = prices.stream().sum();
                                   ^
  symbol:   method sum()
  location: interface Stream<Integer>
1 error
```

The fix is to switch to an **`IntStream`**, a stream of plain `int`s, with `mapToInt` ([Exercise 4](../../code/part-1-core-java/16-streams/Ex4NumberStreams.java)). It has the number methods:

```java
int total = prices.stream().mapToInt(Integer::intValue).sum();   // 959
int units = sales.stream().mapToInt(Sale::units).sum();          // from records, the common case

int[] temps = {12, 17, 9, 21, 15};
Arrays.stream(temps).average()        // OptionalDouble[14.8]
Arrays.stream(temps).max()            // OptionalInt[21]
Arrays.stream(temps).summaryStatistics()
// IntSummaryStatistics{count=5, sum=74, min=9, average=14.800000, max=21}
```

```mermaid
flowchart LR
    S["Stream of T<br/>(objects)"] -- "mapToInt(f)" --> I["IntStream<br/>(plain int)"]
    I -- "boxed() or<br/>mapToObj(f)" --> S
    I --> R["sum, average, max, min,<br/>summaryStatistics"]
```

`LongStream` and `DoubleStream` (with `mapToLong`, `mapToDouble`) work the same way. `sum()` of an empty stream is just `0`, but there is no average or maximum of nothing, so `average()` returns an **`OptionalDouble`** and `max()` an **`OptionalInt`**:

```java
OptionalDouble none = IntStream.empty().average();   // OptionalDouble.empty
none.orElse(0)                                       // 0.0
none.getAsDouble()                                   // throws java.util.NoSuchElementException: No value present
```

`orElse(fallback)` is the safe way to unpack. These are the primitive cousins of `Optional<T>`, which lesson 17 covers in full. The `average=14.800000` above comes from `IntSummaryStatistics.toString`, which formats with `%f` and so depends on the locale (a German locale prints `14,800000`).

---

## Creating streams

| Source | Gives | Example result |
|---|---|---|
| `list.stream()`, `set.stream()` | `Stream<T>` over any collection | |
| `Stream.of("x", "y", "z")` | `Stream<String>` from values | |
| `Arrays.stream(array)` | `Stream<T>`, or `IntStream` for an `int[]` | |
| `IntStream.range(0, 5)` | `0` to `4` (end excluded, like a `for` loop) | `[0, 1, 2, 3, 4]` |
| `IntStream.rangeClosed(1, 5)` | `1` to `5` (end included) | `IntStream.rangeClosed(1, 100).sum()` is `5050` |
| `"banana".chars()` | `IntStream` of the `char` values | `.filter(c -> c == 'a').count()` is `3` |
| `Stream.iterate(seed, next)` | endless: seed, next(seed), ... | needs a `limit` |

`String.chars()` gives `int`s, not `char`s: `"banana".chars().findFirst().getAsInt()` is `98`, the code of `'b'`. A map has no `stream()`; stream one of its views instead, for example `map.entrySet().stream()`. To print or collect an `IntStream` as a list, box it first: `IntStream.range(0, 5).boxed().toList()`.

---

## Collecting the results

`toList()` (Java 16) is the shortest way to finish a pipeline. For everything else there is `collect(collector)`, with ready-made collectors in the class **`Collectors`** ([Exercise 5](../../code/part-1-core-java/16-streams/Ex5Collectors.java)).

### Lists and sets

```java
List<String> fixed = books.stream().map(Ex5Book::title).toList();                         // unmodifiable
List<String> growable = books.stream().map(Ex5Book::title).collect(Collectors.toList());   // an ArrayList today
Set<String> authors = books.stream().map(Ex5Book::author).collect(Collectors.toSet());    // a HashSet today
```

`fixed.add("Kindred")` throws `java.lang.UnsupportedOperationException`, like `List.of` (lesson 13); `growable.add("Kindred")` works. The specification of `Collectors.toList()` and `toSet()` promises nothing about mutability, so when you really need a modifiable `ArrayList` or a sorted set, say so: `Collectors.toCollection(ArrayList::new)` or `Collectors.toCollection(TreeSet::new)`. As with any `HashSet`, `toSet()` has unspecified order.

### `toMap` and duplicate keys

`Collectors.toMap(keyFunction, valueFunction)` builds a `Map` (a `HashMap` in practice, order unspecified):

```java
books.stream().collect(Collectors.toMap(Ex5Book::title, Ex5Book::pages));
// {Ubik=202, Dune=412, Emma=474, Persuasion=249}
```

Unlike `Map.put`, it refuses to silently overwrite. Two books by Austen as keys throw:

```text
java.lang.IllegalStateException: Duplicate key Austen (attempted merging values Emma and Persuasion)
```

A third argument, a **merge function**, says what to do with two values for the same key, and an optional fourth picks the map class:

```java
books.stream().collect(Collectors.toMap(Ex5Book::author, Ex5Book::title,
        (a, b) -> a + " & " + b, TreeMap::new));
// {Austen=Emma & Persuasion, Dick=Ubik, Herbert=Dune}
```

### `joining`

`Collectors.joining` glues a `Stream<String>` together, optionally with a separator, prefix and suffix:

```java
titles.collect(Collectors.joining())                  // DuneEmmaPersuasionUbik
titles.collect(Collectors.joining(", "))              // Dune, Emma, Persuasion, Ubik
titles.collect(Collectors.joining(" | ", "<", ">"))   // <Dune | Emma | Persuasion | Ubik>
```

### `groupingBy` and `partitioningBy`

`Collectors.groupingBy(classifier)` is lesson 15's `computeIfAbsent` grouping loop in one call. It asks the classifier for each element's key and builds a `Map` from each key to a `List` of the elements with that key ([Exercise 6](../../code/part-1-core-java/16-streams/Ex6Grouping.java)):

```java
words.stream().collect(Collectors.groupingBy(w -> w.substring(w.length() - 1)));
// {p=[wasp], t=[ant, cricket], e=[bee, beetle], h=[moth], y=[fly]}   (a HashMap, order unspecified)
```

The result is a `HashMap`, so the key order is whatever the hash table gives. For sorted keys, pass a map **supplier** and the collector for each group:

```java
words.stream().collect(Collectors.groupingBy(w -> w.substring(w.length() - 1),
        TreeMap::new, Collectors.toList()));
// {e=[bee, beetle], h=[moth], p=[wasp], t=[ant, cricket], y=[fly]}
```

That last argument is a **downstream collector**: instead of a list, each group can be counted, summed or transformed:

```mermaid
flowchart LR
    IN["basket:<br/>apple, leek, pear,<br/>carrot, mango"] --> G["groupingBy(Ex6Item::kind)"]
    G --> GF["FRUIT group:<br/>apple, pear, mango"]
    G --> GV["VEGETABLE group:<br/>leek, carrot"]
    GF --> D1["downstream collector<br/>runs per group"]
    GV --> D1
    D1 --> OUT["toList(): the items<br/>counting(): 3 and 2<br/>mapping(name, toList()): names<br/>summingInt(cents): 390 and 150"]
```

| Downstream collector | Each group becomes | Example from Exercise 6 |
|---|---|---|
| `Collectors.toList()` (the default) | a list of the elements | |
| `Collectors.counting()` | a `Long` count | by length (into a `TreeMap`): `{3=3, 4=2, 6=1, 7=1}` |
| `Collectors.mapping(f, toList())` | a list of `f(element)` | `{FRUIT=[apple, pear, mango], VEGETABLE=[leek, carrot]}` |
| `Collectors.summingInt(f)` | the `int` sum of `f(element)` | `{FRUIT=390, VEGETABLE=150}` |

`Collectors.partitioningBy(predicate)` is the special case with a yes/no key. It always returns both keys `false` and `true`, even when one side is empty (`{false=[], true=[]}` for an empty stream, where `groupingBy` gives `{}`), and it takes a downstream collector too:

```java
basket.stream().collect(Collectors.partitioningBy(i -> i.cents() < 100,
        Collectors.mapping(Ex6Item::name, Collectors.toList())));
// {false=[leek, mango], true=[apple, pear, carrot]}
```

---

## Pitfalls

**A stream can be used only once.** A terminal operation consumes it, and any further operation on it throws ([Exercise 7](../../code/part-1-core-java/16-streams/Ex7Pitfalls.java)):

```java
Stream<String> once = Stream.of("a", "b", "c");
once.count();     // 3
once.count();     // throws java.lang.IllegalStateException: stream has already been operated upon or closed
```

Storing a stream in a variable is therefore rarely useful. Store the collection, and call `stream()` again for each pipeline.

**Avoid side effects in lambdas.** Lambdas in a pipeline should compute a result from their input, not change things outside it. `forEach(evens::add)` into an outside `ArrayList` works here, but it breaks with `parallel()` (an `ArrayList` is not thread-safe), and it is exactly what `toList()` already does correctly. Side effects can also simply be skipped: since Java 9, `count()` may compute the size directly from the source without running the pipeline at all, when the pipeline can work the size out from the source (no `filter`, `flatMap` and the like).

```java
int[] seen = {0};
List.of("x", "y", "z").stream().peek(s -> seen[0]++).count();   // 3, but peek ran 0 times
```

With a `.filter(s -> true)` before the `peek`, the size is no longer known up front and `peek` runs 3 times. Use `peek` only for watching a pipeline while debugging, as in Exercise 2.

**Don't modify the source during the pipeline.** Adding to the list a stream is reading from is lesson 13's `ConcurrentModificationException` again, but later and worse:

```java
List<String> names = new ArrayList<>(List.of("Ana", "Ben", "Cleo"));
names.stream().forEach(n -> names.add(n + "2"));   // throws java.util.ConcurrentModificationException
// names afterwards: [Ana, Ben, Cleo, Ana2, Ben2, Cleo2]
```

Here the exception came only after the loop finished, so every add had already happened. Build a new list from the stream instead.

**Parallel streams are not a free speed-up.** `list.parallelStream()` or `.parallel()` splits the work across CPU cores. It only pays off for large amounts of CPU-heavy work, has real overhead for small inputs, and makes side effects and ordering harder: `IntStream.rangeClosed(1, 8).parallel().forEach(...)` printed `6 3 1 5 7 4 2 8` in one run and a different order in the next (`toList()` still keeps the encounter order). Stay sequential unless a measurement says otherwise.

Java 24 also added **gatherers**, `stream.gather(...)`, for custom intermediate operations; for example, `Stream.of(1, 2, 3, 4, 5).gather(Gatherers.windowFixed(2)).toList()` is `[[1, 2], [3, 4], [5]]`. The operations above cover everyday code.

---

## Full example

### [`SalesReport.java`](../../code/part-1-core-java/16-streams/SalesReport.java)

A list of `record Sale(String region, String product, String category, int units, int unitCents)` with a method `totalCents()`. Every line of the report is one pipeline: `mapToInt` + `sum` for revenue, `sorted` with a reversed comparator + `limit(3)` for the top sales, `distinct` + `sorted` + `joining` for the categories, `groupingBy` into a `TreeMap` with `summingInt` and with `mapping`, `partitioningBy` with `counting`, `filter` + `average` + `orElse`, and `anyMatch`. The grouping by region, for example:

```java
Map<String, List<String>> productsByRegion = sales.stream()
        .collect(Collectors.groupingBy(Sale::region, TreeMap::new,
                Collectors.mapping(Sale::product, Collectors.toList())));
```

```text
revenue:        3287.50
top 3:          [laptop 1798.00, monitor 537.00, chair 316.00]
categories:     [furniture, office, tech]
  furniture     565.00
  office        232.50
  tech         2490.00
by region:      {East=[paper, monitor, desk], North=[pen, mouse, chair], South=[laptop, pen]}
100.00 or more: {false=2, true=6}
avg office units: 41.666666666666664
any sale over 50 units? true
```

Money is formatted with integer arithmetic (`"%d.%02d"`, as in lesson 15), so it doesn't depend on the locale. Each group in the "by region" line keeps the products in their order in the source list, and the `TreeMap` sorts the regions.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/16-streams/`](../../code/part-1-core-java/16-streams/). Compile and run it from there:

```bash
cd code/part-1-core-java/16-streams
javac -d out *.java
java -cp out SalesReport
java -cp out Ex1LoopVsStream      # ...and so on for each class
```

### 1. Loop vs stream: [`Ex1LoopVsStream.java`](../../code/part-1-core-java/16-streams/Ex1LoopVsStream.java)

```text
loop:   [AVA, MIA, SAM]
stream: [AVA, MIA, SAM]
equal lists? true
source unchanged: 5 students, first Mia
toList().add -> java.lang.UnsupportedOperationException
passed: 3 of 5
```

The loop and the pipeline build equal lists, the source list is untouched, and the list from `toList()` can't be changed.

### 2. Laziness and short-circuiting: [`Ex2Laziness.java`](../../code/part-1-core-java/16-streams/Ex2Laziness.java)

```text
-- no terminal operation:
pipeline built, nothing printed yet
-- toList():
  filter kiwi
  map    kiwi
  filter apple
  map    apple
  filter fig
  filter banana
  map    banana
  filter plum
  map    plum
result [KIWI, APPLE, BANANA, PLUM]
-- findFirst() stops at the first match:
  saw kiwi
  saw apple
first long word: apple
-- anyMatch():
  saw kiwi
  saw apple
  saw fig
has fig? true
-- limit(2) on an endless stream:
  made 1
  made 2
powers [1, 2]
first 10 powers of 2: [1, 2, 4, 8, 16, 32, 64, 128, 256, 512]
```

Nothing runs until `toList()`, each element goes through `filter` and `map` before the next one starts, and `findFirst`, `anyMatch` and `limit` stop pulling elements as soon as they have their answer.

### 3. Core operations: [`Ex3CoreOps.java`](../../code/part-1-core-java/16-streams/Ex3CoreOps.java)

```text
nums:             [5, 3, 8, 3, 1, 8, 9, 2]
filter even:      [8, 8, 2]
map n * 10:       [50, 30, 80, 30, 10, 80, 90, 20]
distinct:         [5, 3, 8, 1, 9, 2]
sorted:           [1, 2, 3, 3, 5, 8, 8, 9]
sorted reversed:  [9, 8, 8, 5, 3, 3, 2, 1]
skip 2, limit 3:  [8, 3, 1]
count > 4:        4
map to length:    [6, 3, 6]
map members:      [[Ana, Ben], [Cleo], [Dan, Eve, Ana]]
flatMap members:  [Ana, Ben, Cleo, Dan, Eve, Ana]
distinct people:  5
reduce sum:       39
reduce product:   51840
reduce max:       Optional[9]
reduce on empty:  Optional.empty
first letters:    smf
```

Each intermediate operation on its own, then `map` vs `flatMap` on the teams. `reduce` with an identity returns a plain value; without one it returns an `Optional`, which is empty for an empty stream.

### 4. Number streams and sources: [`Ex4NumberStreams.java`](../../code/part-1-core-java/16-streams/Ex4NumberStreams.java)

```text
sum 959
average OptionalDouble[14.8], max OptionalInt[21]
getAsDouble 14.8, getAsInt 21
empty average OptionalDouble.empty, orElse(0) 0.0
getAsDouble on empty -> java.util.NoSuchElementException: No value present
IntSummaryStatistics{count=5, sum=74, min=9, average=14.800000, max=21}
range(0, 5)       [0, 1, 2, 3, 4]
rangeClosed(1, 5) [1, 2, 3, 4, 5]
1 + ... + 100     5050
Stream.of         [X, Y, Z]
Arrays.stream     [a, b, c]
chars() first     98
'a' in banana     3
boxed squares     [1, 4, 9, 16]
```

`mapToInt` unlocks `sum`; `average` and `max` return optionals that are empty for an empty stream. The header holds the real javac error for `sum()` on a `Stream<Integer>`. The `14.800000` is locale-dependent (`%f`).

### 5. Collectors: [`Ex5Collectors.java`](../../code/part-1-core-java/16-streams/Ex5Collectors.java)

```text
Collectors.toList() then add: [Dune, Emma, Persuasion, Ubik, Kindred]
toList() then add -> java.lang.UnsupportedOperationException
toSet: [Herbert, Dick, Austen]   (order unspecified)
toMap: {Ubik=202, Dune=412, Emma=474, Persuasion=249}   (order unspecified)
toMap by author -> java.lang.IllegalStateException: Duplicate key Austen (attempted merging values Emma and Persuasion)
toMap with merge: {Austen=Emma & Persuasion, Dick=Ubik, Herbert=Dune}
joining:          DuneEmmaPersuasionUbik
joining(", "):    Dune, Emma, Persuasion, Ubik
with prefix/suffix: <Dune | Emma | Persuasion | Ubik>
```

`Collectors.toList()` happened to give a modifiable list, `toList()` doesn't. `toMap` throws on a duplicate key until a merge function says how to combine the two values.

### 6. Grouping and partitioning: [`Ex6Grouping.java`](../../code/part-1-core-java/16-streams/Ex6Grouping.java)

```text
groupingBy last letter: {p=[wasp], t=[ant, cricket], e=[bee, beetle], h=[moth], y=[fly]}   (a HashMap, order unspecified)
same, into a TreeMap:   {e=[bee, beetle], h=[moth], p=[wasp], t=[ant, cricket], y=[fly]}
counting by length:     {3=3, 4=2, 6=1, 7=1}
mapping to names:       {FRUIT=[apple, pear, mango], VEGETABLE=[leek, carrot]}
summingInt:             {FRUIT=390, VEGETABLE=150}
partitioningBy < 100:   {false=[leek, mango], true=[apple, pear, carrot]}
cheap ones:             [apple, pear, carrot]
partitioning nothing:   {false=[], true=[]}
grouping nothing:       {}
```

The same grouping in a `HashMap` and a `TreeMap`, then the downstream collectors `counting`, `mapping` and `summingInt`. `partitioningBy` always has both keys; `groupingBy` only has keys that occurred.

### 7. Pitfalls: [`Ex7Pitfalls.java`](../../code/part-1-core-java/16-streams/Ex7Pitfalls.java)

```text
first use: 3
second use -> java.lang.IllegalStateException: stream has already been operated upon or closed
side effect: [2, 4, 6, 8, 10], collected: [2, 4, 6, 8, 10]
count() = 3, but peek ran 0 times
adding to the source -> java.util.ConcurrentModificationException
source now: [Ana, Ben, Cleo, Ana2, Ben2, Cleo2]
parallel forEach:        6 3 1 5 7 4 2 8 
parallel toList keeps order: [1, 2, 3, 4, 5, 6, 7, 8]
```

A reused stream throws, `count()` skips the `peek`, and changing the source throws only after the damage is done. The `parallel forEach` line changes from run to run; the parallel `toList()` does not.

## Recap

- A stream is a one-time pipeline over data, not a container: a **source** (`list.stream()`, `Stream.of`, `Arrays.stream`, `IntStream.range`/`rangeClosed`, `String.chars()`, `Stream.iterate` + `limit`), **intermediate operations** that return streams, and one **terminal operation** that produces the result. The source is not changed.
- Pipelines are **lazy**: nothing runs until the terminal operation, and then each element flows through all stages in turn. `findFirst`, `anyMatch`/`allMatch`/`noneMatch` and `limit` short-circuit.
- Core operations: `filter`, `map`, `distinct`, `sorted` (natural order or a `Comparator`), `limit`, `skip`, `flatMap` (one element to a stream of many), `count`, `forEach`, `reduce` (with an identity, or returning an `Optional`).
- `mapToInt` gives an `IntStream` with `sum`, `average` (`OptionalDouble`), `max`/`min` (`OptionalInt`) and `summaryStatistics`; unpack optionals with `orElse`. `boxed()` goes back to objects.
- `toList()` is unmodifiable; `Collectors.toList()`/`toSet()` promise nothing about mutability (use `toCollection` when it matters). `toMap` throws `IllegalStateException` on a duplicate key unless given a merge function. `joining` builds strings.
- `groupingBy` builds a `HashMap` of lists (unspecified key order; pass `TreeMap::new` for sorted keys) and takes downstream collectors such as `counting()`, `mapping(...)` and `summingInt(...)`. `partitioningBy` always has keys `false` and `true`.
- Pitfalls: a stream can be consumed only once (`IllegalStateException`); keep lambdas free of side effects (use `peek` only to debug); don't modify the source; parallel streams are not a default speed-up.

---

<!-- nav -->
[← 15 — Lambdas & functional interfaces](15-lambdas-and-functional-interfaces.md) · [📋 Roadmap](../ROADMAP.md) · [17 — `Optional` & null handling →](17-optional-and-null-handling.md)
<!-- /nav -->
