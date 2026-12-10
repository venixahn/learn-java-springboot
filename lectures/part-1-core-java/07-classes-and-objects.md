# 07 — Classes & objects

<!-- nav -->
[← 06 — Arrays](06-arrays.md) · [📋 Roadmap](../ROADMAP.md) · [08 — Encapsulation, constructors & `static` →](08-encapsulation-constructors-static.md)
<!-- /nav -->

> **Goal:** Define your own class with fields and instance methods, create objects with `new`, understand that a variable holds a reference to an object, and know what `null`, `this`, `toString()`, `==`/`equals` and garbage collection mean for objects.

## A class is a blueprint, an object is an instance

So far every program was one class full of `static` methods. A **class** can also describe a new *kind of thing*: what data it holds and what it can do. Each thing built from that description is an **object** (an **instance** of the class).

```java
class Lamp {
    String room;     // fields: the object's state
    boolean on;
    int switches;

    void toggle() {  // instance method: the object's behaviour (no static)
        on = !on;
        switches++;
    }
}
```

- **Fields** are variables declared in the class, outside any method. Every object gets its **own copy** of them.
- **Instance methods** have no `static`. They run *on* one object and use that object's fields: inside `toggle`, `on` means "the `on` field of the lamp this was called on".

```mermaid
flowchart LR
    C["class Lamp<br/>fields: room, on, switches<br/>method: toggle()"]
    K["object 1<br/>room = Kitchen<br/>on = false<br/>switches = 2"]
    D["object 2<br/>room = Desk<br/>on = true<br/>switches = 1"]
    C -- "new Lamp()" --> K
    C -- "new Lamp()" --> D
```

### Creating objects with `new`

`new Lamp()` creates a fresh object and gives back a **reference** to it. The dot reaches into an object: `kitchen.room` is a field, `kitchen.toggle()` is a method call on that object.

```java
Lamp kitchen = new Lamp();
Lamp desk = new Lamp();
kitchen.room = "Kitchen";
desk.room = "Desk";
kitchen.toggle();
kitchen.toggle();
desk.toggle();
System.out.println(kitchen.switches + " " + desk.switches);   // 2 1
```

Each lamp counts its own switches. This is the same dot you've used since lesson 03: `"hi".length()` calls the instance method `length()` on one `String` object.

### Where the class goes

A file may hold **one `public` class**, named like the file, plus any number of non-`public` classes. In [`Ex1FirstClass.java`](../../code/part-1-core-java/07-classes-and-objects/Ex1FirstClass.java), `class Lamp` sits above `public class Ex1FirstClass`. The usual style is one class per file (`Lamp.java`); either way, every class in a folder needs a unique name. `javac` writes one `.class` file per class, so compiling `Ex1FirstClass.java` produces both `Ex1FirstClass.class` and `Lamp.class`.

### Instance methods need an object

An instance method only makes sense for a specific lamp, so calling it on the class fails:

```java
Lamp.toggle();   // ❌
```

```text
Ex1FirstClass.java:42: error: non-static method toggle() cannot be referenced from a static context
        Lamp.toggle();
            ^
1 error
```

A similar error (`non-static variable count cannot be referenced from a static context`) appears when a `static` method such as `main` uses a field of its own class directly: there's no "current object" to read it from (more on `static` in lesson 08).

---

## A variable holds a reference

Like arrays in lesson 06, objects live on the **heap**. A variable of a class type holds only a **reference** (an arrow) to the object. `Counter` here is a class with one field, `int value`, and a method `increment()` that adds 1 to it:

```java
Counter a = new Counter();
Counter b = a;          // copies the arrow, not the object
b.increment();
b.increment();
System.out.println(a.value);    // 2
System.out.println(a == b);     // true: same object
```

```mermaid
flowchart LR
    subgraph Stack["Stack (main's variables)"]
        a["a = ➜"]
        b["b = ➜"]
    end
    subgraph Heap["Heap"]
        obj["Counter object<br/>value = 2"]
    end
    a --> obj
    b --> obj
```

`a` and `b` are **aliases**: one object, two names. A change through either one is visible through the other.

Assigning a **new** object to a variable only moves that variable's arrow: after `a = new Counter();`, `a.value` is `0` while `b` still points to the old object with `value` 2.

### Objects and methods: pass-by-value, again

Lesson 05 showed that Java always passes **copies**. For an object, the copy is the **reference**, so the method's parameter points to the caller's object:

```java
static void bump(Counter c) {
    c.value += 10;          // changes the caller's object
}

static void replace(Counter c) {
    c = new Counter();      // re-points only the method's own copy
    c.value = 999;
}
```

```mermaid
flowchart LR
    subgraph Main["main's frame"]
        ma["a = ➜"]
    end
    subgraph R["replace's frame"]
        pc["c = ➜<br/>(started as a copy of a)"]
    end
    subgraph Heap["Heap"]
        o1["Counter<br/>value = 12"]
        o2["new Counter<br/>value = 999"]
    end
    ma --> o1
    pc -. "before c = new Counter()" .-> o1
    pc -- "after" --> o2
```

In [Exercise 2](../../code/part-1-core-java/07-classes-and-objects/Ex2References.java), `bump(a)` takes the shared object's `value` from 2 to 12. After `replace(a)` it's still 12: the new object was only ever reachable through `replace`'s `c`. **A method can change an object's fields through a copied reference, but it can't make the caller's variable point somewhere else.** To hand back a new object, `return` it (`Counter c = fresh(42);`).

---

## Default values: fields yes, local variables no

A new object's fields start with the same defaults as array slots (lesson 06):

| Field type | Default |
|---|---|
| `int`, `long`, `short`, `byte` | `0` |
| `double`, `float` | `0.0` |
| `boolean` | `false` |
| `char` | `'\u0000'` |
| any reference type (`String`, arrays, `Lamp`…) | `null` |

That's why `kitchen.switches` above started at `0` without anyone setting it. **Local variables** get no default. The compiler refuses to read one before it has a value:

```java
int total;
System.out.println("total = " + total);   // ❌
```

```text
Ex3DefaultsAndNull.java:35: error: variable total might not have been initialized
        System.out.println("total = " + total);
                                        ^
1 error
```

The same goes for a local reference: `Lamp l; l.toggle();` gives `error: variable l might not have been initialized`. A local is not automatically `null`.

---

## `null` and `NullPointerException`

`null` means "this reference points to no object". It's the default for reference fields, and you can assign it yourself (`Profile nobody = null;`). Reading a field or calling a method through `null` fails at runtime. `Profile` is a class whose `String name` field was never set:

```java
Profile p = new Profile();
System.out.println(p.name.length());   // p.name is null
```

This throws:

```text
Exception in thread "main" java.lang.NullPointerException: Cannot invoke "String.length()" because "<local1>.name" is null
	at NpeDemo.main(NpeDemo.java:4)
```

The message says exactly **which** reference was `null` ("helpful NullPointerExceptions", on by default since Java 15). Local variable names are only in the `.class` file if you compile with `javac -g`, so a plain `javac` build shows `<local1>` (local variable slot 1) instead of `p`. With `-g` the same line says `because "p.name" is null`. Field names always appear, e.g. `because "this.name" is null` inside an instance method.

The simplest protection is to check first: `if (nobody != null) { ... }`. Better tools for avoiding `null` come in lesson 17.

---

## `this`: the current object

Inside an instance method, **`this`** is a reference to the object the method was called on. Usually you don't need to write it: `age++` already means `this.age++`. It matters when a **parameter has the same name as a field**, because then the plain name means the parameter:

```java
void renameBroken(String name) {
    name = name;          // parameter = parameter: the field never changes
}

void rename(String name) {
    this.name = name;     // field = parameter
}
```

`rex.renameBroken("Max")` leaves the name as `Rex`; `rex.rename("Max")` changes it ([Exercise 4](../../code/part-1-core-java/07-classes-and-objects/Ex4This.java)). `this` is also an ordinary reference you can compare or pass on: `this == other` asks "is `other` the very object I was called on?".

### A first constructor

Setting fields one by one after `new` gets repetitive. A **constructor** is a special method-like block, named like the class and with no return type, that runs when `new` creates the object. It's the most common place for `this.field = parameter`:

```java
class Pet {
    String name;
    int age;

    Pet(String name, int age) {
        this.name = name;
        this.age = age;
    }
}

Pet rex = new Pet("Rex", 3);
```

Once a class declares a constructor, Java no longer supplies the empty one, so `new Pet()` stops compiling:

```text
NoArg.java:3: error: constructor Pet in class Pet cannot be applied to given types;
        Pet nameless = new Pet();
                       ^
  required: String,int
  found:    no arguments
  reason: actual and formal argument lists differ in length
1 error
```

Constructors (overloading them, chaining with `this(...)`, validation) are covered in lesson 08.

---

## Printing objects: `toString()`

`println(obj)` and `"text" + obj` both call the object's **`toString()`** method. Every class has one, inherited from Java's base class `Object`. The default looks like lesson 06's `[I@…`: the class name, `@`, and the hash code in hex.

```java
PlainPoint plain = new PlainPoint();   // fields x, y; no toString of its own
System.out.println(plain);                                  // PlainPoint@1dbd16a6
System.out.println(Integer.toHexString(plain.hashCode()));  // 1dbd16a6
```

(The hash may differ on your machine and between runs.)

To print something useful, a class writes its own `toString()`:

```java
class Point {
    int x;
    int y;

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}
```

Now `System.out.println(p)` prints `(1, 2)`, and `"at " + p` is `"at (1, 2)"`. The signature must be exactly `public String toString()`. `@Override` asks the compiler to check that this really replaces the inherited method (lesson 09); `public` is covered in lesson 08.

---

## `==` vs `equals` on objects

`==` on two references asks "do they point to the **same object**?", just like for strings and arrays. A class that doesn't write its own `equals` inherits `Object`'s, which does the **same identity check**:

```java
Point p = new Point();  p.x = 1;  p.y = 2;
Point q = new Point();  q.x = 1;  q.y = 2;
Point r = p;
System.out.println(p == q);        // false (two objects)
System.out.println(p.equals(q));   // false (default equals is ==)
System.out.println(p == r);        // true  (aliases)
System.out.println(p.equals(r));   // true
```

Same contents, different objects, so `p.equals(q)` is `false`. `String` overrides `equals` to compare text, which is why `s.equals(t)` worked in lesson 03. Until you learn to write a proper `equals` (lesson 09) or get one for free from a record (lesson 11), compare fields yourself, e.g. a `static boolean sameSpot(Point a, Point b)` that checks `a.x == b.x && a.y == b.y`.

---

## Arrays of objects

An array of a class type is an **array of references**. `new Item[4]` creates four slots, all `null`; it does **not** create any `Item` objects:

```java
Item[] cart = new Item[4];          // [null, null, null, null]
for (int i = 0; i < names.length; i++) {
    cart[i] = new Item();           // now slot i points to an object
    cart[i].name = names[i];
    cart[i].qty = qtys[i];
}
```

```mermaid
flowchart LR
    subgraph Stack["Stack"]
        cart["cart = ➜"]
    end
    subgraph Heap["Heap"]
        arr["Item array (length 4)<br/>slot [3] is still null"]
        i0["Item apple x3"]
        i1["Item bread x1"]
        i2["Item milk x2"]
    end
    cart --> arr
    arr -->|"[0]"| i0
    arr -->|"[1]"| i1
    arr -->|"[2]"| i2
```

Loops over such an array must skip the `null` slots (`if (it != null)`), or `cart[3].name` throws `Cannot read field "name" because "<local1>[3]" is null`. `Arrays.toString(cart)` calls each element's `toString()` and prints `null` for empty slots. And `Arrays.copyOf(cart, 4)` copies the **references**: the copy's `[0]` is the very same `Item` as `cart[0]` ([Exercise 6](../../code/part-1-core-java/07-classes-and-objects/Ex6ObjectArrays.java)).

---

## Garbage collection

Java has no "delete" for objects. Instead, the JVM's **garbage collector** (GC) finds objects that no running code can reach any more and reuses their memory. An object is **reachable** if there's a chain of references to it starting from a live variable (or a `static` field). Anything else is **garbage**.

```java
Counter keep = new Counter();
Counter temp = new Counter();
temp = keep;           // the second Counter has no arrows left
```

```mermaid
flowchart LR
    subgraph Stack["Stack"]
        keep["keep = ➜"]
        temp["temp = ➜"]
    end
    subgraph Heap["Heap"]
        c1["Counter 1<br/>reachable"]
        c2["Counter 2<br/>unreachable: garbage"]
    end
    keep --> c1
    temp --> c1
    temp -. "old arrow, gone" .-> c2
```

- You don't control **when** the GC runs. It runs when the JVM decides (typically when the heap fills up). `System.gc()` is only a hint.
- An object becomes garbage when the last reference to it goes away: a variable is reassigned, set to `null`, or goes out of scope when its method returns.
- Objects that only point to *each other* (with nothing live pointing in) are still garbage; reachability is what counts, not "is anything pointing at it".
- A reachable object is never collected. Keeping references you no longer need (for example, in a big array) is a common way a Java program runs out of memory.

[Exercise 7](../../code/part-1-core-java/07-classes-and-objects/Ex7Garbage.java) creates about 762 MB of data in a loop with a 32 MB heap and finishes fine, because each previous object becomes garbage. How the GC works inside is part of lesson 25.

---

## Full example

[`Account.java`](../../code/part-1-core-java/07-classes-and-objects/Account.java) is a small class: fields `String owner` and `int balance`, a constructor `Account(String owner, int balance)` that sets them with `this.owner = owner;`, `deposit(int)`, `withdraw(int)` (returns `false` and changes nothing if the balance is too low), and a `toString()` that returns `owner + " (" + balance + ")"`. [`Bank.java`](../../code/part-1-core-java/07-classes-and-objects/Bank.java) uses it.

### [`Bank.java`](../../code/part-1-core-java/07-classes-and-objects/Bank.java)

```java
import java.util.Arrays;

public class Bank {
    public static void main(String[] args) {
        Account[] accounts = new Account[3];
        System.out.println("new array: " + Arrays.toString(accounts));

        accounts[0] = new Account("Ada", 100);
        accounts[1] = new Account("Linus", 20);
        accounts[2] = new Account("Grace", 250);
        System.out.println("filled:    " + Arrays.toString(accounts));

        Account fav = accounts[1];      // alias: same object as accounts[1]
        fav.deposit(30);
        System.out.println("via the array: " + accounts[1]);

        System.out.println("Ada -> Linus 70:    " + transfer(accounts[0], accounts[1], 70));
        System.out.println("Grace -> Ada 500:   " + transfer(accounts[2], accounts[0], 500));
        for (Account a : accounts) {
            System.out.println("  " + a);
        }
        System.out.println("richest: " + richest(accounts).owner);

        Account twin = new Account("Linus", 120);
        System.out.println("fav == accounts[1]: " + (fav == accounts[1]));
        System.out.println("twin == fav:        " + (twin == fav));
        System.out.println("twin.equals(fav):   " + twin.equals(fav));
    }

    // Both parameters are copies of references, so the changes reach the caller's objects
    static boolean transfer(Account from, Account to, int amount) {
        if (!from.withdraw(amount)) {
            return false;
        }
        to.deposit(amount);
        return true;
    }

    static Account richest(Account[] list) {
        Account best = list[0];
        for (Account a : list) {
            if (a.balance > best.balance) {
                best = a;
            }
        }
        return best;
    }
}
```

```text
new array: [null, null, null]
filled:    [Ada (100), Linus (20), Grace (250)]
via the array: Linus (50)
Ada -> Linus 70:    true
Grace -> Ada 500:   false
  Ada (30)
  Linus (120)
  Grace (250)
richest: Grace
fav == accounts[1]: true
twin == fav:        false
twin.equals(fav):   false
```

`fav.deposit(30)` shows up through `accounts[1]` because both point to one object. `transfer` changes two caller-owned objects through copied references, and `richest` returns a reference to an object that already exists. `twin` has the same contents as Linus's account but is a different object, so the default `equals` says `false`. Nothing stops code from writing `fav.balance = -1000;` directly; lesson 08 shows how a class protects its fields.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/07-classes-and-objects/`](../../code/part-1-core-java/07-classes-and-objects/). Compile and run it from there:

```bash
cd code/part-1-core-java/07-classes-and-objects
javac -d out *.java
java -cp out Ex1FirstClass      # ...and so on for each class
java -Xmx32m -cp out Ex7Garbage
```

### 1. A first class: [`Ex1FirstClass.java`](../../code/part-1-core-java/07-classes-and-objects/Ex1FirstClass.java)

```text
Kitchen lamp is on (switches: 3)
Desk lamp is on (switches: 1)
kitchen.switches + desk.switches = 4
Desk lamp is off (switches: 2)
```

Two objects of one class keep separate fields, and `describe()` prints the fields of whichever lamp it's called on. The file's comment shows the `non-static method toggle() cannot be referenced from a static context` error from calling `Lamp.toggle()`.

### 2. References and aliasing: [`Ex2References.java`](../../code/part-1-core-java/07-classes-and-objects/Ex2References.java)

```text
a.value = 2, b.value = 2, a == b: true
after bump(a):    a.value = 12
after replace(a): a.value = 12
after a = new Counter(): a.value = 0, b.value = 12, a == b: false
fresh(42).value = 42
```

`bump` changes the shared object; `replace` only re-points its own parameter. Re-assigning `a` leaves `b` on the old object, and `fresh` hands a new object back with `return`.

### 3. Defaults and `null`: [`Ex3DefaultsAndNull.java`](../../code/part-1-core-java/07-classes-and-objects/Ex3DefaultsAndNull.java)

```text
name = null, age = 0, score = 0.0
active = false, initial = 0, tags = null, friend = null
total = 0
p.nameLength()     -> Cannot invoke "String.length()" because "this.name" is null
p.friend.age       -> Cannot read field "age" because "<local1>.friend" is null
nobody.age = 30    -> Cannot assign field "age" because "<local3>" is null
after filling in: nameLength = 3, friend.age = 36
checking with == null first avoids the exception
```

Every field type has a default; the comment in the file shows the `might not have been initialized` error for a local. Each `NullPointerException` message names the `null` part (`<localN>` because the code was compiled without `-g`).

### 4. `this` and a constructor: [`Ex4This.java`](../../code/part-1-core-java/07-classes-and-objects/Ex4This.java)

```text
Rex 3, Tom 5
after renameBroken("Max"): Rex
after rename("Max"):       Max
Max is now 4, Tom is still 5
rex.isSameAs(same) = true
rex.isSameAs(tom)  = false
```

`name = name` silently assigns the parameter to itself (it compiles without any error), while `this.name = name` sets the field. `birthday()` changes only the pet it was called on, and `this == other` is an identity check.

### 5. `toString()` and `equals`: [`Ex5ToStringEquals.java`](../../code/part-1-core-java/07-classes-and-objects/Ex5ToStringEquals.java)

```text
plain           -> PlainPoint@1dbd16a6
hashCode in hex -> 1dbd16a6
p               -> (1, 2)
p.toString()    -> (1, 2)
label           -> at (1, 2)
p == q          -> false
p.equals(q)     -> false
p == r          -> true
p.equals(r)     -> true
sameSpot(p, q)  -> true
String: s == t -> false, s.equals(t) -> true
```

(The hash may differ on your machine.)

The part after `@` is the hash code in hex. Printing and string concatenation both use `toString()`. For `Point` the inherited `equals` gives the same answers as `==`, while `String`'s own `equals` compares text.

### 6. Arrays of objects: [`Ex6ObjectArrays.java`](../../code/part-1-core-java/07-classes-and-objects/Ex6ObjectArrays.java)

```text
new Item[4]   -> [null, null, null, null]
filled 3      -> [apple x3, bread x1, milk x2, null]
total qty     -> 6
cart          -> [apple x10, bread x1, milk x2, null]
copy          -> [apple x10, null, milk x2, null]
cart[0] == copy[0] -> true
cart[3].name  -> Cannot read field "name" because "<local1>[3]" is null
```

The array starts with no objects at all. Changing `copy[0].qty` also changes `cart[0]` (one shared `Item`), but setting `copy[1] = null` only clears the copy's own slot.

### 7. Garbage collection: [`Ex7Garbage.java`](../../code/part-1-core-java/07-classes-and-objects/Ex7Garbage.java)

Run as `java -Xmx32m -cp out Ex7Garbage` (a 32 MB maximum heap):

```text
max heap: about 32 MB
created 200000 blobs, about 762 MB of int data in total
still reachable: blob 199999
```

Only the latest `Blob` is reachable at any moment, so the GC keeps freeing the older ones. Adding `-Xlog:gc` to the command shows it at work; this run logged 43 collections, each one like `GC(0) Pause Young (Normal) (G1 Evacuation Pause) 18M->1M(32M) 1.180ms` (heap use before, after, and size; the details vary per run). Storing every `Blob` in an array instead throws `java.lang.OutOfMemoryError: Java heap space`.

## Recap

- A **class** describes a kind of object: **fields** (state) and **instance methods** (behaviour, no `static`). `new ClassName()` creates an **object**.
- Each object has its own fields; an instance method works on the object it's called on, so it can't be called as `ClassName.method()`.
- A class-type variable holds a **reference**. `b = a` makes an alias, `==` checks "same object", and `a = new …` only moves `a`'s arrow.
- Passing an object to a method copies the reference: the method can change the object's fields but can't re-point the caller's variable.
- Fields get defaults (`0`, `false`, `null`…); local variables must be assigned before use.
- Using a `null` reference throws `NullPointerException`, whose message names the `null` part (lesson 17 for more).
- `this` is the current object; `this.name = name` sets a field from a same-named parameter. Constructors in depth (overloading, `this(...)`) are lesson 08.
- `println(obj)` calls `toString()`: the default is `ClassName@hash`, so write your own. The default `equals` is the same as `==`.
- `new Item[4]` makes four `null` references, not four objects; copying the array shares the objects.
- Unreachable objects are collected by the garbage collector automatically, at a time the JVM chooses.

---

<!-- nav -->
[← 06 — Arrays](06-arrays.md) · [📋 Roadmap](../ROADMAP.md) · [08 — Encapsulation, constructors & `static` →](08-encapsulation-constructors-static.md)
<!-- /nav -->
