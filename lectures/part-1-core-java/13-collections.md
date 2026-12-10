# 13 — Collections (`List`, `Set`, `Map`)

<!-- nav -->
[← 12 — Exceptions](12-exceptions.md) · [📋 Roadmap](../ROADMAP.md) · [14 — Generics →](14-generics.md)
<!-- /nav -->

> **Goal:** Store groups of objects that grow and shrink, pick the right kind of collection for the job (`List`, `Set` or `Map`), and avoid the classic traps: missing `equals`/`hashCode`, `Integer` with `==`, and removing inside a loop.

## Why collections?

Lesson 06's arrays have a fixed length. To "add" a 6th element to a 5-element array you create a new array and copy everything over. The **collections framework** in `java.util` does that work for you and adds a lot more: lists that grow, sets that reject duplicates, and maps that look values up by key.

```java
import java.util.*;                       // every collection type in this lesson

List<String> names = new ArrayList<>();   // empty, grows as needed
names.add("Ada");
names.add("Linus");
names                                     // [Ada, Linus]
```

The `import` line is needed because these types live in the package `java.util`, not `java.lang`. The code files either import everything with `java.util.*` or list each type (`import java.util.List;`). Both work; packages and imports in full are lesson 18. A collection also prints itself readably, with no `Arrays.toString` needed.

`List<String>` reads "a list of `String`". The type in `<...>` tells the compiler what the collection holds, so `names.get(0)` returns a `String` with no cast, and `names.add(42)` is rejected with `error: incompatible types: int cannot be converted to String` ([Exercise 1](../../code/part-1-core-java/13-collections/Ex1ListBasics.java)'s header). On the right, `new ArrayList<>()` uses the **diamond** `<>`: the compiler copies `String` from the left side. These are **generics**; lesson 14 explains how they work, and here we simply use them. They only accept reference types, so a list of whole numbers is `List<Integer>`, not `List<int>`, using the wrapper class from lesson 02.

---

## The big picture: interfaces and implementations

The framework is a set of **interfaces** (what a collection can do) and **classes** that implement them (how it is stored):

```mermaid
flowchart TB
    It["Iterable<br/>can be used in for-each"] --> Co["Collection<br/>add, remove, contains, size"]
    Co --> Li["List<br/>ordered, indexed, duplicates OK"]
    Co --> Se["Set<br/>no duplicates"]
    Co --> Qu["Queue<br/>process in order (Deque: both ends)"]
    Li -.-> AL["ArrayList"]
    Li -.-> LL["LinkedList"]
    Qu -.-> LL
    Qu -.-> AD["ArrayDeque"]
    Se -.-> HS["HashSet"]
    HS --> LHS["LinkedHashSet"]
    Se -.-> TS["TreeSet"]
    Ma["Map<br/>keys to values<br/>(not a Collection)"] -.-> HM["HashMap"]
    HM --> LHM["LinkedHashMap"]
    Ma -.-> TM["TreeMap"]
```

Solid arrows are "extends", dotted ones are "implements" (with a few in-between interfaces such as `SortedSet` and `Deque` left out). Two things stand out:

- **`Map` is separate.** It holds key-value pairs, not single elements, so it is not a `Collection` and not `Iterable`: you can't for-each over a map directly, only over one of its views (below).
- **Several classes per interface.** They behave the same from the outside and differ in speed and ordering.

This is lesson 10's **program to the interface** in action: write `List<String> names = new ArrayList<>();`, so the class is named only after `new` and the rest of the code sees a `List`. A method `static double average(List<Integer> xs)` then accepts an `ArrayList`, a `LinkedList` or an unmodifiable list alike.

---

## `List`: an ordered sequence

A `List` keeps elements in the order you put them, gives each one an index starting at 0 (like an array), and allows duplicates. `ArrayList` is the default choice.

| Call | Meaning | Result on `[Ada, Alan, Linus, Grace]` |
|---|---|---|
| `add(e)` | append at the end | |
| `add(i, e)` | insert at index `i`, shift the rest right | |
| `get(i)` | element at index `i` | `get(2)` is `Linus` |
| `set(i, e)` | replace, return the old element | `set(0, "Barbara")` returns `Ada` |
| `remove(i)` / `remove(o)` | remove by index / by value | |
| `contains(o)` | is it there? (uses `equals`) | `contains("Grace")` is `true` |
| `indexOf(o)` | first index, or `-1` | `indexOf("Bjarne")` is `-1` |
| `size()` / `isEmpty()` | number of elements / is it 0? | `4` / `false` |

`contains`, `indexOf` and `remove(o)` compare with **`equals`** (lesson 09), not `==`, so they find an equal `String` even if it is a different object. A bad index throws as with arrays, with the same message text (the length is the list's size); only the type differs, `IndexOutOfBoundsException` instead of `ArrayIndexOutOfBoundsException`: `get(5) -> java.lang.IndexOutOfBoundsException: Index 5 out of bounds for length 2`. Looping works as with arrays: a for-each, or an index loop up to `names.size()` with `names.get(i)`.

### The `remove` trap with `List<Integer>`

`List` has two `remove` methods: `remove(int index)` and `remove(Object o)`. With a `List<Integer>`, an `int` argument picks the **index** version, because it matches without boxing:

```java
List<Integer> numbers = new ArrayList<>(List.of(5, 10, 3, 20));
numbers.remove(3);                    // index 3: removes 20  -> [5, 10, 3]
numbers.remove(Integer.valueOf(3));   // the value 3          -> [5, 10]
```

`new ArrayList<>(List.of(...))` is the usual way to start a modifiable list with some values; `List.of` alone gives an unmodifiable one (see below).

### How `ArrayList` grows

Inside, an `ArrayList` is an array plus a count. When the array is full, `add` allocates a bigger array (in OpenJDK about 1.5 times the size) and copies the elements over, the same thing you'd do by hand with arrays, done rarely enough that adding at the end is fast on average.

```mermaid
flowchart LR
    subgraph Before["size 4, capacity 4 (full)"]
        A0["Ada"] --- A1["Alan"] --- A2["Linus"] --- A3["Grace"]
    end
    Before -- "add(#quot;Mia#quot;):<br/>allocate a bigger array,<br/>copy, then append" --> After
    subgraph After["size 5, capacity 6"]
        B0["Ada"] --- B1["Alan"] --- B2["Linus"] --- B3["Grace"] --- B4["Mia"] --- B5["(free)"]
    end
```

Because it is an array, `get(i)` is fast, but `add(0, e)` or `remove(0)` must shift every later element by one.

**`LinkedList`** stores each element in its own node linked to its neighbours. Inserting or removing at the ends is cheap, but `get(i)` must walk from one end, so it is slow for index access. It also implements `Deque` (a double-ended queue). In practice, `ArrayList` is faster for almost everything, and `ArrayDeque` is the usual choice for a queue or stack.

### `ArrayList` vs array

| | Array `String[]` | `ArrayList<String>` |
|---|---|---|
| Size | fixed at creation | grows and shrinks |
| Length | `arr.length` (a field) | `list.size()` (a method) |
| Read / write | `arr[i]`, `arr[i] = x` | `list.get(i)`, `list.set(i, x)` |
| Element types | primitives or objects | objects only (`Integer`, not `int`) |
| Printing | `Arrays.toString(arr)` | `list` prints `[a, b]` |
| `equals` | identity (lesson 06's trap) | same elements in the same order |
| Extras | none | `contains`, `indexOf`, `remove`, `sort`, ... |

Arrays still have their place: fixed-size data, primitives in bulk (`int[]` avoids boxing), and `main(String[] args)`. For a group of objects that changes, use a list.

---

## `Set`: no duplicates

A `Set` holds each element at most once. `add` returns `true` if the element was new and `false` if an equal one was already there. There are three common implementations, and they differ only in **order** ([Exercise 2](../../code/part-1-core-java/13-collections/Ex2SetKinds.java)):

```text
input:         [pear, apple, fig, apple, banana, pear, cherry]
HashSet:       [banana, apple, cherry, pear, fig]   (order unspecified)
LinkedHashSet: [pear, apple, fig, banana, cherry]   (insertion order)
TreeSet:       [apple, banana, cherry, fig, pear]   (sorted)
```

| | `HashSet` | `LinkedHashSet` | `TreeSet` |
|---|---|---|---|
| Order | **unspecified**; may change as it grows | insertion order | sorted |
| `add` / `contains` | fastest | almost as fast | slower (a sorted tree) |
| Elements need | `equals` + `hashCode` | `equals` + `hashCode` | `compareTo` (or a `Comparator`) |

The `HashSet` order above is what this JDK printed. It is not alphabetical and not insertion order, and the specification promises nothing about it, so never write code that depends on it. When order matters, pick `LinkedHashSet` or `TreeSet`.

`TreeSet` decides "duplicate" and "order" with `compareTo` (below), so its elements must be `Comparable`. Adding a plain `Object` throws `java.lang.ClassCastException: class java.lang.Object cannot be cast to class java.lang.Comparable (java.lang.Object and java.lang.Comparable are in module java.base of loader 'bootstrap')` on the first `add`.

### Why `equals` and `hashCode` matter

Lesson 09 promised to show why `hashCode` must agree with `equals`. A `HashSet` (and a `HashMap`, which it uses inside) does not compare a new element with every element. It keeps an array of **buckets**:

```mermaid
flowchart LR
    K["add(x)"] --> H["1. x.hashCode()<br/>an int, for #quot;apple#quot; 93029210"]
    H --> I["2. turn it into a bucket index<br/>e.g. 1 of 0 to 3"]
    I --> B1
    subgraph Table["bucket array (simplified illustration)"]
        B0["bucket 0: banana"]
        B1["bucket 1: apple, fig, cherry"]
        B2["bucket 2: pear"]
        B3["bucket 3: (empty)"]
    end
    B1 --> E["3. x.equals(each element<br/>in that bucket only)"]
    E -- "one is equal" --> D["duplicate:<br/>add returns false"]
    E -- "none is equal" --> N["append to bucket 1:<br/>add returns true"]
```

`hashCode` picks the bucket, and `equals` is only asked about the few elements in that bucket. That is why it is fast, and it is also why **both** methods must be right:

- If two equal objects have **different** hash codes, they usually land in different buckets, `equals` is never called, and the "duplicate" gets in.
- `Object`'s default `hashCode` is based on identity, so a class that doesn't override it gives every object its own hash code.

[Exercise 3](../../code/part-1-core-java/13-collections/Ex3HashEquality.java) adds the "same" card twice to three sets:

```text
plain class:  size 2, contains a new Ace? false
equals only:  e1.equals(e2) true, same hashCode false, size 2
record:       size 1, contains a new Ace? true
```

The plain class has neither method, so the set sees two different objects. The class with only `equals` is lesson 09's mistake: `equals` says the cards are equal, but the hash codes differ, so the set never even asks `equals`. (In theory the two identity hash codes could collide and hide the bug, which makes it worse, not better.) The record generates both methods from its components, so the second `add` is rejected and `contains` finds a brand-new but equal card.

Rule of thumb: anything you put in a `HashSet` or use as a `HashMap` key needs a correct `equals` and `hashCode`. `String`, the wrapper classes, enums and records already have them.

One more trap: don't change an object's fields while it is in a hash set. Its hash code changes, it is now in the "wrong" bucket, and `contains` can no longer find it. Immutable keys, like records with immutable components, avoid this.

---

## `Map`: look up values by key

A `Map` stores **key → value** pairs. Keys are unique (like a set); values can repeat. `Map<String, Integer>` maps strings to integers.

| Call | Meaning | Example result |
|---|---|---|
| `put(k, v)` | add or replace; returns the **old** value or `null` | `put("apple", 7)` returns `5` |
| `get(k)` | the value, or `null` if the key is absent | `get("kiwi")` is `null` |
| `getOrDefault(k, d)` | the value, or `d` if absent | `getOrDefault("kiwi", 0)` is `0` |
| `containsKey(k)` / `containsValue(v)` | is it there? | `true` |
| `remove(k)` | remove the pair; returns the old value | `remove("apple")` returns `7` |
| `merge(k, v, Integer::sum)` | absent: put `v`; present: old + `v` | counting |
| `size()`, `keySet()`, `values()`, `entrySet()` | count, and three views | |

`Integer::sum` is a **method reference** (lesson 15). Here it simply says "combine the old and new value by adding them". Counting is the classic map job, with or without `merge`:

```java
counts.put(w, counts.getOrDefault(w, 0) + 1);   // read, add one, write back
counts.merge(w, 1, Integer::sum);               // same thing in one call
```

### Three implementations, three orders

The same rules as for sets apply, because each `XxxSet` is built on the matching `XxxMap`. [Exercise 4](../../code/part-1-core-java/13-collections/Ex4MapBasics.java) puts the same four fruits into all three and prints them in three different orders. `HashMap` is the default; its key order is unspecified. Use `LinkedHashMap` to keep insertion order and `TreeMap` to keep keys sorted. A `HashMap` allows one `null` key and `null` values; a `TreeMap` with natural ordering rejects a `null` key.

### Looping over a map

A map isn't `Iterable`, but its three views are. `entrySet()` gives each pair as a `Map.Entry`, with `getKey()` and `getValue()`:

```java
for (Map.Entry<String, Integer> e : tree.entrySet()) {
    System.out.print(e.getKey() + " costs " + e.getValue() + "; ");
}
```

`keySet()` (a `Set` of keys) and `values()` (a `Collection` of values) work the same way. Loop over `entrySet()` when you need both; looping over `keySet()` and calling `get(k)` each time does a second lookup per key.

---

## Unmodifiable collections

`List.of`, `Set.of` and `Map.of` create small collections that **can't change at all**. Every changing method throws ([Exercise 5](../../code/part-1-core-java/13-collections/Ex5Immutable.java)):

```text
List.of(...).add -> java.lang.UnsupportedOperationException
  thrown at java.base/java.util.ImmutableCollections.uoe(ImmutableCollections.java:159)
```

The method `add` exists (it is part of the `List` interface), so this compiles; it fails only at runtime. They have a few more rules:

- `null` elements, keys or values are rejected: `List.of("red", null)` throws `NullPointerException`.
- Duplicates are an error, not silently dropped: `Set.of("red", "red")` throws `java.lang.IllegalArgumentException: duplicate element: red`, and `Map.of` with a repeated key gives `duplicate key: red`.
- `Map.of` takes up to 10 key-value pairs (beyond that, `Map.ofEntries`). The iteration order of `Set.of` and `Map.of` is unspecified and can differ between runs.

Unmodifiable collections are safe to share and to return from methods, as lesson 11's `Ex3Playlist` did with `List.copyOf`.

### Copy or view?

There are two ways to get a read-only version of an existing list, and they behave differently when the original changes:

```java
List<String> source = new ArrayList<>(List.of("red", "green"));
List<String> copy = List.copyOf(source);                    // snapshot
List<String> view = Collections.unmodifiableList(source);   // window
source.add("blue");
// source [red, green, blue], copy [red, green], view [red, green, blue]
// view.add("pink") throws UnsupportedOperationException
```

```mermaid
flowchart LR
    S["source = ➜"] --> AL["ArrayList<br/>[red, green, blue]"]
    V["view = ➜"] --> W["unmodifiable wrapper<br/>reads pass through,<br/>writes throw"]
    W --> AL
    C["copy = ➜"] --> CP["separate unmodifiable list<br/>[red, green]"]
```

`List.copyOf` copies the elements once; later changes to `source` don't reach it. `Collections.unmodifiableList` copies nothing: it wraps the original, so *you* can't change it through `view`, but anyone holding `source` can, and `view` shows it. Use a view to give read-only access to a list you keep updating; use `copyOf` for a snapshot that stays the same.

---

## Autoboxing: `int` in, `Integer` out

Collections hold objects. When you put an `int` into a `List<Integer>`, Java **autoboxes** it (calls `Integer.valueOf`), and when you take it out into an `int`, it **unboxes** it (calls `intValue()`). Usually you don't notice: `scores.add(90)` boxes, and `for (int s : scores)` unboxes each element. Two places where you do notice ([Exercise 6](../../code/part-1-core-java/13-collections/Ex6Autoboxing.java)):

**`==` on two `Integer` objects compares references** (lesson 03's `String` trap, again). `Integer.valueOf` reuses cached objects for -128 to 127, so small values *seem* to work:

```java
List<Integer> small = List.of(127, 127);
List<Integer> big = List.of(128, 128);
small.get(0) == small.get(1)     // true: both are the one cached 127
big.get(0) == big.get(1)         // false: two different Integer objects
big.get(0).equals(big.get(1))    // true
```

The cache range is guaranteed down to -128 and up to at least 127 (a JVM option can raise the top), which makes this bug depend on your data. Compare boxed values with `equals`, or unbox first.

**Unboxing `null` throws.** `get` returns `null` for a missing key, and assigning that to an `int` calls `intValue()` on `null`:

```java
int bob = ages.get("Bob");       // throws NullPointerException
```

```text
Cannot invoke "java.lang.Integer.intValue()" because the return value of "java.util.Map.get(Object)" is null
```

The helpful message (lesson 07) points straight at the hidden `intValue()` call. `getOrDefault("Bob", 0)` avoids it.

---

## Removing while looping

Removing from a list inside its own for-each loop breaks the loop's iterator, and the next step throws ([Exercise 7](../../code/part-1-core-java/13-collections/Ex7RemoveWhileIterating.java)):

```java
for (String t : tasks) {
    if (t.startsWith("skip")) {
        tasks.remove(t);
    }
}
```

This throws `java.util.ConcurrentModificationException` from `ArrayList$Itr.next`, after the first `remove` has already happened, so the list is left half-cleaned (the full trace is in Exercise 7 below).

A for-each over a collection is shorthand for an **`Iterator`**: `hasNext()` and `next()` in a loop. The list counts its structural changes, and `next()` checks that count; after `remove`, it no longer matches, so it throws. The word "concurrent" is misleading: there's only one thread here. The check is best-effort: removing the second-to-last element happens to end the loop early without any exception, silently skipping the last element. Either way, the loop is wrong.

Two correct ways:

```java
Iterator<String> it = tasks.iterator();       // 1. the iterator, written out
while (it.hasNext()) {
    if (it.next().startsWith("skip")) {
        it.remove();                          // removes the element next() just returned
    }
}

tasks.removeIf(t -> t.startsWith("skip"));    // 2. one call
```

Both give `[write, deploy, review]`. `t -> t.startsWith("skip")` is a **lambda**, a small function passed as an argument; lesson 15 covers them. The same `ConcurrentModificationException` happens with sets and maps, and the same fixes work (for example `map.entrySet().removeIf(...)`).

---

## Sorting

`Collections.sort(list)` and `list.sort(null)` sort by the elements' **natural order**, which is defined by the interface `Comparable` and its one method `compareTo`. `String`, the wrapper classes and enums (by ordinal) already implement it. Your own record can too:

```java
record WordCount(String word, int count) implements Comparable<WordCount> {
    @Override
    public int compareTo(WordCount other) {      // negative: this first; positive: other first
        if (count != other.count) {
            return Integer.compare(other.count, count);   // higher count first
        }
        return word.compareTo(other.word);       // ties: alphabetical
    }
}
```

`compareTo` returns a negative number, zero or a positive number. `Integer.compare(a, b)` does that safely for `int`s; swapping the arguments, as here, reverses the order.

For a different order without touching the class, pass a **`Comparator`**:

```java
ranking.sort(Comparator.comparing(WordCount::word));   // sort by the word component
```

`WordCount::word` is a method reference to the accessor (lesson 15). `TreeSet` and `TreeMap` use the same natural order, or a `Comparator` passed to their constructor.

## `EnumSet` and `EnumMap`

When the elements or keys are enum constants (lesson 11), `EnumSet` and `EnumMap` are the best choice: compact, fast, and always in declaration order.

```java
Map<WordSize, List<String>> bySize = new EnumMap<>(WordSize.class);
Set<WordSize> all = EnumSet.allOf(WordSize.class);   // also: noneOf, of(A, B), range(A, C)
```

---

## Choosing a collection

```mermaid
flowchart TB
    Q1{"Look values up<br/>by a key?"} -- "yes" --> Q2{"Key order?"}
    Q2 -- "don't care" --> HM["HashMap"]
    Q2 -- "insertion" --> LHM["LinkedHashMap"]
    Q2 -- "sorted" --> TM["TreeMap"]
    Q1 -- "no" --> Q3{"Duplicates must<br/>be rejected?"}
    Q3 -- "yes" --> Q4{"Order?"}
    Q4 -- "don't care" --> HS["HashSet"]
    Q4 -- "insertion" --> LHS["LinkedHashSet"]
    Q4 -- "sorted" --> TS["TreeSet"]
    Q3 -- "no" --> Q5{"Take from the front<br/>or both ends?"}
    Q5 -- "yes" --> AD["ArrayDeque"]
    Q5 -- "no" --> AL["ArrayList"]
```

Two extra rules on top of the diagram: for enum keys or elements, use `EnumMap` or `EnumSet`; for a collection that must never change, use `List.of`, `Set.of`, `Map.of` or `List.copyOf`. When unsure, `ArrayList` and `HashMap` are the everyday defaults.

---

## Full example

### [`WordStatsDemo.java`](../../code/part-1-core-java/13-collections/WordStatsDemo.java)

`WordStatsDemo` splits a sentence into a `List` of words, collects the distinct ones in a `TreeSet`, counts them in a `HashMap` with `merge` (as above), turns the counts into `WordCount` records, and sorts them twice: by their natural order, then alphabetically with a `Comparator`. Finally an `EnumMap` groups the words by an enum `WordSize`, and an `EnumSet` tracks which sizes have no repeated word. The core of it:

```java
List<WordCount> ranking = new ArrayList<>();
for (Map.Entry<String, Integer> e : counts.entrySet()) {
    ranking.add(new WordCount(e.getKey(), e.getValue()));
}
Collections.sort(ranking);                              // uses compareTo
```

```text
19 words, first three [the, quick, brown]
12 distinct: [and, at, barks, brown, dog, fox, jumps, lazy, over, quick, sleeps, the]
counts (order unspecified): {over=1, the=5, sleeps=1, quick=1, at=1, and=1, lazy=1, barks=1, jumps=1, brown=1, dog=2, fox=3}
top 3: [WordCount[word=the, count=5], WordCount[word=fox, count=3], WordCount[word=dog, count=2]]
first 3 alphabetically: [WordCount[word=and, count=1], WordCount[word=at, count=1], WordCount[word=barks, count=1]]
SHORT [and, at, dog, fox, the]
MEDIUM [barks, brown, jumps, lazy, over, quick]
LONG [sleeps]
sizes with no repeated word: [MEDIUM, LONG]
```

`List.of(text.split(" "))` turns the array from `split` into an unmodifiable list, and `subList(0, 3)` is a view of its first three elements. The `HashMap` line shows its unspecified order; every other line has a defined order, from the `List`, the `TreeSet`, the sorting, or the `EnumMap` and `EnumSet` (declaration order).

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/13-collections/`](../../code/part-1-core-java/13-collections/). Compile and run it from there:

```bash
cd code/part-1-core-java/13-collections
javac -d out *.java
java -cp out WordStatsDemo
java -cp out Ex1ListBasics      # ...and so on for each class
```

### 1. `ArrayList` basics: [`Ex1ListBasics.java`](../../code/part-1-core-java/13-collections/Ex1ListBasics.java)

```text
[Ada, Alan, Linus, Grace], size 4
get(2) = Linus
set(0, ...) replaced Ada -> [Barbara, Alan, Linus, Grace]
contains("Grace") = true, indexOf("Grace") = 3, indexOf("Bjarne") = -1
after two removes: [Linus, Grace]
Linus Grace 
0:Linus 1:Grace 
get(5) -> java.lang.IndexOutOfBoundsException: Index 5 out of bounds for length 2
remove(3)                  -> [5, 10, 3]
remove(Integer.valueOf(3)) -> [5, 10]
```

The list grows, shifts on `add(1, ...)` and `remove`, and loops like an array. The last two lines are the trap: `remove(3)` removes index 3, and only `remove(Integer.valueOf(3))` removes the value.

### 2. Three kinds of `Set`: [`Ex2SetKinds.java`](../../code/part-1-core-java/13-collections/Ex2SetKinds.java)

```text
input:         [pear, apple, fig, apple, banana, pear, cherry]
HashSet:       [banana, apple, cherry, pear, fig]   (order unspecified)
LinkedHashSet: [pear, apple, fig, banana, cherry]   (insertion order)
TreeSet:       [apple, banana, cherry, fig, pear]   (sorted)
add("kiwi") -> true
add("fig")  -> false (already there)
contains("apple") -> true, size 6
```

All three keep five distinct words and differ only in order. `add` reports whether the element was new.

### 3. `equals`, `hashCode` and `HashSet`: [`Ex3HashEquality.java`](../../code/part-1-core-java/13-collections/Ex3HashEquality.java)

```text
plain class:  size 2, contains a new Ace? false
equals only:  e1.equals(e2) true, same hashCode false, size 2
record:       size 1, contains a new Ace? true
[Ex3Card[rank=Ace, suit=Spades]]
```

Without a matching `hashCode`, equal cards land in different buckets and both get in; the record's generated methods make the set work. Compiled with `-Xlint:all`, the equals-only class gets lesson 09's `[overrides]` warning.

### 4. `Map` methods and orders: [`Ex4MapBasics.java`](../../code/part-1-core-java/13-collections/Ex4MapBasics.java)

```text
put(apple, 5)  -> null
put(apple, 7)  -> 5
get(apple)     -> 7
get(kiwi)      -> null
getOrDefault(kiwi, 0) -> 0
containsKey(pear) -> true, containsValue(7) -> true
after merge:   {plum=10, apple=7, pear=12}   (order unspecified)
remove(apple)  -> 7, size 2
HashMap:       {banana=30, apple=80, cherry=300, pear=120}   (order unspecified)
LinkedHashMap: {pear=120, banana=30, apple=80, cherry=300}   (insertion order)
TreeMap:       {apple=80, banana=30, cherry=300, pear=120}   (sorted by key)
apple costs 80; banana costs 30; cherry costs 300; pear costs 120; 
keySet [apple, banana, cherry, pear], values [80, 30, 300, 120], total 530
```

`put` returns the replaced value, `get` returns `null` for a missing key, and `merge` either adds to or creates an entry. The `entrySet()` loop reads each key and value in one pass.

### 5. Unmodifiable collections: [`Ex5Immutable.java`](../../code/part-1-core-java/13-collections/Ex5Immutable.java)

```text
List.of(...).add -> java.lang.UnsupportedOperationException
  thrown at java.base/java.util.ImmutableCollections.uoe(ImmutableCollections.java:159)
List.of with null -> java.lang.NullPointerException
Set.of duplicates -> java.lang.IllegalArgumentException: duplicate element: red
Map.of duplicate keys -> java.lang.IllegalArgumentException: duplicate key: red
source [red, green, blue], copy [red, green], view [red, green, blue]
view.add -> java.lang.UnsupportedOperationException
```

The `of` factories reject changes, `null`s and duplicates. After `source.add("blue")`, the `copyOf` snapshot is unchanged while the unmodifiable view shows the new element.

### 6. Autoboxing traps: [`Ex6Autoboxing.java`](../../code/part-1-core-java/13-collections/Ex6Autoboxing.java)

```text
scores [90, 75], sum 165
127 == 127 -> true
128 == 128 -> false
128 equals 128 -> true
128 intValue() == -> true
Ada is 36
Cannot invoke "java.lang.Integer.intValue()" because the return value of "java.util.Map.get(Object)" is null
```

Boxing and unboxing are invisible in the loop. `==` compares `Integer` objects, which only coincides with comparing values inside the cache, and unboxing the `null` from `get` throws.

### 7. Removing while iterating: [`Ex7RemoveWhileIterating.java`](../../code/part-1-core-java/13-collections/Ex7RemoveWhileIterating.java)

```text
java.util.ConcurrentModificationException
	at java.base/java.util.ArrayList$Itr.checkForComodification(ArrayList.java:1096)
	at java.base/java.util.ArrayList$Itr.next(ArrayList.java:1050)
	at Ex7RemoveWhileIterating.main(Ex7RemoveWhileIterating.java:14)
left half-done: [write, deploy, skip-docs, review]
Iterator.remove: [write, deploy, review]
removeIf:        [write, deploy, review]
```

The for-each removes `skip-tests`, then the iterator's next `next()` throws, leaving the list half-cleaned. `Iterator.remove` and `removeIf` remove both `skip` tasks correctly.

## Recap

- Collections grow and shrink, unlike arrays. Import them from `java.util`; declare variables with the interface (`List`, `Set`, `Map`) and pick the class after `new`.
- `List` is ordered and indexed and allows duplicates; `ArrayList` is the default. With a `List<Integer>`, `remove(3)` removes index 3; use `remove(Integer.valueOf(3))` for the value.
- `Set` rejects duplicates: `HashSet` (unspecified order), `LinkedHashSet` (insertion order), `TreeSet` (sorted, needs `Comparable` or a `Comparator`).
- Hash-based sets and maps use `hashCode` to pick a bucket and `equals` inside it. Elements and keys need both, consistent with each other; records, `String`, wrappers and enums have them.
- `Map` stores key → value pairs: `put`, `get` (`null` if absent), `getOrDefault`, `containsKey`, `remove`, `merge`. Loop over `entrySet()`. `HashMap`, `LinkedHashMap` and `TreeMap` differ in key order.
- `List.of`/`Set.of`/`Map.of` and `List.copyOf` can't change (they throw `UnsupportedOperationException`) and reject `null`; `Collections.unmodifiableList` is a read-only **view** that still shows changes to the original.
- Collections hold objects, so `int` is boxed to `Integer`. Compare `Integer`s with `equals`, not `==` (`128 == 128` is `false`), and beware unboxing a `null`.
- Removing inside a for-each throws `ConcurrentModificationException`; use `Iterator.remove` or `removeIf`.
- Sort with `Collections.sort` (natural order via `Comparable`) or `list.sort(Comparator.comparing(...))`. Use `EnumMap`/`EnumSet` for enum keys and elements.

---

<!-- nav -->
[← 12 — Exceptions](12-exceptions.md) · [📋 Roadmap](../ROADMAP.md) · [14 — Generics →](14-generics.md)
<!-- /nav -->
