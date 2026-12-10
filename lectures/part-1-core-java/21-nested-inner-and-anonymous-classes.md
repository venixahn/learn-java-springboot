# 21 — Nested, inner & anonymous classes

<!-- nav -->
[← 20 — Reflection (how frameworks read your code)](20-reflection.md) · [📋 Roadmap](../ROADMAP.md) · [22 — Dates & times (`java.time`) →](22-dates-and-times.md)
<!-- /nav -->

> **Goal:** Know the four kinds of classes declared inside other code (static nested, inner, local and anonymous), what each one can see, how it is created and compiled, and pick the right one, preferring `static` unless the outer object is really needed.

## Classes inside classes

So far almost every class has been **top-level**: declared directly in a file. Java also lets you declare a class *inside* another class, or even inside a method. You have already met a few without much comment: `Map.Entry` (lesson 13) is an interface nested in `Map`, lesson 18 had a `private static class Ex5Nested`, and lessons 10 and 15 wrote anonymous classes like `new Ex6Check() { ... }`.

There are four kinds. Where the class is declared, and whether it says `static`, decides which kind it is:

```mermaid
flowchart TD
    Q["Where is the class declared?"]
    Q -- "directly in a class body" --> S{"marked static?"}
    Q -- "inside a method or block" --> N{"does it have a name?"}
    S -- "yes" --> SN["static nested class<br/>no outer object"]
    S -- "no" --> IN["inner class<br/>tied to one outer object"]
    N -- "yes" --> LC["local class<br/>visible only in that block"]
    N -- "no" --> AC["anonymous class<br/>declared and instantiated in one expression"]
    SN --- M["member classes"]
    IN --- M
    LC --- L["can capture effectively<br/>final local variables"]
    AC --- L
```

| Kind | Declared | Has an outer object? | Created with |
|---|---|---|---|
| static nested | class body, `static class B` | no | `new A.B()` |
| inner | class body, `class B` | yes, always one | `a.new B()`, or `new B()` inside `A` |
| local | method body, `class B` | yes, if declared in an instance method | `new B()`, only in that block |
| anonymous | an expression, `new X() { ... }` | yes, if created in an instance method | that one expression (a new object each time it runs) |

"Inner class" is the official name for every non-static one: member inner, local and anonymous classes are all inner classes in the Java Language Specification. In everyday speech "inner class" usually means the member kind, and this lesson uses it that way.

Why nest at all? A class that only makes sense next to another one (an iterator for a collection, a builder for a product, an entry of a map) belongs **with** it. Nesting keeps the helper out of the package's namespace, lets it be `private`, and gives it access to the outer class's private members.

---

## Static nested classes

A **static nested class** is an ordinary class that happens to live inside another one. It has no link to any outer object, so creating one needs no outer object ([Exercise 1](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex1StaticNested.java)):

```java
class Ex1Geometry {
    private static int pointsCreated = 0;
    private String label = "geometry";

    static class Point {
        final int x, y;
        Point(int x, int y) { this.x = x; this.y = y; pointsCreated++; }   // outer's private static
    }
}

Ex1Geometry.Point p = new Ex1Geometry.Point(3, 4);   // no Ex1Geometry object needed
```

Outside the outer class, the nested class's name is `Outer.Nested`. Inside, plain `Point` works. The nested class sees all of the outer class's **static** members, `private` ones included. Instance fields are a different matter: there is no outer object to read them from.

```text
Ex1StaticNested.java:21: error: non-static variable label cannot be referenced from a static context
        String where() { return label; }
                                ^
```

This is the same message as using an instance field from `static void main` (lesson 08), for the same reason. A nested class is a **member**, so it can have any of the four access levels from lesson 18. A `private static class Counter` is usable inside `Ex1Geometry` only; from another class, `Ex1Geometry.Counter.report()` gives `error: Counter has private access in Ex1Geometry`.

### Typical uses

- **Helper types** that belong to one class: `Ex1Geometry.Point`, the `Playlist.Track` record in the full example.
- **`Map.Entry<K, V>`**, a static nested interface of `Map`. Its binary name is `java.util.Map$Entry`, and `Map.entry("ink", 7)` creates one (`ink=7`).
- **The Builder pattern.** A builder collects settings step by step and then creates an object, usually an immutable one. It must exist *before* the object it builds, so it can't be inner:

```java
Playlist road = Playlist.builder("Road trip")
        .add("Overture", 95)
        .add("Highway", 241)
        .build();
```

Each `add` returns the builder itself (`return this;`), which allows the chain. The `Playlist` constructor is `private`, so `build()` is the only way to get a playlist; the nested `Builder` may call it because it is inside `Playlist` (see "Private access both ways" below).

---

## Inner classes

Drop the `static` and you get an **inner class**. Every inner object is created *for* one outer object and keeps a hidden reference to it. Through that reference it can use the outer object's instance fields and methods, private ones included ([Exercise 2](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex2InnerClass.java)):

```java
class Ex2Account {
    private final String owner;
    private int balance;
    private int nextId = 1;

    class Transaction {
        private final int id;
        private final int amount;

        Transaction(int amount) {
            this.id = nextId++;            // the account's field
            this.amount = amount;
        }

        void apply() { balance += amount; }
        String describe() { return owner + " #" + id + ": " + amount; }
    }

    Transaction deposit(int amount) {
        Transaction t = new Transaction(amount);   // outer object: this
        t.apply();
        return t;
    }
}
```

Inside `Ex2Account`, `new Transaction(...)` uses `this` as the outer object. Anywhere else you name the outer object explicitly, with the unusual syntax `outer.new Inner(...)`:

```java
Ex2Account ana = new Ex2Account("Ana", 100);
Ex2Account ben = new Ex2Account("Ben", 50);
Ex2Account.Transaction t1 = ana.deposit(25);
Ex2Account.Transaction t2 = ana.new Transaction(-40);
Ex2Account.Transaction t3 = ben.new Transaction(10);
```

```mermaid
flowchart LR
    T1["t1: Transaction<br/>id 1, amount 25"] -- "hidden outer reference" --> A["Ex2Account<br/>owner Ana, balance 85"]
    T2["t2: Transaction<br/>id 2, amount -40"] -- "hidden outer reference" --> A
    T3["t3: Transaction<br/>id 1, amount 10"] -- "hidden outer reference" --> B["Ex2Account<br/>owner Ben, balance 60"]
```

Each account numbers its own transactions, so Ana has `#1` and `#2` and Ben has his own `#1`. Without an outer object there is nothing for `nextId` or `balance` to refer to, and javac refuses:

```text
Ex2InnerClass.java:65: error: an enclosing instance that contains Ex2Account.Transaction is required
        Ex2Account.Transaction t4 = new Ex2Account.Transaction(5);
                                    ^
```

### `Outer.this`

Inside an inner class, `this` is the inner object. The outer object is `Outer.this`. Usually you don't need it, because a plain name like `owner` is looked up in the inner class first, then in the outer class. When a name is **shadowed** (hidden by a closer declaration with the same name), the qualified form picks the right one. With a local `String owner = "local variable";` in a `Transaction` method, `owner + " / " + this.id + " / " + Ex2Account.this.owner` gives `local variable / 1 / Ana`: the local, the transaction's field, and the account's field.

### The memory-retention pitfall

The hidden reference is a real field. javac adds it to the inner class and calls it `this$0`; reflection (lesson 20) can list it ([Exercise 3](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex3InnerRetention.java)):

```java
class Ex3Report {
    private final int[] data = new int[1_000_000];      // about 4 MB
    private final String title;

    class InnerSummary {                                 // uses title and data
        String text() { return title + " (" + data.length + " values)"; }
    }
    static class NestedSummary { private final String text; ... }   // a copied String
}
```

```text
InnerSummary fields:
  Ex3Report this$0   <- added by javac
NestedSummary fields:
  String text
```

So an inner object keeps its outer object **reachable**, and the garbage collector (lesson 25) can't free anything reachable. If the inner object lives long (stored in a list, a cache, or handed to another part of the program), the whole outer object stays in memory with it, even when nobody else uses the outer object any more:

```mermaid
flowchart LR
    V1["variable inner"] --> IS["InnerSummary"]
    IS -- "this$0" --> R1["Ex3Report Q1"]
    R1 --> D1["int array, about 4 MB<br/>still reachable"]
    V2["variable nested"] --> NS["NestedSummary"]
    NS --> TX["String text"]
    R2["Ex3Report Q2"] --> D2["int array, about 4 MB<br/>unreachable, can be freed"]
```

Both summaries print the same text, but only the inner one still holds its report (`inner summary still holds: Ex3Report[Q1]`). The static nested summary copied the two values it needed and let the rest go.

Since JDK 18, javac leaves `this$0` out of an inner class that never uses the outer object (Exercise 3's `Label` class has no fields at all), but creating one still requires an outer object, and any use of the outer object (its fields, its methods, or `Outer.this`) brings the reference back. The rule of thumb:

> Make a nested class `static` unless it really needs the outer object.

---

## Local classes

A **local class** is declared inside a method (or any block) and is visible only there, like a local variable. It can use the method's parameters and local variables ([Exercise 4](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex4LocalClass.java)):

```java
List<String> labels(List<Integer> weights, int limit) {
    String heavy = "HEAVY";

    class Label {
        private final int weight;
        Label(int weight) { this.weight = weight; }

        String text() {
            String tag = weight > limit ? " " + heavy : "";
            return weight + " " + unit + tag;            // unit is a field
        }
    }

    List<String> result = new ArrayList<>();
    for (int w : weights) result.add(new Label(w).text());
    return result;                                      // [3 kg, 12 kg HEAVY, 7 kg]
}
```

The capture rule is the same one lesson 15 gave for lambdas: a local variable or parameter used inside the class must be **final or effectively final** (never assigned after its initialization). The class gets a *copy* of the value, so a variable that could change would make the copy and the original disagree. Only the error message is different; it says "inner class":

```text
Ex4LocalClass.java:37: error: local variables referenced from an inner class must be final or effectively final
                count++;
                ^
```

An assignment *after* the class counts too: adding `greeting = "hello";` later in the method gives the same error, and javac points at the use inside the class (`return greeting + "!";`), not at the assignment.

Fields are not captured. `unit` is read through `Ex4LocalClass.this`, like any code in an instance method would, and fields may change freely. The one-element array workaround from lesson 15 (`int[] box = {0}` here) works as well.

Local **records, enums and interfaces** are also allowed (since Java 16) and are implicitly static, so they capture nothing: `record Pair(String key, int value) {}` inside `main` is a quick way to name a pair of values used only there.

Local classes are rare in practice; a lambda, an anonymous class or a private nested class usually reads better.

---

## Anonymous classes

Lesson 10 introduced the **anonymous class**, a class without a name that is declared and instantiated in one expression, and lesson 15 replaced most of them with lambdas. Here is the rest of the story.

The expression `new X(args) { body }` creates an object of a new, unnamed class that either:

- **implements** interface `X` (then `args` must be empty), or
- **extends** class `X`, passing `args` to `X`'s constructor.

An anonymous class can't declare a constructor (it has no name to give it), so passing arguments to the superclass constructor is how it gets set up. `Ex5Shape` is an abstract class with a constructor `Ex5Shape(String name)`, an abstract `area()` and a `describe()` that uses both ([Exercise 5](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex5AnonymousClass.java)):

```java
double side = 3;
Ex5Shape square = new Ex5Shape("square") {      // calls Ex5Shape("square")
    @Override
    double area() { return side * side; }       // captures side
};
square.describe();                               // square with area 9.0
```

Captured locals follow the same effectively-final rule as local classes. An anonymous class may also declare fields and extra methods, and initializer blocks (`{ ... }`) for setup work.

### Anonymous class or lambda?

A lambda can only implement a **functional interface**. Whenever that doesn't fit, an anonymous class still has a job. `Ex5Listener` declares `onStart` and `onFinish`, and `Ex5Shape` is an abstract class, so neither can be a lambda (the errors are kept in a comment in Exercise 5; file and line prefixes omitted, each from its own compile):

```text
error: incompatible types: Ex5Listener is not a functional interface
        Ex5Listener bad = job -> {};
                          ^
    multiple non-overriding abstract methods found in interface Ex5Listener
error: incompatible types: Ex5Shape is not a functional interface
        Ex5Shape bad2 = () -> 1.0;
                        ^
```

An anonymous class also has a place for **state**: Exercise 5's `Ex5Listener` implementation keeps a `private int running` field that `onStart` increments and `onFinish` decrements.

```mermaid
flowchart TD
    Q["Need a one-off implementation"] --> F{"Functional interface,<br/>no state needed?"}
    F -- "yes" --> L["lambda or method reference"]
    F -- "no" --> R{"Used in one place only,<br/>and short?"}
    R -- "yes" --> AN["anonymous class<br/>several methods, fields,<br/>abstract class with arguments"]
    R -- "no" --> NM["named class<br/>static nested if possible"]
```

When the body grows beyond a screenful, or the same thing is needed twice, give it a name: a private static nested class is easier to read and test.

### `this` inside an anonymous class

Lesson 15 showed that `this` in a lambda is the enclosing object, while `this` in an anonymous class is the anonymous object itself. Created in an instance method, an anonymous class is an inner class, so `Outer.this` reaches the enclosing object as well. Exercise 5 repeats lesson 15's `Runnable` pair (the anonymous one overrides `toString`) and adds a line that prints `Ex5AnonymousClass.this` from inside the anonymous class:

```text
lambda:    this = the Ex5AnonymousClass object
anonymous: this = the anonymous Runnable
anonymous: Ex5AnonymousClass.this = the Ex5AnonymousClass object
```

It also means an anonymous class created in an instance method has the same retention risk as any inner class: a listener registered somewhere long-lived keeps its creator alive.

---

## Nested records, enums and interfaces are static

A record, an enum or an interface declared inside a class is **implicitly static**, with or without the keyword. A record's fields are its components, an enum's constants are created once per class, and an interface has no instance fields at all, so none of them could use an outer object anyway ([Exercise 6](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex6ImplicitlyStatic.java)):

```java
class Ex6Order {
    private final String customer = "Ada";

    record Line(String item, int qty) {}
    enum Status { NEW, PAID, SHIPPED }
    interface Discount { int apply(int cents); }

    class Note {                        // inner, for comparison
        record Stamp(int day) {}        // allowed since Java 16
        static int notesWritten = 0;    // allowed since Java 16
    }
}
```

`Modifier.isStatic` reports `true` for `Line`, `Status`, `Discount` and `Stamp`, and `false` only for `Note`. So `new Ex6Order.Line("tea", 2)` needs no order, and a `customer` reference inside `Line` gives `non-static variable customer cannot be referenced from a static context`. Before Java 16, an inner class could not declare static members (apart from constants); since then it can, and that is what makes records allowed everywhere.

---

## What javac writes to disk

The JVM knows nothing about nesting in the source: every class, nested or not, becomes its own `.class` file, and its name tells you what kind it was. Part of the real `ls out` for this lesson's code (filtered with `ls out | grep -E 'Playlist|Ex5A|Greeter'`):

```text
Ex4LocalClass$1Greeter.class
Ex5AnonymousClass$1.class
Ex5AnonymousClass$2.class
Ex5AnonymousClass$3.class
Ex5AnonymousClass$4.class
Ex5AnonymousClass.class
Playlist$1$1Backwards.class
Playlist$1.class
Playlist$Builder.class
Playlist$Track.class
Playlist$TrackIterator.class
Playlist.class
PlaylistDemo.class
```

How `ls` sorts `$` against `.` depends on the locale; this one ran with `C.UTF-8`.

```mermaid
flowchart LR
    SN["member class, static or inner<br/>Builder in Playlist"] --> F1["Playlist$Builder.class"]
    AN["anonymous, the first<br/>one in Playlist"] --> F2["Playlist$1.class"]
    LC["local class Greeter<br/>in Ex4LocalClass"] --> F3["Ex4LocalClass$1Greeter.class"]
    NE["local class Backwards inside<br/>the anonymous Playlist$1"] --> F4["Playlist$1$1Backwards.class"]
```

- **Member** classes (static or inner): `Outer$Name`.
- **Anonymous** classes: `Outer$1`, `Outer$2`, … numbered in source order. In Exercise 5 the `Runnable` inside `compareThis()` comes first in the file, so it is `$1`, and the three in `main` are `$2`, `$3` and `$4`.
- **Local** classes: `Outer$1Name`. The number keeps two local classes with the same name in different methods apart.

`$` is a legal character in Java names, which is why javac uses it, and why you should not use it in your own. `getClass().getName()` returns these binary names, so they show up in stack traces and logs: a frame like `at Playlist$TrackIterator.next` is the inner iterator.

---

## Private access both ways

An outer class and its nested classes may use each other's `private` members, in both directions: in [Exercise 7](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex7Nestmates.java) the inner class calls the outer class's private static method, and the outer class reads the nested classes' private fields and calls a private method.

Since every class is a separate `.class` file, the JVM used to see two unrelated classes, and `private` meant "this class file only". To make the source rule work, javac generated hidden package-private synthetic accessor methods named `access$000` and so on. A small scratch class shows the difference: `N` has a `static class Nested { private int hidden = 7; }` and reads `new Nested().hidden`. Compiled for Java 10 and for Java 25, `javap -p` (which lists all members) gives:

```text
$ javac --release 10 -d out10 N.java && javap -p -cp out10 'N$Nested'
Compiled from "N.java"
class N$Nested {
  private int hidden;
  N$Nested();
  static int access$000(N$Nested);
}

$ javac -d out25 N.java && javap -p -cp out25 'N$Nested'
Compiled from "N.java"
class N$Nested {
  private int hidden;
  N$Nested();
}
```

**Java 11** added **nests** (JEP 181): the top-level class is the *nest host*, every class nested in it, at any depth, is a *nest member*, and the JVM itself allows private access between nestmates. javac records the nest in the class files (the `NestHost` and `NestMembers` attributes), so the bridge methods are gone:

```mermaid
flowchart TD
    H["nest host<br/>Ex7Nestmates"]
    H --- M1["Ex7Nestmates$Inner"]
    H --- M2["Ex7Nestmates$Nested"]
    H --- M3["Ex7Nestmates$1<br/>anonymous"]
    X["String, or any other class"] -. "private access refused" .-> H
```

Reflection can ask about it: `Inner.class.getNestHost()` is `Ex7Nestmates`, and `Nested.class.isNestmateOf(Inner.class)` is `true`. For everyday code nothing changes; private members of nested classes simply work, without extra hidden methods.

---

## Full example

### [`PlaylistDemo.java`](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/PlaylistDemo.java)

A small, immutable collection of tracks that works in a for-each loop. It uses all four kinds, plus a nested record:

| Part | Kind | Why that kind |
|---|---|---|
| `Playlist.Track` | nested record (static) | a helper type that needs no playlist |
| `Playlist.Builder` | static nested class | exists before the playlist it builds |
| `TrackIterator` | private inner class | walks *this* playlist's `tracks` array |
| `reversed()` | anonymous `Iterable` returning a local class `Backwards` | a one-off view, used in one place |

```java
public Iterator<Track> iterator() {
    return new TrackIterator();          // bound to this Playlist
}

private class TrackIterator implements Iterator<Track> {
    private int next = 0;
    public boolean hasNext() { return next < tracks.length; }   // Playlist.this.tracks
    public Track next() {
        if (!hasNext()) throw new NoSuchElementException("no track after #" + next + " in " + name);
        return tracks[next++];
    }
}
```

`Playlist implements Iterable<Track>`, so for-each calls `iterator()` and gets a fresh `TrackIterator`. Each iterator has its own position but shares the playlist's array. That is exactly the case where inner is right: the iterator is useless without its playlist. Outsiders see only the `Iterator<Track>` interface, because the class itself is `private`.

```text
Road trip:
  1. Overture     1:35
  2. Highway      4:01
  3. Night drive  5:12
total: 10:48
reversed: Night drive Highway Overture
a is at Night drive, b is at Overture
NoSuchElementException: no track after #3 in Road trip
IllegalStateException: a playlist holds at most 5 tracks
iterator class: Playlist$TrackIterator
builder class:  Playlist$Builder
```

The two iterators `a` and `b` move independently, and `a` throws once it runs past the end. The builder enforces the private static `MAX_TRACKS` limit. The track list uses `printf` and `formatted`, which format with the default locale (lesson 03); here they only format whole numbers without grouping.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/21-nested-inner-and-anonymous-classes/`](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/). Compile everything once, then run each class:

```bash
cd code/part-1-core-java/21-nested-inner-and-anonymous-classes
javac -d out *.java
java -cp out PlaylistDemo
java -cp out Ex1StaticNested      # ...and so on for each class
```

### 1. Static nested classes: [`Ex1StaticNested.java`](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex1StaticNested.java)

```text
(0, 0) to (3, 4) = 5.0
2 points created
class name: Ex1Geometry$Point
cups -> 3
pens -> 12
Map.entry: ink=7, type java.util.Map$Entry
```

Two `Point`s are created without any `Ex1Geometry` object, and each one bumps the outer class's private static counter, read back through a private nested helper. `Map.Entry` is a static nested interface of `Map`.

### 2. Inner classes and `Outer.this`: [`Ex2InnerClass.java`](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex2InnerClass.java)

```text
Ana #1: 25
Ana #2: -40
Ben #1: 10
Ana: 85, Ben: 60
shadowing: local variable / 1 / Ana
```

Each transaction numbers itself and changes the balance of the account it was created for, whether through `deposit` or `ana.new Transaction(-40)`. `Ex2Account.this.owner` reaches past a shadowing local variable.

### 3. The memory-retention pitfall: [`Ex3InnerRetention.java`](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex3InnerRetention.java)

```text
InnerSummary fields:
  Ex3Report this$0   <- added by javac
Label fields:
NestedSummary fields:
  String text
Q1 (1000000 values) / Q2 (1000000 values)
inner summary still holds: Ex3Report[Q1]
```

The inner summary carries a synthetic `this$0` field that still points at its 4 MB report; the static nested one holds only a `String`. `Label` is inner but never uses its report, so javac (JDK 18 and later) leaves the field out.

### 4. Local classes and capture: [`Ex4LocalClass.java`](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex4LocalClass.java)

```text
[3 kg, 12 kg HEAVY, 7 kg]
Step: 1, Tally: 2
hi! Ex4LocalClass$1Greeter
Pair[key=size, value=2] LARGE Ex4LocalClass$1Pair
```

The local `Label` reads a parameter, a local and a field. `Step` may only read `count`, while `Tally` changes the contents of a captured array; the two "effectively final" errors are in the file. The local record and enum are compiled as `$1Pair` and `$1Size`.

### 5. Anonymous classes: [`Ex5AnonymousClass.java`](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex5AnonymousClass.java)

```text
sorted by length: [fig, kiwi, banana, cherry]
square with area 9.0
start  backup (running: 1)
start  report (running: 2)
finish backup (running: 1)
lambda:    this = the Ex5AnonymousClass object
anonymous: this = the anonymous Runnable
anonymous: Ex5AnonymousClass.this = the Ex5AnonymousClass object
Ex5AnonymousClass$2, Ex5AnonymousClass$3, Ex5AnonymousClass$4
isAnonymousClass: true, superclass: Ex5Shape
```

An anonymous `Comparator`, a subclass of an abstract class with a constructor argument, and a two-method listener with a counter field. `this` and `Outer.this` are compared with a lambda, and the numbered class names follow source order.

### 6. Implicitly static members: [`Ex6ImplicitlyStatic.java`](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex6ImplicitlyStatic.java)

```text
Line                 static: true  member: true
Status               static: true  member: true
Discount             static: true  member: true
Note                 static: false member: true
Stamp                static: true  member: true
Line[item=tea, qty=2], PAID, 3500
note for Ada, notes: 1, Stamp[day=8]
```

`java.lang.reflect.Modifier` reports the nested record, enum and interface as `static` although none says so. Only the inner `Note` needs an order, and since Java 16 it may hold a static field and a nested record.

### 7. Nestmates: [`Ex7Nestmates.java`](../../code/part-1-core-java/21-nested-inner-and-anonymous-classes/Ex7Nestmates.java)

```text
inner reads outer: 42, outer's private static method
outer reads nested: inner's private field, 7, nested's private method
anonymous reads outer: 42
nest host of Inner:  Ex7Nestmates
nest host of anon:   Ex7Nestmates
nestmates? true, with String? false
nest members:
  Ex7Nestmates
  Ex7Nestmates$1
  Ex7Nestmates$Inner
  Ex7Nestmates$Nested
```

Private fields and methods are used in both directions, and the anonymous class reads a private field too. Reflection lists the nest: the host plus every class nested in it.

## Recap

- Four kinds of nested classes: **static nested** and **inner** (members of a class), **local** (named, inside a block) and **anonymous** (unnamed, one expression).
- A **static nested** class has no outer object; create it with `new Outer.Nested()`. It sees the outer class's static members, private ones too. Uses: helper types, builders, `Map.Entry`.
- An **inner** class holds a hidden reference to one outer object (`this$0`), reaches it as `Outer.this`, and is created with `outer.new Inner()` (or plain `new Inner()` inside the outer class).
- That reference keeps the outer object alive as long as the inner object lives. **Prefer `static`** unless the outer object is really needed.
- **Local** and **anonymous** classes can capture only **effectively final** locals: `local variables referenced from an inner class must be final or effectively final`. Fields are not captured.
- An **anonymous class** implements an interface or extends a class (`new X(args) { ... }`). Prefer a lambda for a functional interface; use an anonymous class for several methods, its own state, or an abstract class.
- In a lambda `this` is the enclosing object; in an anonymous class it is the anonymous object, and `Outer.this` is the enclosing one.
- Nested **records, enums and interfaces** are implicitly static. Since Java 16, inner classes may declare static members.
- Class files: `Outer$Inner.class`, `Outer$1.class` (anonymous, in source order), `Outer$1Local.class` (local).
- Outer and nested classes share private access both ways. Since Java 11 they are **nestmates** and the JVM allows it directly, without `access$000` synthetic accessor methods.

---

<!-- nav -->
[← 20 — Reflection (how frameworks read your code)](20-reflection.md) · [📋 Roadmap](../ROADMAP.md) · [22 — Dates & times (`java.time`) →](22-dates-and-times.md)
<!-- /nav -->
