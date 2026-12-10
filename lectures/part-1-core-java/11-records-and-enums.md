# 11 — Records & enums

<!-- nav -->
[← 10 — Interfaces & abstract classes](10-interfaces-and-abstract-classes.md) · [📋 Roadmap](../ROADMAP.md) · [12 — Exceptions →](12-exceptions.md)
<!-- /nav -->

> **Goal:** Replace hand-written data classes with one-line **records**, model a fixed set of choices with **enums**, and combine records with a `sealed` interface so that a `switch` can check every case at compile time.

## Records: data classes in one line

Lesson 08 built an immutable class by hand: private final fields, a constructor, getters, and (lesson 09) `equals`, `hashCode` and `toString`. For a plain point that is about 30 lines. A **record** says the same thing in one:

```java
record Point(int x, int y) { }
```

`int x, int y` is the record's list of **components**. From it, the compiler generates everything else:

```mermaid
flowchart LR
    R["record Point(int x, int y)"] --> F["private final int x<br/>private final int y"]
    R --> C["canonical constructor<br/>Point(int x, int y)<br/>assigns both fields"]
    R --> A["accessors<br/>x() and y()"]
    R --> E["equals and hashCode<br/>compare x and y"]
    R --> T["toString<br/>Point[x=3, y=4]"]
    R --> K["the class itself is final<br/>and extends java.lang.Record"]
```

You can check this with `javap -p`, which lists what is inside a compiled class (lesson 01). For the record in Exercise 1:

```text
final class Ex1Point extends java.lang.Record {
  private final int x;
  private final int y;
  Ex1Point(int, int);
  public final java.lang.String toString();
  public final int hashCode();
  public final boolean equals(java.lang.Object);
  public int x();
  public int y();
}
```

### Using a record

You create one with `new` and the **canonical constructor** (one parameter per component, in order), and read it with the **accessors**. An accessor has the component's name, so it is `p.x()`, **not** `p.getX()`:

```java
Ex1Point p = new Ex1Point(3, 4);
Ex1Point q = new Ex1Point(3, 4);

p                 // Ex1Point[x=3, y=4]
p.x() + p.y()     // 7
p == q            // false: two different objects
p.equals(q)       // true: same component values
p.hashCode() == q.hashCode()   // true
```

`equals` compares the components, and `hashCode` agrees with it, exactly the contract from lesson 09, with nothing to forget. A plain class with the same two fields inherits `Object.equals` instead, so `a.equals(b)` is `false` for two `(3, 4)` objects, and its `toString` gives `Ex1PlainPoint@` plus a hash code.

The fields are `private`, and there are no setters. Writing a field is a compile error ([Exercise 1](../../code/part-1-core-java/11-records-and-enums/Ex1RecordBasics.java)):

```text
Ex1RecordBasics.java:43: error: x has private access in Ex1Point
        p.x = 5;
         ^
1 error
```

Calling `p.getX()` fails too, with `error: cannot find symbol` and `symbol: method getX()`.

To "move" a point, you create a new one: `new Ex1Point(5, p.y())`. This is the same "return a new object" style as `Money.plus` in lesson 08.

### Record vs the hand-written class

| | Hand-written immutable class (lesson 08) | `record` |
|---|---|---|
| Fields | write `private final` yourself | generated from the components |
| Constructor | write it, assign every field | canonical one generated |
| Read access | `getX()` by convention | `x()`, generated |
| `equals` / `hashCode` | write both (lesson 09) or get identity | generated, based on all components |
| `toString` | write it or get `Point@1b6d3586` | `Point[x=3, y=4]` |
| Can be extended | only if you forget `final` | never: always `final` |
| Can extend another class | yes | no (it already extends `Record`) |
| Extra instance fields | yes | no: all state is in the components |

A record is the right choice when a class is "just its data": a point, a date range, a money amount, a row from a file. If the object has state that changes over time, like `BankAccount`'s balance, it stays a normal class.

---

## Customizing a record

### Compact constructors: checking the input

A record can still reject bad values. A **compact constructor** is written with the record's name and **no parameter list**. Its body runs first, and the compiler adds the field assignments **at the end**:

```java
record Ex2Range(int low, int high) {
    Ex2Range {                                   // compact: no (int low, int high)
        if (low > high) {
            throw new IllegalArgumentException("low " + low + " > high " + high);
        }
        // Java adds  this.low = low; this.high = high;  here
    }
}
```

`new Ex2Range(9, 1)` throws `java.lang.IllegalArgumentException: low 9 > high 1`, so an invalid range never exists, as with the validating constructors of lesson 08.

Inside the compact constructor, `low` and `high` are the **parameters**. You may reassign them to clean up a value, and the cleaned value is what gets stored:

```java
record Ex2Username(String name) {
    Ex2Username {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        name = name.strip().toLowerCase();       // reassign the parameter, not the field
    }
}
```

`new Ex2Username("  Ada  ")` prints as `Ex2Username[name=ada]` and equals `new Ex2Username("ADA")`. What you may **not** do is assign the fields yourself, because the compiler does that afterwards:

```text
Ex2CompactConstructor.java:17: error: cannot assign a value to final variable low
        this.low = low;
            ^
1 error
```

```mermaid
flowchart LR
    N["new Ex2Range(9, 1)"] --> B["compact constructor body<br/>checks low and high,<br/>may reassign them"]
    B -- "throws" --> X["new hands back<br/>no object"]
    B -- "finishes normally" --> G["generated:<br/>this.low = low<br/>this.high = high"]
    G --> O["a valid Ex2Range"]
```

You can also write the full canonical constructor, with parameters and your own assignments, but the compact form is shorter and is what you'll usually see.

### Methods, static members and factories

The record body `{ }` can hold more than a constructor: instance methods, `static` fields and `static` methods. Exercise 4's temperature record uses all three:

```java
record Ex4Temperature(double celsius) {
    static final double ABSOLUTE_ZERO = -273.15;   // static fields are allowed

    Ex4Temperature {                                // compact constructor: the check
        if (celsius < ABSOLUTE_ZERO) {
            throw new IllegalArgumentException("below absolute zero: " + celsius);
        }
    }

    static Ex4Temperature ofFahrenheit(double f) {  // a static factory
        return new Ex4Temperature((f - 32) * 5 / 9);
    }

    double fahrenheit() {                           // computed, not stored
        return celsius * 9 / 5 + 32;
    }

    Ex4Temperature warmer(double by) {              // "changing" returns a new record
        return new Ex4Temperature(celsius + by);
    }
}
```

A **static factory** is a static method that creates an object, and its name can say *how*: `Ex4Temperature.ofFahrenheit(98.6)` reads better than a second constructor taking a `double`, which the compiler couldn't tell apart from the first anyway. Factories still go through the canonical constructor, so its checks still apply.

### What a record can't do

A record already extends `java.lang.Record`, so it can't extend anything else. The parser doesn't even expect the word `extends` there:

```text
Ex4RecordMethods.java:20: error: '{' expected
record Ex4Temperature(double celsius) extends Number {
                                     ^
1 error
```

It also can't declare extra **instance** fields. All of a record's state is in its components; that is what makes the generated `equals` and `toString` complete:

```text
Ex4RecordMethods.java:22: error: field declaration must be static
    private int readings;
                ^
  (consider replacing field with record component)
1 error
```

And because a record is `final`, no class can extend it: `class X extends P` gives `error: cannot inherit from final P`. A record **can** implement interfaces (lesson 10), which is how it joins a `sealed` hierarchy below.

### Immutable, but only shallowly

Record fields are `final`, but as lesson 08 showed for arrays, `final` freezes only the **reference**. If a component is a mutable object, such as a list, the list itself can still change:

```java
record Ex3LeakyPlaylist(String name, List<String> songs) { }

List<String> input = new ArrayList<>();      // a growable list (lesson 13)
input.add("Intro");
input.add("Theme");
Ex3LeakyPlaylist leaky = new Ex3LeakyPlaylist("leaky", input);

input.add("Bonus");                          // the caller changes its own list
leaky.songs().add("Hidden track");           // or writes through the accessor
```

Both changes land in the record, because the record and the caller share **one** list. The fix is the defensive copy from lesson 08, done in the compact constructor. `List.copyOf` makes a copy that can't be changed at all:

```java
record Ex3Playlist(String name, List<String> songs) {
    Ex3Playlist {
        songs = List.copyOf(songs);
    }
}
```

```mermaid
flowchart LR
    subgraph Caller["caller"]
        input["input = ➜"]
    end
    subgraph Heap["Heap"]
        shared["ArrayList<br/>[Intro, Theme, Bonus,<br/>Hidden track]"]
        copy["unmodifiable copy<br/>[Intro, Theme]"]
        L["Ex3LeakyPlaylist<br/>songs = ➜"]
        S["Ex3Playlist<br/>songs = ➜"]
    end
    input --> shared
    L --> shared
    S --> copy
```

Adding to the safe record's list throws `java.lang.UnsupportedOperationException` ([Exercise 3](../../code/part-1-core-java/11-records-and-enums/Ex3ShallowImmutability.java)). Since the copy can never change, the accessor can hand it out without a second copy. (Arrays in records have the same problem, and also an `equals` surprise: the generated `equals` compares arrays by identity, not by contents. Prefer lists.)

---

## Enums: a fixed set of constants

Some types have a small, fixed set of possible values: the days of the week, the levels `LOW`, `MEDIUM`, `HIGH`, the four coins. Using `int` codes (`0`, `1`, `2`) or strings (`"high"`) for them lets any wrong value through. An **enum** makes the set part of the type:

```java
enum Ex5Level { LOW, MEDIUM, HIGH }

Ex5Level current = Ex5Level.MEDIUM;
```

An enum is a class. Each constant is a `public static final` field holding **one object** of that class, created when the class is first used. No other instances can ever be made, so a variable of type `Ex5Level` can only point to one of these three objects (or be `null`):

```mermaid
flowchart LR
    subgraph EnumClass["class Ex5Level (exactly three objects, forever)"]
        LOW["LOW<br/>ordinal 0"]
        MED["MEDIUM<br/>ordinal 1"]
        HIGH["HIGH<br/>ordinal 2"]
    end
    v1["current = ➜"] --> MED
    v2["parsed = ➜"] --> HIGH
    v3["Ex5Level.HIGH"] --> HIGH
```

That is why comparing enums with **`==`** is correct and the usual style: there is only ever one `HIGH` object. `==` also can't throw on `null`, while `current.equals(...)` would throw if `current` were `null`.

### Methods every enum gets

| Call | Result for `Ex5Level` |
|---|---|
| `Ex5Level.values()` | a new array `[LOW, MEDIUM, HIGH]`, in declaration order |
| `Ex5Level.valueOf("HIGH")` | the constant `HIGH` |
| `HIGH.name()` | `"HIGH"`, exactly as written in the code |
| `HIGH.toString()` | `"HIGH"` too, unless the enum overrides it |
| `HIGH.ordinal()` | `2`, the position, counting from 0 |
| `HIGH.compareTo(LOW)` | `2`, compares by ordinal |

`valueOf` is case-sensitive, and an unknown name throws:

```text
valueOf("high") -> java.lang.IllegalArgumentException: No enum constant Ex5Level.high
```

The ordinal is the position in the declaration, so inserting a new constant renumbers the later ones. Don't store ordinals in files or databases; store `name()` if you need to save an enum, or give the enum a field (below).

`for (Ex5Level l : Ex5Level.values())` is the usual way to loop over all constants.

### Enums in a switch

Lesson 04 left one row of its switch table for this lesson: enum constants as `case` labels. Inside the switch you write the bare constant name, `case HIGH`, not `case Ex5Level.HIGH`:

```java
switch (current) {                  // a switch statement with arrow labels
    case LOW, MEDIUM -> System.out.println("no alarm for " + current);
    case HIGH -> System.out.println("alarm!");
}
```

A switch **expression** must cover every input. For an `int` or a `String` that needs a `default`, but for an enum the compiler knows the full list, so covering every constant is enough:

```java
static String advice(Ex5Level level) {
    return switch (level) {         // no default: all three constants are covered
        case LOW -> "relax";
        case MEDIUM -> "keep an eye on it";
        case HIGH -> "act now";
    };
}
```

Leaving out the `default` is a feature. If someone later adds a constant `CRITICAL`, every switch expression without a case for it stops compiling, instead of silently taking a `default` branch. Exercise 6 removes one case to show the error:

```text
Ex6EnumFields.java:60: error: the switch expression does not cover all possible input values
        return switch (c) {
               ^
1 error
```

As with strings (lesson 04), switching on a `null` enum throws `NullPointerException`.

### Enums with fields, constructors and methods

Because an enum is a class, it can have fields, a constructor and methods. Each constant passes its constructor arguments in parentheses:

```java
enum Ex6Coin {
    PENNY(1), NICKEL(5), DIME(10), QUARTER(25);    // ; ends the constant list

    private final int cents;

    Ex6Coin(int cents) {                           // always private
        this.cents = cents;
    }

    int cents() {
        return cents;
    }
}
```

`Ex6Coin.DIME.cents()` is `10`. The constructor runs once per constant, when the enum is first used; it is always `private` (writing nothing means `private` here), and `new Ex6Coin(50)` is `error: enum classes may not be instantiated`.

A field like `cents` is also the safe thing to store instead of an ordinal: it doesn't change when constants are reordered.

### Constant-specific behaviour

A constant can also have its own class body that overrides a method. If the enum declares an `abstract` method (lesson 10), every constant must implement it:

```java
enum Ex6Op {
    PLUS("+")  { int apply(int a, int b) { return a + b; } },
    TIMES("*") { int apply(int a, int b) { return a * b; } };

    // plus a symbol field, constructor and getter, like Ex6Coin
    abstract int apply(int a, int b);
}
```

`Ex6Op.TIMES.apply(6, 7)` is `42`. This keeps each constant's behaviour next to the constant. For simple mappings, a switch expression over the enum is usually easier to read.

The library also has collections made for enum keys and values, `EnumMap` and `EnumSet`; they come with the other collections in lesson 13.

---

## Putting it together: sealed interfaces and record patterns

Lesson 10 introduced `sealed` with `permits`: an interface that lists **all** of its implementations. Combined with records, it describes data that comes in a few fixed shapes, each with its own components:

```java
sealed interface Shape permits Circle, Square, Rectangle { }

record Circle(double radius) implements Shape { }
record Square(double side) implements Shape { }
record Rectangle(double width, double height) implements Shape { }
```

Records are `final`, so no one can add a subtype below them either. The compiler therefore knows that a `Shape` is always exactly one of three things. A **pattern-matching switch** can use that:

```java
static double area(Shape s) {
    return switch (s) {                        // exhaustive: no default needed
        case Circle(double r) -> Math.PI * r * r;
        case Square(double side) -> side * side;
        case Rectangle(double w, double h) -> w * h;
    };
}
```

Each `case` is a **record pattern**. `case Circle(double r)` means: "if `s` is a `Circle`, take it apart and put its `radius` component in a new variable `r`". It is the `instanceof` pattern from lesson 09 plus an automatic call of the accessors. The variable names are yours to choose (`r`, not `radius`), and `var` works in place of the type (`case Ex7Voucher(var code)`). When you only need the object, a plain **type pattern** like `case Circle c -> ... c.radius() ...` works too.

```mermaid
flowchart TB
    S["sealed interface Shape<br/>permits Circle, Square, Rectangle"]
    S --> C["record Circle(double radius)"]
    S --> Q["record Square(double side)"]
    S --> R["record Rectangle(double width,<br/>double height)"]
    SW["switch (s)"] --> P1["case Circle(double r)<br/>PI times r times r"]
    SW --> P2["case Square(double side)<br/>side times side"]
    SW --> P3["case Rectangle(double w, double h)<br/>w times h"]
    C -.-> P1
    Q -.-> P2
    R -.-> P3
```

The switch has **no `default`**, and that is the point. The compiler checks that every permitted type has a case. If a new record joins the `permits` list, every switch that forgets it is a compile error, in exactly the places that need updating. [Exercise 7](../../code/part-1-core-java/11-records-and-enums/Ex7SealedPatterns.java) removes one case and gets the same `error: the switch expression does not cover all possible input values` as the enum switch above.

A `default` would make that error disappear, and with it the help. The same holds for enums. This is the payoff of lesson 04's switch expressions and lesson 10's `sealed`: the data is described by records, the set of cases is fixed by `sealed`, and the compiler checks your `switch` against both.

The alternative from lesson 09, an `area()` method overridden in each class, is still a good design. Overriding fits when the behaviour belongs to each type; a pattern switch fits when the types are plain data and the operations live elsewhere, so new operations can be added without touching the records.

---

## Full example

### [`ShapeDemo.java`](../../code/part-1-core-java/11-records-and-enums/ShapeDemo.java)

`ShapeDemo` uses the sealed `Shape` hierarchy above (with a compact constructor in `Circle` and a static factory `Rectangle.square`), an enum `Color` with a `hex` field, and a record `ColoredShape(Shape shape, Color color)` that combines them.

A second switch, `kind(s)`, mixes type patterns (`case Circle c`) with a record pattern. For each `ColoredShape cs` in an array of four, `main` does:

```java
double a = area(cs.shape());
System.out.printf("%-34s %-6s %s  area %6.2f  (%s)%n",
        cs.shape(), cs.color(), cs.color().hex(), a, kind(cs.shape()));
if (cs.color() == Color.RED) {
    redArea += a;
}
```

```text
Circle[radius=1.5]                 RED    #ff0000  area   7.07  (round)
Square[side=2.0]                   BLUE   #0000ff  area   4.00  (four equal sides)
Rectangle[width=3.0, height=1.5]   RED    #ff0000  area   4.50  (four sides)
Rectangle[width=2.0, height=2.0]   GREEN  #00ff00  area   4.00  (a square-shaped rectangle)
total red area: 11.57
Square(2) equals Rectangle.square(2): false, same area: true
Square(2) equals new Square(2.0): true
new Circle(-1) -> radius must be > 0, was -1.0
```

`new Square(2)` passes the `int` 2 to a `double` component, so it prints as `side=2.0`. A `Square` never equals a `Rectangle`, even with the same size, because a record's `equals` also requires the **same record type**. The `%6.2f` format uses your locale's decimal separator, so on some systems it prints `7,07` (lesson 03).

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/11-records-and-enums/`](../../code/part-1-core-java/11-records-and-enums/). Compile and run it from there:

```bash
cd code/part-1-core-java/11-records-and-enums
javac -d out *.java
java -cp out ShapeDemo
java -cp out Ex1RecordBasics      # ...and so on for each class
```

### 1. What a record gives you: [`Ex1RecordBasics.java`](../../code/part-1-core-java/11-records-and-enums/Ex1RecordBasics.java)

```text
p          = Ex1Point[x=3, y=4]
p.x() + p.y() = 7
moved = Ex1Point[x=5, y=4], p still Ex1Point[x=3, y=4]
p == q      -> false
p.equals(q) -> true
p.equals(r) -> false
same hash   -> true
plain a.equals(b) -> false
plain toString starts with: Ex1PlainPoint@
```

The record gets value-based `equals`, `hashCode` and `toString` for free; the plain class with the same fields still compares by identity. The file's header shows the `p.x = 5` and `p.getX()` errors.

### 2. Compact constructors: [`Ex2CompactConstructor.java`](../../code/part-1-core-java/11-records-and-enums/Ex2CompactConstructor.java)

```text
Ex2Range[low=10, high=25], length 15
new Ex2Range(9, 1) -> java.lang.IllegalArgumentException: low 9 > high 1
Ex2Username[name=ada], equals new Ex2Username("ADA"): true
new Ex2Username("   ") -> name must not be blank
```

One compact constructor rejects a backwards range; the other normalizes the name before it is stored, so two spellings of the same name are equal.

### 3. Shallow immutability: [`Ex3ShallowImmutability.java`](../../code/part-1-core-java/11-records-and-enums/Ex3ShallowImmutability.java)

```text
Ex3LeakyPlaylist[name=leaky, songs=[Intro, Theme, Bonus, Hidden track]]
Ex3Playlist[name=safe, songs=[Intro, Theme]]
safe.songs().add(...) -> java.lang.UnsupportedOperationException
```

The leaky record shares the caller's list, so changes through either reference show up. `List.copyOf` in the compact constructor gives the safe record its own list, which can't be changed at all.

### 4. Methods, factories and limits: [`Ex4RecordMethods.java`](../../code/part-1-core-java/11-records-and-enums/Ex4RecordMethods.java)

```text
Ex4Temperature[celsius=21.5] = 70.7 F
Ex4Temperature[celsius=37.0]
Ex4Temperature[celsius=-3.5], freezing: true
today unchanged: Ex4Temperature[celsius=21.5]
```

A static factory converts from Fahrenheit, `fahrenheit()` is computed on demand, and `warmer` returns a new record while `today` stays the same. The header shows the `extends` and instance-field errors.

### 5. Enum basics: [`Ex5EnumBasics.java`](../../code/part-1-core-java/11-records-and-enums/Ex5EnumBasics.java)

```text
0 LOW -> relax
1 MEDIUM -> keep an eye on it
2 HIGH -> act now
valueOf("HIGH") == HIGH -> true
toString: HIGH, compareTo(LOW): 2
no alarm for MEDIUM
valueOf("high") -> java.lang.IllegalArgumentException: No enum constant Ex5Level.high
```

`values()` loops in declaration order, `valueOf` returns the very same object as the constant (so `==` is `true`), and a wrong-case name throws.

### 6. Enums with fields and behaviour: [`Ex6EnumFields.java`](../../code/part-1-core-java/11-records-and-enums/Ex6EnumFields.java)

```text
PENNY = 1 cents, small change
NICKEL = 5 cents, pocket change
DIME = 10 cents, pocket change
QUARTER = 25 cents, laundry money
one of each: 41 cents
biggest: QUARTER (3)
6 + 7 = 13
6 * 7 = 42
```

Each coin carries its value in a field set by the enum's constructor, and `label` is an exhaustive switch expression with no `default`. Each `Ex6Op` constant implements `apply` in its own body.

### 7. Sealed interfaces and record patterns: [`Ex7SealedPatterns.java`](../../code/part-1-core-java/11-records-and-enums/Ex7SealedPatterns.java)

```text
cash, 1250 cents -> fee 0
card ending 4242 -> fee 30
card ending 0005 (foreign) -> fee 150
voucher VIP-7 -> fee 0
voucher SPRING10 -> fee 10
```

`Ex7Payment` permits three records, and both switches cover all of them without a `default`: `fee` with record patterns (one using `var`), `describe` mixing type patterns and a record pattern.

## Recap

- `record Point(int x, int y) { }` generates private final fields, a canonical constructor, accessors `x()` and `y()`, and component-based `equals`, `hashCode` and `toString` (`Point[x=3, y=4]`).
- A record is `final`, extends `java.lang.Record`, can't extend another class and can't add instance fields. It can implement interfaces and add methods, static fields and static factories.
- A **compact constructor** (`Point { ... }`) validates or normalizes the parameters; the compiler assigns the fields after it.
- Records are only **shallowly** immutable: copy mutable components such as lists (`List.copyOf`) in the compact constructor.
- An **enum** is a class with a fixed set of instances. It gets `values()`, `valueOf()` (throws `IllegalArgumentException` on an unknown name), `name()` and `ordinal()`. Compare enums with `==`.
- Enums can have fields, a (private) constructor and methods, and a constant can override a method in its own body. Store names or fields, not ordinals.
- A switch expression over an enum, or over a `sealed` type, is exhaustive without a `default`; a missing case is a compile error.
- A `sealed interface` plus records, with a switch over **record patterns** like `case Circle(double r) ->`, lets the compiler check that every kind of data is handled.

---

<!-- nav -->
[← 10 — Interfaces & abstract classes](10-interfaces-and-abstract-classes.md) · [📋 Roadmap](../ROADMAP.md) · [12 — Exceptions →](12-exceptions.md)
<!-- /nav -->
