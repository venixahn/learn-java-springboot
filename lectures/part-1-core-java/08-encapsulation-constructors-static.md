# 08 — Encapsulation, constructors & `static`

<!-- nav -->
[← 07 — Classes & objects](07-classes-and-objects.md) · [📋 Roadmap](../ROADMAP.md) · [09 — Inheritance & polymorphism →](09-inheritance-and-polymorphism.md)
<!-- /nav -->

> **Goal:** Build objects that are valid from the moment they're created, hide their fields behind methods so no one can break them, make some of them immutable, and know when something belongs to the class (`static`) instead of to each object.

## Constructors

A **constructor** is the code that runs when you write `new`. It looks like a method with the class's name and **no return type** (not even `void`):

```java
class Lamp {
    String room;
    Lamp(String room) {        // the constructor
        this.room = room;      // this.room is the field, room is the parameter
    }
}

Lamp l = new Lamp("hall");     // runs Lamp(String)
```

Its job is to put the new object into a **valid starting state**. Without one, every caller would have to remember to set each field after `new`, and an object that someone forgot to set up would quietly carry `null` and `0` around.

As in lesson 07, `this.room` means "the field of this object". Writing `room = room;` instead just assigns the parameter to itself: it compiles, and the field stays `null`.

### The default constructor, and how it disappears

If a class declares **no constructor at all**, the compiler adds an empty one for you, the **default constructor**:

```java
class Bulb {
    int watts;                 // Java adds:  Bulb() { }
}
Bulb b = new Bulb();           // OK: watts = 0
```

That is what `new` used for the lesson 07 classes that had no constructor. But as soon as you write **any** constructor, the free one is gone. `Lamp` above has only `Lamp(String)`, so this fails:

```java
Lamp plain = new Lamp();       // ❌
```

```text
Ex1DefaultConstructor.java:32: error: constructor Lamp in class Lamp cannot be applied to given types;
        Lamp plain = new Lamp();
                     ^
  required: String
  found:    no arguments
  reason: actual and formal argument lists differ in length
1 error
```

This is usually what you want: if a lamp needs a room, a room-less lamp shouldn't be possible. If you also want a no-argument version, write it yourself.

### Overloaded constructors and `this(...)`

Constructors can be **overloaded** just like methods (lesson 05): same name, different parameter lists. To avoid copying the same setup code into each one, a constructor can call another constructor of the same class with `this(...)`:

```java
class Pizza {
    private final String size;
    private final boolean extraCheese;

    Pizza() { this("medium"); }                         // -> Pizza(String)
    Pizza(String size) { this(size, false); }           // -> Pizza(String, boolean)

    Pizza(String size, boolean extraCheese) {           // does the real work
        this.size = size;
        this.extraCheese = extraCheese;
    }
}
```

```mermaid
flowchart LR
    C0["new Pizza()"] --> P0["Pizza()<br/>this(#quot;medium#quot;)"]
    P0 --> P1["Pizza(String)<br/>this(size, false)"]
    P1 --> P2["Pizza(String, boolean)<br/>sets every field,<br/>checks the values"]
    C2["new Pizza(#quot;large#quot;, true)"] --> P2
```

The shorter constructors only fill in defaults and pass everything along, so the fields are set (and checked) in exactly **one** place. The bodies run innermost first: the full constructor's body finishes before the shorter ones continue ([Exercise 2](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex2Overloading.java) prints the order).

Two rules for `this(...)`:

- A constructor can call `this(...)` **at most once** (a second call is `error: redundant explicit constructor invocation`).
- Code *before* `this(...)` must not use the object yet. Older Java required `this(...)` to be the very first statement; since Java 25 you may put plain statements before it, such as parsing or checking a parameter.

### Validating in the constructor

A constructor can refuse bad input by **throwing an exception**. Then `new` never hands back an object, so an invalid one never exists:

```java
public BankAccount(String owner, int openingBalance) {
    if (owner == null || owner.isBlank()) {
        throw new IllegalArgumentException("owner must not be blank");
    }
    if (openingBalance < 0) {
        throw new IllegalArgumentException("opening balance must be >= 0, was " + openingBalance);
    }
    this.id = nextId++;            // the next free id (see static, below)
    this.owner = owner;
    this.balance = openingBalance;
}
```

`new BankAccount("Grace", -5)` throws `java.lang.IllegalArgumentException: opening balance must be >= 0, was -5`. `IllegalArgumentException` is the standard exception for "this argument is not allowed". Throwing, catching and designing exceptions is lesson 12; for now, `throw new IllegalArgumentException("message")` is enough.

---

## Encapsulation: `private` fields, public methods

**Encapsulation** means an object keeps its data to itself and lets the outside world in only through methods that it controls. In Java, the tool is the access modifier:

| Modifier | Who can use the field or method |
|---|---|
| `public` | any code |
| `private` | only code inside the **same class** |

(There are two more levels, including the default you get by writing nothing; all four are in lesson 18.) With a public field, any code can write any value, such as `account.balance = -1_000_000;`. Making the field `private` moves the rules into the class. Code in another class that touches it doesn't compile:

```java
t.celsius = -10;       // ❌ in another class; Thermostat declares: private double celsius;
```

```text
Ex3PrivateAccess.java:48: error: celsius has private access in Thermostat
        t.celsius = -10;
         ^
1 error
```

`javac` checks `private`, so the mistake is caught before the program ever runs.

```mermaid
flowchart LR
    Out["code in other classes"]
    subgraph Obj["a BankAccount object"]
        direction TB
        M["public methods<br/>deposit, withdraw,<br/>getBalance"]
        F["private fields<br/>id, owner, balance"]
        M --> F
    end
    Out -- "allowed" --> M
    Out -. "compile error:<br/>has private access" .-> F
```

Note that `private` is about the **class**, not the object: code inside `BankAccount` may read `other.balance` of a *different* `BankAccount`. `Money.plus` in Exercise 4 does exactly that with `other.currency`.

### Getters and setters

The usual way to expose a private field is a **getter** (read) and, if changing it makes sense, a **setter** (write). By convention they are named `getX` / `setX` (`isX` for a `boolean` getter):

```java
public double getCelsius() { return celsius; }

public void setCelsius(double celsius) {
    if (celsius < ABSOLUTE_ZERO) {
        throw new IllegalArgumentException("below absolute zero: " + celsius);
    }
    this.celsius = celsius;
}
```

A setter that checks its input is already better than a public field. A getter can also return a value that isn't stored at all: `getFahrenheit()` computes `celsius * 9 / 5 + 32` each time, and the caller can't tell the difference. That freedom to change the inside without breaking callers is the other half of encapsulation. The `Thermostat` constructor calls `setCelsius(celsius)` instead of assigning the field, so the check lives in one place.

### Don't add setters blindly

A getter **and** a setter for every field, with no checks, is just a public field with more typing. Before writing `setX`, ask whether the outside world should be allowed to change `x` freely:

| Field | Setter? | Why |
|---|---|---|
| `owner` | no | fixed when the account opens |
| `id` | no | must stay unique, so the class assigns it |
| `balance` | **no** | changes only through `deposit` / `withdraw`, which check the amount |
| `celsius` (thermostat) | yes, with a check | a user really does set the temperature |

Methods named after what happens in the real world (`deposit`, `withdraw`) say more than `setBalance`, and each one can enforce its own rule.

### Protecting invariants

An **invariant** is a rule that must hold for an object at all times: "the balance is never negative", "the id never changes". If the fields are private and **every** constructor and method checks its input, no code outside the class can break the rule.

```java
public void withdraw(int amount) {
    if (amount <= 0) {
        throw new IllegalArgumentException("withdrawal must be positive, was " + amount);
    }
    if (amount > balance) {
        throw new IllegalArgumentException("insufficient funds: balance " + balance + ", asked " + amount);
    }
    balance -= amount;
}
```

The checks all happen **before** the field changes, so if one fails, the object is left exactly as it was (the full example shows this).

---

## `final` fields and immutable objects

A `final` field must be assigned **exactly once**, by the end of the constructor, and never again. A constructor that forgets one fails with `error: variable y might not have been initialized` (reported at its closing `}`). Assigning one later, from a method, fails too (Exercise 4):

```text
Ex4Immutable.java:27: error: cannot assign a value to final variable cents
        this.cents = this.cents + other.cents;
            ^
1 error
```

An **immutable** object is one whose state can never change after construction. `String` is the most familiar one (lesson 03). The recipe:

1. All fields `private final`.
2. No setters.
3. "Changing" methods return a **new** object instead.
4. Fields that point to mutable things (like arrays) get **defensive copies** (next section).
5. Mark the class `final` too, so no one can extend it and add mutable parts (extending is lesson 09).

```java
final class Money {
    private final long cents;
    private final String currency;

    // constructor sets both fields

    Money plus(Money other) {      // (the currency check is left out here)
        return new Money(this.cents + other.cents, currency);
    }
}
```

`Money total = price.plus(tax);` creates a third object and leaves `price` untouched. Immutable objects are simple to reason about: you can share them, pass them to any method, and store them anywhere without worrying that someone changes them behind your back. (Money is stored as whole cents in a `long` because `double` can't represent amounts like `0.1` exactly, as lesson 02 showed.)

Writing an immutable data class by hand takes a lot of lines. Java's **records** (lesson 11) do it in one: `record Point(int x, int y) {}`.

### Defensive copies of array fields

`final` only freezes the **reference**, not the object it points to. A `private final int[] seconds` can't be re-pointed, but its elements can still be changed by anyone who holds a reference to the same array (aliasing, lesson 06). It leaks in two ways: the constructor stores the **caller's** array, which the caller can still change, or a getter hands out the **inner** array. The fix is to copy on the way in and on the way out:

```java
LapTimes(int[] seconds) { this.seconds = Arrays.copyOf(seconds, seconds.length); }   // copy in
int[] getSeconds()      { return Arrays.copyOf(seconds, seconds.length); }           // copy out
```

```mermaid
flowchart LR
    subgraph Caller["caller"]
        input["input = ➜"]
    end
    subgraph Heap["Heap"]
        arr["int array<br/>[999, 999, 60]"]
        own["int array<br/>[62, 58, 60]<br/>(LapTimes' own copy)"]
        L["LeakyLapTimes<br/>seconds = ➜"]
        S["LapTimes<br/>seconds = ➜"]
    end
    input --> arr
    L --> arr
    S --> own
```

In [Exercise 4](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex4Immutable.java), the leaky version ends up as `[999, 999, 60]` after the caller writes to its array and to a returned array; the copying version still holds `[62, 58, 60]`.

---

## `static`: belonging to the class

So far every field has been an **instance field**: each object gets its own copy. A field marked `static` is a **class field**: there is exactly **one** copy, shared by all objects of the class, and it exists even when there are no objects.

```java
class Ticket {
    static int issued = 0;   // one for the whole class
    int number;              // one per ticket

    Ticket() { issued++; number = issued; }
}

Ticket a = new Ticket();     // issued 1, a.number 1
Ticket b = new Ticket();     // issued 2, b.number 2
Ticket c = new Ticket();     // issued 3, c.number 3
System.out.println(Ticket.issued);   // 3
```

```mermaid
flowchart TB
    subgraph ClassArea["class Ticket (loaded once)"]
        issued["static issued = 3"]
        code["code of the methods<br/>and constructors"]
    end
    subgraph Heap["Heap: one object per new"]
        A["Ticket object<br/>number = 1<br/>visits = 2"]
        B["Ticket object<br/>number = 2<br/>visits = 1"]
        C["Ticket object<br/>number = 3<br/>visits = 0"]
    end
    A -. "shares" .-> issued
    B -. "shares" .-> issued
    C -. "shares" .-> issued
```

The diagram shows the end of Exercise 5, where each ticket also counts its own `visits`. Each object carries its own instance fields; `issued` lives once, with the class. (Where exactly the JVM stores class data is lesson 25.)

| | Instance field | `static` field |
|---|---|---|
| How many copies | one per object | one per class |
| Created | by each `new` | when the class is first used |
| Accessed as | `a.number` | `Ticket.issued` |
| Typical use | the object's own data | counters, shared settings, constants |

Java also lets you write `a.issued`, but it means `Ticket.issued`, the one shared variable. Exercise 5 sets `Ticket.issued = 100` and then reads `100` through both `a` and `c`. Always write the class name so it's clear the value is shared.

### Static methods

A `static` method also belongs to the class, and is called as `ClassName.method()`. Every method in lesson 05 was static for this reason: `main` could call it without creating an object.

A static method runs **without an object**, so there is no `this`. It can't use instance fields or instance methods directly, because it wouldn't know *whose* field to use:

```java
static String describeAll() {
    return "number " + number;          // ❌ which ticket's number?
}
```

```text
Ex5StaticCounter.java:31: error: non-static variable number cannot be referenced from a static context
        return "number " + number;
                           ^
1 error
```

Writing `this.number` instead gives `error: non-static variable this cannot be referenced from a static context`. Static methods may use static fields, other static methods, and the objects they are **given** as parameters or create themselves (`main` does exactly that with `new`). Instance methods may use both instance and static members.

### Constants: `static final`

A field that is both `static` (one copy) and `final` (never changes) is a **constant**. Constants are named in `UPPER_SNAKE_CASE`:

```java
public static final int MAX_DEPOSIT = 10_000;
private static final double ABSOLUTE_ZERO = -273.15;
```

A public constant holding a primitive or an immutable object (like a `String`) is safe to share, because no one can change it. You've already used some: `Math.PI` and `Integer.MAX_VALUE` (lesson 02).

### Utility classes

A class that holds only static methods and constants, and never needs objects, is a **utility class**. `Math` is one: you call `Math.max(3, 9)` and `Math.sqrt(2)`, and you never write `new Math()`. `Arrays` (lesson 06) is another. To make that explicit in your own utility class, give it a `private` constructor:

```java
final class TextTools {
    static final String ELLIPSIS = "...";
    private TextTools() { }                         // no instances
    static String shorten(String s, int width) { ... }
}
```

Then `new TextTools()` from another class fails with `error: TextTools() has private access in TextTools` ([Exercise 6](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex6UtilityClass.java)).

Use `static` for things that truly don't depend on any one object. If a method needs an object's fields, it should be an instance method.

---

## The order of initialization

When `new Robot("R2")` runs, the steps happen in a fixed order:

1. Memory for the object is reserved, and every field gets its **default** (`0`, `false`, `null`), as with arrays in lesson 06.
2. **Field initializers** (`String name = "unnamed";`) run, top to bottom.
3. The **constructor body** runs.

Two fine points: statements written *before* a `this(...)` call (the Java 25 prologue) run before the field initializers, and in a `this(...)` chain the initializers still run only once.

So inside the constructor, fields with an initializer already have that value. In Exercise 7 the constructor first prints `this.name is unnamed`, then overwrites it.

Static fields are set up separately, **once**, the first time the class is used: static field initializers and any **static initializer block** run top to bottom. A static initializer block, written `static { ... }` in the class body, holds static setup that needs more than one expression; it is rarely needed.

```mermaid
flowchart TB
    U["first use of Robot"] --> SI["static field initializers<br/>and static blocks, top to bottom<br/>(once per class)"]
    SI --> N["new Robot(#quot;R2#quot;)"]
    N --> D["fields get defaults<br/>0, false, null"]
    D --> FI["field initializers run"]
    FI --> CB["constructor body runs"]
    CB --> N2["next new Robot(...)"]
    N2 --> D
```

Lesson 09 adds one more step for superclass constructors.

---

## Full example

### [`BankAccount.java`](../../code/part-1-core-java/08-encapsulation-constructors-static/BankAccount.java) and [`BankDemo.java`](../../code/part-1-core-java/08-encapsulation-constructors-static/BankDemo.java)

`BankAccount` brings the lesson together: private fields, two constructors chained with `this(...)`, validation, no `setBalance`, a `final` id taken from a `static` counter, and a `static final` constant.

```java
public class BankAccount {
    public static final int MAX_DEPOSIT = 10_000;   // a constant shared by all accounts
    private static int nextId = 1;                  // one counter for the whole class

    private final int id;          // set once in the constructor, never changes
    private final String owner;
    private int balance;           // whole euros, to keep it simple

    public BankAccount(String owner) {
        this(owner, 0);            // chain to the two-argument constructor
    }

    public BankAccount(String owner, int openingBalance) {
        // ...the two checks shown under "Validating in the constructor"...
        this.id = nextId++;
        this.owner = owner;
        this.balance = openingBalance;
    }

    public void deposit(int amount) {
        if (amount <= 0 || amount > MAX_DEPOSIT) {
            throw new IllegalArgumentException("deposit must be 1.." + MAX_DEPOSIT + ", was " + amount);
        }
        balance += amount;
    }

    // withdraw(int) as shown above; three getters; toString() gives "#1 Ada: 120 EUR"

    public static int accountsOpened() { return nextId - 1; }
}
```

`BankDemo` opens two accounts (`new BankAccount("Ada", 100)` and `new BankAccount("Linus")`), moves some money, and then tries three things the class forbids: `linus.withdraw(500)`, `ada.deposit(BankAccount.MAX_DEPOSIT + 1)` and `new BankAccount("Grace", -5)`. It catches each exception so the demo can continue (`try`/`catch` is lesson 12):

```text
#1 Ada: 120 EUR
#2 Linus: 20 EUR
Accounts opened: 2
Refused: insufficient funds: balance 20, asked 500
Refused: deposit must be 1..10000, was 10001
Refused: opening balance must be >= 0, was -5
Still: #1 Ada: 120 EUR / #2 Linus: 20 EUR
Accounts opened: 2
```

Every refused operation leaves the accounts unchanged. Grace's account was never created, and because the checks run before `nextId++`, it didn't use up an id: the count is still 2.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/08-encapsulation-constructors-static/`](../../code/part-1-core-java/08-encapsulation-constructors-static/). Compile and run it from there:

```bash
cd code/part-1-core-java/08-encapsulation-constructors-static
javac -d out *.java
java -cp out BankDemo
java -cp out Ex1DefaultConstructor      # ...and so on for each class
```

### 1. The default constructor: [`Ex1DefaultConstructor.java`](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex1DefaultConstructor.java)

```text
Bulb: watts=0, on=false
Lamp: room=hall, on=false
```

`Bulb` has no constructor, so `new Bulb()` uses the default one and the fields keep their defaults. `Lamp` declares `Lamp(String)`, so `new Lamp()` is the compile error shown earlier; the file passes a room instead.

### 2. Overloading and `this(...)`: [`Ex2Overloading.java`](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex2Overloading.java)

```text
new Pizza():
  Pizza(String, boolean) body
  Pizza(String) body
  Pizza() body
-> medium pizza, 8 slices
new Pizza("large", true):
  Pizza(String, boolean) body
-> large pizza, 12 slices, extra cheese
  Pizza(String, boolean) body
new Pizza("huge") -> java.lang.IllegalArgumentException: unknown size: huge
```

`new Pizza()` goes through all three constructors, and the bodies finish innermost first. The size check lives only in the full constructor, yet it protects all three entry points.

### 3. Private fields and a validating setter: [`Ex3PrivateAccess.java`](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex3PrivateAccess.java)

```text
kitchen: 21.5 C = 70.7 F
kitchen: -10.0 C = 14.0 F
setCelsius(-500) -> below absolute zero: -500.0
still -10.0 C
```

Writing `t.celsius` directly is the "has private access" error from above. The setter rejects an impossible value and leaves the old one in place; `getFahrenheit()` is computed, not stored, and `location` has no setter at all.

### 4. Immutable objects and defensive copies: [`Ex4Immutable.java`](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex4Immutable.java)

```text
price 19.99 EUR + tax 3.80 EUR = 23.79 EUR
price unchanged: 19.99 EUR
safe:  [62, 58, 60]
leaky: [999, 999, 60]
```

`plus` returns a new `Money`, so `price` keeps its value. Both lap-time classes have a `private final int[]` field, but only the one that copies in the constructor and in the getter is really protected.

### 5. Static vs instance fields: [`Ex5StaticCounter.java`](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex5StaticCounter.java)

```text
tickets issued: 0
a: number 1, visits 2
b: number 2, visits 1
c: number 3, visits 0
tickets issued: 3
a.issued = 100, c.issued = 100
```

`Ticket.describeAll()` works before any ticket exists, because static members belong to the class. Each ticket has its own `number` and `visits`, while `issued` is one shared variable, as the last line shows.

### 6. A utility class: [`Ex6UtilityClass.java`](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex6UtilityClass.java)

```text
Encapsu...
Encapsulation
true
false
Math.PI = 3.141592653589793
Math.max(3, 9) = 9
Math.sqrt(2) = 1.4142135623730951
Integer.MAX_VALUE = 2147483647
```

`TextTools` has only static methods and `static final` constants, and a private constructor so it can't be instantiated. The one-argument `shorten` uses the `DEFAULT_WIDTH` constant, and `Math` and `Integer` are used the same way.

### 7. Order of initialization: [`Ex7InitOrder.java`](../../code/part-1-core-java/08-encapsulation-constructors-static/Ex7InitOrder.java)

```text
main starts
first new Robot:
  static field initializer
  static initializer block
  field initializer: battery
  constructor body starts, this.name is unnamed
  constructor body ends, name is R2, battery 100
second new Robot:
  field initializer: battery
  constructor body starts, this.name is unnamed
  constructor body ends, name is C3, battery 100
built = 2 (R2, C3)
```

The static parts run once, only when `Robot` is first used (after `main` has started). For every `new`, the field initializers run before the constructor body, which is why the body sees `unnamed`.

## Recap

- A **constructor** runs on `new`, has the class's name and no return type, and should leave the object valid.
- With no constructor written, Java adds an empty **default constructor**; writing any constructor removes it.
- Overloaded constructors should chain with `this(...)` so the real setup and checks live in one place.
- Throwing `IllegalArgumentException` from a constructor or method rejects bad input before the object changes.
- **Encapsulation:** make fields `private` (an outside access is a compile error), and expose only the methods that keep the object's **invariants** true.
- Add getters where callers need to read; add setters only where free changes make sense, and validate in them.
- `final` fields are assigned exactly once. An **immutable** class has private final fields, no setters, returns new objects, and copies mutable things like arrays in and out. Records (lesson 11) make this short.
- A `static` field is one variable per class; an instance field is one per object.
- A `static` method has no `this`, so it can't use instance fields directly. Call static members with the class name.
- `static final` makes a constant (`UPPER_SNAKE_CASE`); a utility class like `Math` has only static members and a private constructor.
- Initialization order: static parts once per class; then for each `new`: defaults, field initializers, constructor body.

---

<!-- nav -->
[← 07 — Classes & objects](07-classes-and-objects.md) · [📋 Roadmap](../ROADMAP.md) · [09 — Inheritance & polymorphism →](09-inheritance-and-polymorphism.md)
<!-- /nav -->
