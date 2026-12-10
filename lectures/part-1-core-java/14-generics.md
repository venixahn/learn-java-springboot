# 14 — Generics

<!-- nav -->
[← 13 — Collections (`List`, `Set`, `Map`)](13-collections.md) · [📋 Roadmap](../ROADMAP.md) · [15 — Lambdas & functional interfaces →](15-lambdas-and-functional-interfaces.md)
<!-- /nav -->

> **Goal:** Understand the `<...>` you've been writing since lesson 13: write your own **generic classes and methods**, restrict them with **bounds**, accept related types with **wildcards**, and know what **type erasure** means you can't do.

## The problem generics solve

Lesson 13 always wrote `List<String>`, never plain `List`. The `<String>` is a **type argument**: it tells the compiler what the list holds. Before Java 5 (2004) that didn't exist. A list held `Object`s, and every read needed a cast. That style still compiles today, and the type without `<...>` is called a **raw type**:

```java
List raw = new ArrayList();               // raw type: no <...> at all
raw.add("Ada");
raw.add(42);                              // compiles: anything goes in

String first = (String) raw.get(0);       // every read needs a cast
String second = (String) raw.get(1);      // the 42 is found only here
```

The compiler accepts all of it. The mistake shows up only at run time, on the line that *reads* the bad element, which may be far from the line that added it ([Exercise 1](../../code/part-1-core-java/14-generics/Ex1RawVsTyped.java)):

```text
cast of element 1 -> java.lang.ClassCastException: class java.lang.Integer cannot be cast to class java.lang.String (java.lang.Integer and java.lang.String are in module java.base of loader 'bootstrap')
```

javac does notice that something is off. Compiling the file prints a short note, and `-Xlint:unchecked` asks for the details:

```text
$ javac -d out Ex1RawVsTyped.java
Note: Ex1RawVsTyped.java uses unchecked or unsafe operations.
Note: Recompile with -Xlint:unchecked for details.

$ javac -Xlint:unchecked -d out Ex1RawVsTyped.java
Ex1RawVsTyped.java:18: warning: [unchecked] unchecked call to add(E) as a member of the raw type List
        raw.add("Ada");
               ^
  where E is a type-variable:
    E extends Object declared in interface List
Ex1RawVsTyped.java:19: warning: [unchecked] unchecked call to add(E) as a member of the raw type List
        raw.add(42);                              // compiles: anything goes in
               ^
  where E is a type-variable:
    E extends Object declared in interface List
2 warnings
```

These are **warnings**, not errors: the class file is still written. With a type argument, the same mistake becomes a compile **error**, and the casts disappear:

```java
List<String> typed = new ArrayList<>();
typed.add("Ada");
String name = typed.get(0);               // no cast: the compiler knows
typed.add(42);                            // rejected
```

```text
Ex1RawVsTyped.java:33: error: incompatible types: int cannot be converted to String
        typed.add(42);
                  ^
1 error
```

```mermaid
flowchart LR
    subgraph Raw["raw List"]
        R1["add(42) compiles"] --> R2["program runs"] --> R3["(String) get(1)<br/>throws ClassCastException"]
    end
    subgraph Typed["List of String"]
        T1["add(42)"] --> T2["javac: incompatible types<br/>no class file, nothing runs"]
    end
```

That's the whole point of generics: **move type errors from run time to compile time**, and drop the casts. Raw types exist only so that old code keeps compiling. Don't write them in new code.

---

## Generic classes

A class can have its own **type parameter**, written in angle brackets after its name. Inside the class, `T` is used like any other type:

```java
class Ex2Box<T> {
    private T value;

    Ex2Box(T value) {
        this.value = value;
    }

    T get() {
        return value;
    }

    void set(T value) {
        this.value = value;
    }
}
```

`T` is a placeholder. Each **use** of the class fills it in with a type argument, and the compiler checks every call against that:

```java
Ex2Box<String> word = new Ex2Box<>("hello");
Ex2Box<Integer> number = new Ex2Box<>(41);
String w = word.get();                     // no cast needed
number.set(number.get() + 1);              // unboxing, then boxing (lesson 13)

word                    // Box(hello)
w.toUpperCase()         // HELLO
number                  // Box(42)
```

```mermaid
flowchart TB
    C["one class: Ex2Box with type parameter T<br/>T get(), void set(T value)"]
    C --> S["Ex2Box of String<br/>get() returns String<br/>set() accepts only String"]
    C --> I["Ex2Box of Integer<br/>get() returns Integer<br/>set() accepts only Integer"]
    C --> P["Ex2Box of Ex2Pair of String, Double<br/>type arguments can be generic too"]
```

One class, written once, works for every element type, and each use is still fully type-checked: `Integer n = word.get();` is `error: incompatible types: String cannot be converted to Integer` ([Exercise 2](../../code/part-1-core-java/14-generics/Ex2GenericClasses.java)).

### The diamond `<>`

`new Ex2Box<>("hello")` leaves the type argument out of the `new`. The empty **diamond** `<>` tells the compiler to work it out from the variable's type (or the constructor arguments). The long form `new Ex2Box<String>("hello")` means exactly the same. Leaving out the diamond entirely, `new Ex2Box("hello")`, is something else: a raw type, which compiles with unchecked warnings.

### Several type parameters, and generic records

A class can take more than one type parameter, separated by commas. Records (lesson 11) can be generic too, which makes a typed pair a one-liner:

```java
record Ex2Pair<A, B>(A first, B second) {
    Ex2Pair<B, A> swap() {                 // the types swap places too
        return new Ex2Pair<>(second, first);
    }
}

Ex2Pair<String, Integer> entry = new Ex2Pair<>("apples", 3);
Ex2Pair<Integer, String> swapped = entry.swap();

entry                        // Ex2Pair[first=apples, second=3]
entry.first().length()       // 6: first() returns a String
swapped.first() + 10         // 13: now first() returns an Integer
```

### Naming conventions

By convention, type parameters are single capital letters, so they can't be confused with class names. The JDK uses these consistently:

| Letter | Meaning | You've seen it in |
|---|---|---|
| `T` | "type", the general case | `Comparable<T>`, `Ex2Box<T>` |
| `E` | element of a collection | `List<E>`, `Set<E>` |
| `K`, `V` | key and value | `Map<K, V>` |
| `R` | result | `Function<T, R>` (lesson 15) |
| `S`, `U` or `A`, `B` | further types, in order | `Ex2Pair<A, B>` |

---

## Generic methods

A **method** can have its own type parameter too, even inside a class that isn't generic. It is declared in angle brackets **before the return type**:

```java
static <T> T firstOrDefault(List<T> list, T fallback) {
    return list.isEmpty() ? fallback : list.get(0);
}
```

Read it as: "for any type `T`, take a list of `T` and a `T`, and return a `T`". At each call the compiler **infers** `T` from the arguments, so you almost never write it:

```java
List<String> names = List.of("Ada", "Grace", "Linus");
List<Integer> scores = List.of();

firstOrDefault(names, "nobody")    // Ada       (T = String)
firstOrDefault(scores, 0)          // 0         (T = Integer: the list is empty)

Ex3GenericMethods.<String>firstOrDefault(names, "?")   // Ada, with T written out
```

The explicit form `Class.<Type>method(...)` is rarely needed: it helps when the compiler has nothing to infer `T` from (like `List.<String>of()` with no target type), and it shows up in compiler errors. Inference has to find **one** `T` that fits every argument. A `List<Integer>` with a `String` fallback has none ([Exercise 3](../../code/part-1-core-java/14-generics/Ex3GenericMethods.java)):

```text
Ex3GenericMethods.java:52: error: method firstOrDefault in class Ex3GenericMethods cannot be applied to given types;
        Object bad = firstOrDefault(scores, "none");
                     ^
  required: List<T>,T
  found:    List<Integer>,String
  reason: inference variable T has incompatible bounds
    equality constraints: Integer
    lower bounds: String
  where T is a type-variable:
    T extends Object declared in method <T>firstOrDefault(List<T>,T)
1 error
```

"Equality constraints: Integer" comes from `List<T>` = `List<Integer>`, so `T` must be exactly `Integer`, and a `String` doesn't fit. Errors about generics are long, but they follow this shape: what was **required**, what was **found**, and the **reason**.

Methods can have several type parameters as well. Exercise 3's `static <K, V> Map<V, K> invert(Map<K, V> map)` turns `{one=1, three=3, two=2}` into `{1=one, 2=two, 3=three}`, with `K` and `V` inferred as `String` and `Integer`.

---

## Bounded type parameters

Inside `firstOrDefault`, `T` could be anything, so the only methods you may call on a `T` are those of `Object`. To find the **largest** element, the method needs `compareTo`. A **bound** promises it:

```java
static <T extends Comparable<T>> T max(List<T> items) {
    T best = items.get(0);
    for (T item : items) {
        if (item.compareTo(best) > 0) {          // allowed: T is Comparable
            best = item;
        }
    }
    return best;
}
```

`<T extends Comparable<T>>` means "`T` may be any type that can be compared with other `T`s". In a bound, `extends` is used for interfaces too (never `implements`). The bound works in both directions: the method body may call `compareTo`, and callers may only pass suitable types ([Exercise 4](../../code/part-1-core-java/14-generics/Ex4BoundedTypes.java)):

```java
max(List.of(3, 17, 8))                               // 17
max(List.of("pear", "apple", "zucchini", "fig"))     // zucchini
max(List.of(new Ex4Version(1, 9), new Ex4Version(2, 0), new Ex4Version(1, 12)))
                                                     // Ex4Version[major=2, minor=0]
```

`Integer` and `String` implement `Comparable` already (lesson 13); `Ex4Version` is a record that implements `Comparable<Ex4Version>` itself. `max(points)` with a list of plain `Ex4Point` records is rejected with the same kind of error as above, `error: method max in class Ex4BoundedTypes cannot be applied to given types`, whose reason lists `equality constraints: Ex4Point` and `upper bounds: Comparable<T>`: an `Ex4Point` isn't a `Comparable`.

A bound can also be a class. `<T extends Number>` accepts `Integer`, `Double`, `Long` and the other number wrappers, and lets the code call `Number`'s methods such as `doubleValue()`:

```java
static <T extends Number> double total(List<T> numbers) {
    double sum = 0;
    for (T n : numbers) {
        sum += n.doubleValue();
    }
    return sum;
}

total(List.of(1, 2, 3))        // 6.0
total(List.of(0.5, 0.25))      // 0.75
```

Classes take bounds the same way: `class Ex4Stats<T extends Number>`. Then `new Ex4Stats<>(List.of(2, 3, 7)).average()` is `4.0`, while `Ex4Stats<String>` gives `error: type argument String is not within bounds of type-variable T`.

---

## Wildcards

### A `List<Integer>` is not a `List<Number>`

`Integer` is a subclass of `Number`, so an `Integer` can go anywhere a `Number` is expected (lesson 09). It's natural to expect the same of lists, but it isn't so ([Exercise 5](../../code/part-1-core-java/14-generics/Ex5Wildcards.java)):

```text
Ex5Wildcards.java:60: error: incompatible types: List<Integer> cannot be converted to List<Number>
        List<Number> asNumbers = ints;
                                 ^
1 error
```

The reason is what you could do **through** the `List<Number>` variable. Adding a `Double` to a `List<Number>` is legal. If `asNumbers` were allowed, `asNumbers.add(2.5)` would put a `Double` into the list that `ints` still calls a `List<Integer>`, and the next `int i = ints.get(...)` would fail at run time. Generics refuse that at compile time: `List<A>` and `List<B>` are unrelated types, however `A` and `B` are related. This is called being **invariant**.

### Arrays do it the other way

Arrays are older than generics and follow the opposite rule: a `String[]` **is** an `Object[]` (arrays are **covariant**). So the same mistake compiles, and the array has to check every store at run time ([Exercise 6](../../code/part-1-core-java/14-generics/Ex6ArraysVsLists.java)):

```java
String[] strings = {"a", "b"};
Object[] objects = strings;        // compiles: arrays are covariant
objects[0] = "c";                  // fine: it's a String
objects[1] = 42;                   // compiles, but the array is a String[]
```

The last line throws `java.lang.ArrayStoreException: java.lang.Integer`. The list version, `List<Object> objectList = stringList;`, doesn't compile at all (`error: incompatible types: List<String> cannot be converted to List<Object>`). Again: generics catch at compile time what arrays catch at run time.

### `? extends`: read from it

Still, a method that **sums** numbers should accept a `List<Integer>` and a `List<Double>`. A **wildcard** `?` means "some type I don't name", and a bounded wildcard limits which:

```java
static double sum(List<? extends Number> nums) {     // a producer: we only read
    double total = 0;
    for (Number n : nums) {
        total += n.doubleValue();
    }
    return total;
}

sum(List.of(1, 2, 3))       // 6.0
sum(List.of(1.5, 2.5))      // 4.0
```

`List<? extends Number>` means "a list of some subtype of `Number`". Whatever that type is, each element **is a** `Number`, so reading is safe. Adding is not, because the compiler doesn't know which subtype it is: it might be a `List<Double>`, so even `nums.add(1)` is rejected:

```text
Ex5Wildcards.java:39: error: incompatible types: int cannot be converted to CAP#1
        nums.add(1);
                 ^
  where CAP#1 is a fresh type-variable:
    CAP#1 extends Number from capture of ? extends Number
1 error
```

`CAP#1` is the compiler's name for "the unknown type behind this `?`".

### `? super`: write into it

The opposite case is a method that **fills** a list with `Integer`s. It should accept a `List<Integer>`, but also a `List<Number>` or a `List<Object>`, since an `Integer` fits in all of them:

```java
static void addCounting(List<? super Integer> out, int count) {   // a consumer: we only write
    for (int i = 1; i <= count; i++) {
        out.add(i);
    }
}
```

After `addCounting(numbers, 3)` and `addCounting(objects, 2)`, the lists are `[1, 2, 3]` and `[1, 2]`. Reading **back** from a `List<? super Integer>` only gives you an `Object`, because the list might be a `List<Object>` holding anything. `Integer first = out.get(0);` fails with `error: incompatible types: CAP#1 cannot be converted to Integer`.

```mermaid
flowchart BT
    LI["List of Integer"]
    LN["List of Number"]
    LO["List of Object"]
    LD["List of Double"]
    EX["List of ? extends Number<br/>read Numbers out"]
    SU["List of ? super Integer<br/>put Integers in"]
    LI --> EX
    LD --> EX
    LN --> EX
    LI --> SU
    LN --> SU
    LO --> SU
    LI -. "NOT a subtype" .-> LN
```

An arrow means "can be passed where the upper type is expected". `List<Integer>` and `List<Number>` are not connected; both reach the wildcard types instead.

### PECS

Which wildcard to use is summed up as **PECS: Producer Extends, Consumer Super**.

- If the parameter **produces** values that your method reads, use `? extends T`.
- If it **consumes** values that your method writes, use `? super T`.
- If it does both, use plain `T`, without a wildcard.

A copy method uses both at once:

```java
static <T> void copy(List<? extends T> src, List<? super T> dst) {
    for (T item : src) {
        dst.add(item);
    }
}
```

```mermaid
flowchart LR
    SRC["src: List of ? extends T<br/>the producer"] -- "read a T" --> M["copy"]
    M -- "write a T" --> DST["dst: List of ? super T<br/>the consumer"]
```

`copy(doubles, numbers)` reads `Double`s and writes them into a `List<Number>`, giving `[1, 2, 3, 1.5, 2.5]`. The JDK's `Collections.copy(List<? super T> dest, List<? extends T> src)` uses the same two wildcards. The plain `?` (an **unbounded** wildcard, as in `List<?>`) means "a list of something": you can read `Object`s and ask for its `size()`, which is enough for methods that don't care about the element type.

---

## Type erasure: what generics can't do

Generics are a **compile-time** feature. javac checks every type argument, then **erases** them: in the class file, `T` becomes its bound (`Object` when there is none), and javac adds the casts you no longer write. `javap -s` shows the erased form, the **descriptor**, under each method of Exercise 4 (an excerpt; the constructor and `main` are left out):

```text
$ javap -s -cp out Ex4BoundedTypes
  static <T extends java.lang.Comparable<T>> T max(java.util.List<T>);
    descriptor: (Ljava/util/List;)Ljava/lang/Comparable;

  static <T extends java.lang.Number> double total(java.util.List<T>);
    descriptor: (Ljava/util/List;)D
```

The first line is the generic signature, kept in the class file only as extra information. The descriptor is what the JVM actually uses: a plain `List` in, a `Comparable` out. In the same way, `javap -c` shows that `String w = word.get();` in Exercise 2 compiles to a call of `Ex2Box.get:()Ljava/lang/Object;` followed by `checkcast` `java/lang/String`: the cast from the raw-type code at the top of this lesson, written by javac instead of you. Since javac has already checked what went into the box, it only fails if raw types were used to sneak a wrong element in.

```mermaid
flowchart LR
    S["source<br/>Ex2Box of String<br/>String w = word.get()"] --> J["javac<br/>checks every type argument"]
    J --> E["erases them"]
    E --> B["bytecode<br/>get() returns Object<br/>plus checkcast String"]
    B --> V["JVM at run time<br/>sees only Ex2Box,<br/>no type argument"]
```

So at run time, a `List<String>` and a `List<Integer>` are the same class ([Exercise 7](../../code/part-1-core-java/14-generics/Ex7TypeErasure.java)):

```java
words.getClass() == numbers.getClass()    // true
words.getClass().getName()                // java.util.ArrayList
```

Everything the JVM would need the type argument for is therefore forbidden:

| You can't write | Because | javac says |
|---|---|---|
| `new T()` | the JVM doesn't know what `T` is | `error: unexpected type` (`required: class`, `found: type parameter T`) |
| `o instanceof List<String>`, with `o` an `Object` | the object doesn't remember `<String>` | `error: Object cannot be safely cast to List<String>` |
| `List<int>` | erasure turns `T` into `Object`, and an `int` isn't an object | `error: unexpected type` (`required: reference`, `found: int`) |

The fixes are simple. Let the caller pass in the object (Exercise 7's `Ex7Factory` takes a prototype in its constructor). Test with `o instanceof List<?> list`, which is allowed because it claims nothing about the elements. And use the wrapper type: `List<Integer>`, with autoboxing converting `int` values on the way in and out (lesson 13). This erasure is also the reason raw types still exist: a raw `List` is exactly what the JVM sees anyway.

---

## Generic types you already use

Most of the generics you'll meet are in the JDK, and their declarations should now read naturally:

| Declaration in the JDK | Means |
|---|---|
| `interface List<E>` | a list of elements of type `E` |
| `interface Map<K, V>` | keys of type `K`, values of type `V` |
| `interface Comparable<T>` | "can be compared with a `T`": `int compareTo(T o)` |
| `static <E> List<E> of(E... elements)` | `List.of` is a generic method; `E` is inferred |
| `static <T extends Comparable<? super T>> void sort(List<T> list)` | `Collections.sort`: a bound with a wildcard inside |

The last line reads: "`T` must be comparable with `T` **or a supertype** of `T`", which also allows a class that inherits `compareTo` from its parent. Lesson 15 adds the interfaces behind lambdas, such as `Function<T, R>` ("takes a `T`, returns an `R`"): ordinary generic interfaces.

---

## Full example

### [`LeaderboardDemo.java`](../../code/part-1-core-java/14-generics/LeaderboardDemo.java)

`LeaderboardDemo` defines one generic class, `Leaderboard<T extends Comparable<T>>`, and uses it twice: once for a record `Score(String player, int points)` that compares by points, and once for plain `String`s. Its `ranking()` method returns a `List<Ranked<T>>`, built from a generic record `Ranked<T>(int rank, T item)`. `LeaderboardDemo` itself adds a generic `printAll`, `average(List<? extends Number>)`, which reads, and `collectPoints(List<Score>, List<? super Integer>)`, which writes.

```text
best: Score[player=grace, points=150]
ranking:
  Ranked[rank=1, item=Score[player=grace, points=150]]
  Ranked[rank=2, item=Score[player=ada, points=120]]
  Ranked[rank=3, item=Score[player=alan, points=110]]
  Ranked[rank=4, item=Score[player=linus, points=95]]
winner's name in capitals: GRACE
words, last alphabetically first:
  Ranked[rank=1, item=zucchini]
  Ranked[rank=2, item=pear]
  Ranked[rank=3, item=apple]
points: [120, 150, 2.5], average 90.83333333333333
average of List<Integer>: 2.3333333333333335
```

`ranked.get(0).item()` is a `Score` with no cast, so `.player().toUpperCase()` works directly. The same `Leaderboard` class ranks strings alphabetically because `String`'s `compareTo` is alphabetical. `collectPoints` writes `Integer`s into a `List<Number>`, which then also takes a `Double`, and `average` accepts both that list and a `List<Integer>`.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/14-generics/`](../../code/part-1-core-java/14-generics/). Compile and run it from there:

```bash
cd code/part-1-core-java/14-generics
javac -d out *.java
java -cp out LeaderboardDemo
java -cp out Ex1RawVsTyped      # ...and so on for each class
```

Compiling the folder prints `Note: Ex1RawVsTyped.java uses unchecked or unsafe operations.` and a second note line. That is Exercise 1's raw `List` on purpose; it's a warning, and all classes are still compiled.

### 1. Raw types vs type arguments: [`Ex1RawVsTyped.java`](../../code/part-1-core-java/14-generics/Ex1RawVsTyped.java)

```text
raw list: [Ada, 42]
first: Ada
cast of element 1 -> java.lang.ClassCastException: class java.lang.Integer cannot be cast to class java.lang.String (java.lang.Integer and java.lang.String are in module java.base of loader 'bootstrap')
typed list: [Ada, Grace], get(1) = Grace
length of get(1): 5
```

The raw list accepts an `Integer` next to a `String`, and the problem appears only when a cast fails. The typed list needs no casts, and its header shows `typed.add(42)` rejected at compile time.

### 2. Generic classes and records: [`Ex2GenericClasses.java`](../../code/part-1-core-java/14-generics/Ex2GenericClasses.java)

```text
Box(hello) HELLO
Box(42) 84
Ex2Pair[first=apples, second=3] -> first is a String: 6 letters
Ex2Pair[first=3, second=apples] -> first is an Integer: 13
Box(Ex2Pair[first=pi, second=3.14159]), second = 3.14159
```

The same `Ex2Box` class holds a `String`, an `Integer` and even a nested `Ex2Pair<String, Double>`, and `get()` returns the right type each time. `swap()` returns an `Ex2Pair<B, A>`, so the compiler knows the types swapped too.

### 3. Generic methods and inference: [`Ex3GenericMethods.java`](../../code/part-1-core-java/14-generics/Ex3GenericMethods.java)

```text
first name: Ada, first score: 0
last name: Linus
with explicit <String>: Ada
{one=1, three=3, two=2} inverted: {1=one, 2=two, 3=three}
```

`T` is inferred from the arguments at each call, and can be written out with `Ex3GenericMethods.<String>firstOrDefault(...)`. `invert` has two type parameters and returns a `Map<V, K>`; both maps are `TreeMap`s, so they print sorted by key.

### 4. Bounded type parameters: [`Ex4BoundedTypes.java`](../../code/part-1-core-java/14-generics/Ex4BoundedTypes.java)

```text
max of ints:     17
max of strings:  zucchini
max of versions: Ex4Version[major=2, minor=0]
total of ints:    6.0
total of doubles: 0.75
average:          4.0
points (no max): [Ex4Point[x=1, y=2], Ex4Point[x=3, y=4]]
```

One `max` serves integers, strings and a `Comparable` record, and `total` and `Ex4Stats` call `doubleValue()` thanks to `extends Number`. The header shows the errors for `max` of non-`Comparable` points and for `Ex4Stats<String>`.

### 5. Wildcards and PECS: [`Ex5Wildcards.java`](../../code/part-1-core-java/14-generics/Ex5Wildcards.java)

```text
sum(ints) = 6.0
sum(doubles) = 4.0
numbers = [1, 2, 3], objects = [1, 2, not a number]
read back as Object: 1
after copy: [1, 2, 3, 1.5, 2.5], sum = 10.0
```

`sum` reads from any `List<? extends Number>`, `addCounting` writes into a `List<Number>` or a `List<Object>`, and `copy` uses both wildcards. The header shows the three compile errors: the `List<Number>` assignment, adding through `? extends`, and reading an `Integer` through `? super`.

### 6. Covariant arrays vs invariant lists: [`Ex6ArraysVsLists.java`](../../code/part-1-core-java/14-generics/Ex6ArraysVsLists.java)

```text
strings[0] = c
objects[1] = 42 -> java.lang.ArrayStoreException: java.lang.Integer
anyList.get(0) = a, size 2
read through ? extends Object: a
```

A `String[]` used as an `Object[]` compiles but rejects the `Integer` at run time. A `List<String>` can't be used as a `List<Object>` at all (see the header), only as a `List<?>` or a `List<? extends Object>`, which are safe because they allow reading only.

### 7. Type erasure: [`Ex7TypeErasure.java`](../../code/part-1-core-java/14-generics/Ex7TypeErasure.java)

```text
same class at run time: true
class name: java.util.ArrayList
a list of 2 elements / a list of 3 elements / not a list
counts = [5], c + 1 = 6
factory makes: template
```

Both lists are plain `ArrayList`s at run time. `instanceof List<?>` works where `List<String>` can't, `List<Integer>` with autoboxing replaces `List<int>`, and `Ex7Factory` takes its object from the caller instead of calling `new T()`. The header has all three errors.

## Recap

- Generics let the compiler check what a class holds: a wrong element is a compile error instead of a `ClassCastException`, and reads need no casts. Raw types like `List` compile only with an unchecked warning; don't use them.
- A **generic class** declares type parameters after its name (`class Box<T>`, `record Pair<A, B>(A first, B second)`). Each use fills them in, and the **diamond** `new Box<>(...)` lets the compiler infer them.
- Type parameter names are single letters by convention: `T` type, `E` element, `K`/`V` key and value, `R` result.
- A **generic method** declares its type parameter before the return type (`static <T> T firstOrDefault(List<T> list, T fallback)`); the compiler infers `T` at each call.
- A **bound** (`<T extends Comparable<T>>`, `<T extends Number>`) restricts the type arguments and lets the code call the bound's methods.
- `List<Integer>` is **not** a `List<Number>` (generics are invariant), while `String[]` **is** an `Object[]` (arrays are covariant, and fail with `ArrayStoreException` instead).
- Wildcards: `? extends T` to read (producer), `? super T` to write (consumer), plain `T` to do both: **PECS**.
- **Type erasure:** type arguments exist only at compile time. So no `new T()`, no `instanceof List<String>` on an `Object`, and no primitives as type arguments: use `List<Integer>`.

---

<!-- nav -->
[← 13 — Collections (`List`, `Set`, `Map`)](13-collections.md) · [📋 Roadmap](../ROADMAP.md) · [15 — Lambdas & functional interfaces →](15-lambdas-and-functional-interfaces.md)
<!-- /nav -->
