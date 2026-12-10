# 09 — Inheritance & polymorphism

<!-- nav -->
[← 08 — Encapsulation, constructors & `static`](08-encapsulation-constructors-static.md) · [📋 Roadmap](../ROADMAP.md) · [10 — Interfaces & abstract classes →](10-interfaces-and-abstract-classes.md)
<!-- /nav -->

> **Goal:** Build a class on top of another with `extends`, override its methods, and use one parent-type variable to work with many kinds of objects, while knowing what the compiler checks and what the JVM decides at runtime.

## Why inheritance?

Lessons 07 and 08 built single classes. Often several classes share most of their code: a manager and an intern are both employees with a name and a salary, and differ only in how pay is computed. Copy-pasting the shared part into every class means every fix has to be made several times.

**Inheritance** lets one class reuse another and add to it: `class Manager extends Employee` gets everything `Employee` has and adds a team size. `Employee` is the **parent** (also called **superclass** or base class); `Manager` is the **child** (**subclass**). These classes come from the full example, [`Payroll.java`](../../code/part-1-core-java/09-inheritance-and-polymorphism/Payroll.java).

## `extends` and "is-a"

`class Manager extends Employee` means "a `Manager` **is an** `Employee`". Use inheritance only when that sentence is true: a manager is an employee, a circle is a shape. A car is **not** an engine, so `Car extends Engine` would be wrong, even though it would save some typing (see [composition](#composition-over-inheritance) below).

A hierarchy can be several levels deep, and every class without an `extends` silently extends `java.lang.Object`:

```mermaid
flowchart BT
    E["Employee"] -->|"extends"| O["java.lang.Object"]
    M["Manager"] -->|"extends"| E
    I["Intern"] -->|"extends"| E
```

The arrows point from child to parent: a `Manager` is an `Employee`, which is an `Object`. The `instanceof` operator asks this question at runtime: for a dog, `rex instanceof Ex1Animal` and `rex instanceof Object` are both `true` ([Exercise 1](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex1ExtendsBasics.java)).

### What a subclass gets

| Member of the parent | In the child? |
|---|---|
| non-private fields and methods | inherited: usable as if declared in the child |
| `private` fields | **not inherited** by name, but they still **exist** inside every child object |
| `private` methods | not inherited; only the parent's own code can call them |
| constructors | **not** inherited; the child writes its own and calls the parent's with `super(...)` |
| `static` members | belong to the parent class; reachable through the child's name, but not overridden |

A `Manager` object carries everything an `Employee` has, including the `private` fields. The child just has to go through the parent's methods to reach them:

```mermaid
flowchart LR
    ref["m = ➜"] --> obj
    subgraph obj["Manager object on the heap"]
        subgraph EP["Employee part"]
            n["private name = #quot;Grace#quot;"]
            b["private baseSalary = 5000"]
        end
        subgraph MP["Manager part"]
            t["private teamSize = 3"]
        end
    end
```

Writing `System.out.println(name);` inside `Ex1Dog` is a compile error, `error: name has private access in Ex1Animal` (full text in [Exercise 1](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex1ExtendsBasics.java)). The child calls the parent's getter, `getName()`, instead, so the parent still controls its own fields (lesson 08).

### `protected`, briefly

`protected` sits between `private` and `public`: a `protected` member is visible to subclasses **and** to every class in the same package. In this lesson all classes are in the same (unnamed) package, so a `protected` field is visible everywhere here. Prefer `private` fields plus methods; access modifiers and packages in full are lesson 18.

---

## Constructors and `super(...)`

Constructors are not inherited, but every constructor **first runs a parent constructor**. `super(...)` picks which one and passes it arguments. `Manager`'s constructor starts with `super(name, baseSalary);` to build the `Employee` part, then sets `this.teamSize`.

If a constructor doesn't call `super(...)` (or `this(...)` from lesson 08), javac inserts an invisible `super();`, a call to the parent's **no-arg** constructor. A constructor calls either `super(...)` or `this(...)`, never both; a `this(...)` chain still ends in some `super(...)`.

### The implicit `super()` needs a no-arg parent constructor

If the parent only has constructors with parameters, the inserted `super()` has nothing to call ([Exercise 2](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex2ConstructorChain.java)):

```java
// Ex2Vehicle's only constructor is Ex2Vehicle(int wheels)
Ex2Car(String model) {               // ❌ javac inserts super() here
    this.model = model;
}
```

```text
Ex2ConstructorChain.java:44: error: constructor Ex2Vehicle in class Ex2Vehicle cannot be applied to given types;
    Ex2Car(String model) {
                         ^
  required: int
  found:    no arguments
  reason: actual and formal argument lists differ in length
1 error
```

The fix is to call `super(4);` explicitly. The same error appears for a subclass with **no** constructor at all, because its default constructor (lesson 08) also just calls `super()`.

### Call order: top down

Because each constructor starts by calling its parent's, the calls go **up** to `Object`, and the bodies finish **down**: by the time a child's constructor body runs, the parent part is fully set up. With the chain `Ex2SportsCar extends Ex2Car extends Ex2Vehicle`:

```mermaid
flowchart TD
    N["new Ex2SportsCar(#quot;Zed#quot;)"] --> SC["Ex2SportsCar constructor<br/>first line: super(model)"]
    SC --> C["Ex2Car constructor<br/>calls super(4)"]
    C --> V["Ex2Vehicle constructor<br/>implicit super()"]
    V --> O["Object constructor<br/>runs first"]
    O -.->|"bodies then finish in reverse"| B["Ex2Vehicle body, then<br/>Ex2Car body, then<br/>Ex2SportsCar body"]
```

### Java 25: statements before `super(...)`

For most of Java's history `super(...)` had to be the very first statement. Since Java 25, a constructor may run statements **before** it (for example, checking its arguments) as long as they don't read the object or call its methods; Exercise 2 prints a line there. Touching the object, like `System.out.println(this.model);` before `super(4)`, is still `error: cannot reference this before supertype constructor has been called`.

---

## Overriding

A child **overrides** a method by declaring one with the **same name and the same parameter types**. The child's version replaces the parent's for objects of the child class:

```java
@Override                          // in Manager
int monthlyPay() {
    return super.monthlyPay() + 200 * teamSize;
}
```

- `super.monthlyPay()` calls the **parent's** version, so the child extends the logic instead of copying it. (There's no `super.super`; you can only reach one level up.)
- The return type must be the same (for object types, a subtype is also allowed).
- The override can't be **less** visible than the original (a `public` method stays `public`); more in lesson 18.

### `@Override` catches typos

`@Override` is an **annotation**: a note to the compiler saying "this method must override something". Without it, a typo silently creates a brand-new method, and the parent's version keeps running. With it ([Exercise 3](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex3OverrideVsOverload.java)):

```java
@Override
String sond() {          // ❌ typo for sound()
    return "meow";
}
```

```text
Ex3OverrideVsOverload.java:52: error: method does not override or implement a method from a supertype
    @Override
    ^
1 error
```

`@Override` is optional, but worth writing on every override.

### Overriding vs. overloading

Lesson 05's **overloading** (same name, different parameters) is a different thing that just sounds alike:

| | Overriding | Overloading |
|---|---|---|
| Where | child class redefines a parent's method | any class, several methods with one name |
| Parameters | **same** | **different** |
| Chosen by | the object's **runtime** class | the **declared** types of the arguments, at compile time |
| `@Override` | yes | no (it would be an error) |

Exercise 3 shows the difference: with `greet(Ex3Animal)` and `greet(Ex3Cat)` overloads, `greet(cat)` on a variable declared `Ex3Animal` picks `greet(Ex3Animal)`, even though the object is a cat. Overload choice never looks at the object.

---

## Polymorphism

Since every `Manager` is an `Employee`, a variable of type `Employee` can point to a `Manager`:

```java
Employee e = new Manager("Grace", 5000, 3);
System.out.println(e.monthlyPay());   // 5600 (the Manager version)
```

**Polymorphism** ("many forms") means one variable type, many possible object classes behind it. When you call an overridden method, the JVM looks at the **actual object**, not the variable's type, to decide which version to run. This is **dynamic dispatch**.

The real payoff is one loop over a mixed array. The full example's `for (Employee e : staff)` adds up `e.monthlyPay()` for plain employees, managers and interns alike, and each object runs its own version. The loop doesn't know which subclasses exist, so adding a `Contractor extends Employee` later needs no change to it.

### How the JVM finds the method

At runtime, the JVM starts at the object's own class and walks **up** the hierarchy until it finds the method:

```mermaid
flowchart TD
    Call["e.monthlyPay()<br/>e points to a Manager"] --> Q1{"Does Manager<br/>declare monthlyPay?"}
    Q1 -->|"yes"| R1["run Manager.monthlyPay"]
    Q1 -->|"no"| Q2{"Does Employee<br/>declare it?"}
    Q2 -->|"yes"| R2["run Employee.monthlyPay"]
    Q2 -->|"no"| Q3["keep going up<br/>to Object"]
```

That's why in [Exercise 4](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex4DynamicDispatch.java), `Ex4Square` (which only overrides `name()`) uses `Ex4Rect`'s `area()`. It's also why a parent method that calls another method can end up running the child's code: `Ex3Animal.speak()` calls `sound()`, and for a cat that's `"meow"`.

Only instance methods are dispatched this way. A field with the same name in the child **hides** the parent's field (the object then has two fields), and which one you get depends on the variable's declared type. `static` methods belong to a class and are hidden too, not overridden; `@Override` on one is the error `static methods cannot be annotated with @Override`. Exercise 4 shows the field case.

---

## Compile-time type vs. runtime type

Every variable has a **declared (compile-time) type**, and every object has a **runtime type** (the class it was created with). With `Ex5Pet p = new Ex5Dog();` the declared type is `Ex5Pet` and the runtime type is `Ex5Dog`. The two types answer different questions:

```mermaid
flowchart LR
    subgraph CT["Compile time: javac"]
        A["looks at the declared type Ex5Pet<br/>Is this method in Ex5Pet?<br/>no means compile error"]
    end
    subgraph RT["Runtime: JVM"]
        B["looks at the object's class Ex5Dog<br/>Which version runs?<br/>the most specific override"]
    end
    CT --> RT
```

So you can only call methods the **declared type** knows about, even if the object has more ([Exercise 5](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex5CastsAndInstanceof.java)):

```java
Ex5Pet p = new Ex5Dog();   // declared Ex5Pet, really an Ex5Dog
p.fetch();                 // ❌ Ex5Pet has no fetch()
```

```text
Ex5CastsAndInstanceof.java:21: error: cannot find symbol
        p.fetch();
         ^
  symbol:   method fetch()
  location: variable p of type Ex5Pet
1 error
```

### Upcasting and downcasting

| | Direction | Written | Can fail? |
|---|---|---|---|
| **Upcast** | child to parent (`Ex5Dog` to `Ex5Pet`) | implicit: `Ex5Pet p = dog;` | never |
| **Downcast** | parent to child (`Ex5Pet` to `Ex5Dog`) | explicit: `(Ex5Dog) p` | yes, at runtime |

A downcast is a promise to the compiler: "trust me, this `Ex5Pet` is really an `Ex5Dog`". The JVM checks the promise. If the object is something else, the cast throws:

```java
Ex5Pet fishAsPet = new Ex5Fish();
Ex5Dog wrong = (Ex5Dog) fishAsPet;
// throws java.lang.ClassCastException: class Ex5Fish cannot be cast to class Ex5Dog (Ex5Fish and Ex5Dog are in unnamed module of loader 'app')
```

(The part in parentheses names the module and class loader; lesson 25 explains class loaders.) A cast between unrelated classes, which can **never** succeed, doesn't even compile: `String s = (String) p;` gives `error: incompatible types: Ex5Pet cannot be converted to String`.

### `instanceof` with pattern matching

Check before you cast. `instanceof` with a variable name tests the type, casts, and declares a new variable in one step:

```java
for (Ex5Pet pet : pets) {
    if (pet instanceof Ex5Dog dog) {      // dog exists only where the test is true
        dog.fetch();
    } else if (pet instanceof Ex5Fish fish) {
        fish.swim();
    }
}
```

`instanceof` is `false` for `null`, so the pattern variable is never `null`. A long chain of `instanceof` checks is often a sign that the behaviour belongs in an overridden method instead; dispatch does the choosing for you.

---

## `Object`: the root of every class

Every class inherits these methods from `java.lang.Object` (among a few others):

| Method | Default behaviour |
|---|---|
| `toString()` | `ClassName@` + hash code in hex, like `Ex6Plain@1dbd16a6` |
| `equals(Object o)` | `this == o`: same object? |
| `hashCode()` | an identity-based number (the `@…` part of `toString`) |
| `getClass()` | the object's runtime class (`getClass().getSimpleName()` gives `"Manager"`) |

`println(obj)` and `"text" + obj` call `toString()`, so overriding it gives readable output. This is the same `[I@…` you saw for arrays in lesson 06.

### Overriding `equals`

The default `equals` asks "same object?". For a value-like class such as a point, two objects with the same coordinates should be equal. A basic correct version ([Exercise 6](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex6EqualsHashCode.java)):

```java
// inside: final class Ex6Point { private final int x; private final int y; ... }
@Override
public boolean equals(Object o) {          // parameter type must be Object
    if (this == o) {
        return true;
    }
    if (!(o instanceof Ex6Point other)) {  // also handles null
        return false;
    }
    return x == other.x && y == other.y;
}

@Override
public int hashCode() {
    return Objects.hash(x, y);             // java.util.Objects
}
```

- The parameter must be `Object`. `equals(Ex6Point o)` would be an **overload**, not an override; with `@Override` on it, javac reports the same `method does not override or implement a method from a supertype` error as above.
- `equals` and `hashCode` are `public` in `Object`, so the overrides must be `public` too.
- The class is `final` (below), so no subclass can add fields and make `equals` asymmetric. Equality across a class hierarchy is genuinely tricky, which is one reason value classes are usually final.

### The `hashCode` rule

If `a.equals(b)` is true, then `a.hashCode() == b.hashCode()` **must** be true. Override both or neither, and compute both from the same fields. Exercise 6's `Ex6HalfPoint` overrides only `equals`: two equal objects end up with different hash codes. (Compiled with `javac -Xlint:all`, it gets `warning: [overrides] Class Ex6HalfPoint overrides equals, but neither it nor any superclass overrides hashCode method`.) Nothing visibly breaks yet, but hash-based collections like `HashMap` and `HashSet` use `hashCode` to find objects and will lose track of them; lesson 13 shows why. Records (lesson 11) generate correct `equals`, `hashCode` and `toString` for you.

---

## `final`, single inheritance, and composition

### `final` methods and classes

`final` (lesson 08 used it on fields) also works on methods and classes:

| Written | Meaning |
|---|---|
| `final int monthlyPay()` | subclasses can't override this method |
| `final class Ex6Point` | no class can extend this one |

`String` is a `final` class, so nobody can create a subclass that changes how strings behave. Both rules are checked by javac ([Exercise 7](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex7FinalAndComposition.java) has the full messages): overriding a final method gives `error: bankName() in Ex7Savings cannot override bankName() in Ex7Account` with the note `overridden method is final`, and `class Ex7MyString extends String { }` gives `error: cannot inherit from final String`.

### One parent only

A Java class extends **exactly one** class (`Object` if you don't say). `class Ex7Both extends Ex7Account, Ex7Engine` isn't even valid syntax: javac stops at the comma with `error: '{' expected`. To give a class several "roles", Java uses **interfaces**, and a class can implement many of them (lesson 10).

### Composition over inheritance

Inheritance couples the child tightly to the parent: a change in the parent reaches every child. When the relationship is **"has-a"** rather than "is-a", use a field instead and **delegate** to it. Inherit only when the child really is a kind of the parent and should be usable everywhere the parent is. Exercise 7's `Ex7Car` holds a `private final Ex7Engine engine` and its `drive()` calls `engine.start()`:

```mermaid
flowchart LR
    subgraph IsA["is-a: inheritance"]
        Mg["Manager"] -->|"extends"| Em["Employee"]
    end
    subgraph HasA["has-a: composition"]
        Car["Ex7Car"] -->|"field: engine"| Eng["Ex7Engine"]
    end
```

---

## Full example

### [`Payroll.java`](../../code/part-1-core-java/09-inheritance-and-polymorphism/Payroll.java)

```java
public class Payroll {
    public static void main(String[] args) {
        Employee[] staff = {
            new Employee("Ada", 4000),
            new Manager("Grace", 5000, 3),
            new Intern("Linus", 1500),
            new Manager("Alan", 5500, 2)
        };

        int total = 0;
        for (Employee e : staff) {
            int pay = e.monthlyPay();          // dynamic dispatch: the object's class decides
            total += pay;
            System.out.println(e + " -> " + pay);
        }
        System.out.println("Total: " + total);

        for (Employee e : staff) {
            if (e instanceof Manager m) {      // pattern matching: test and cast in one step
                System.out.println(m.getName() + " leads " + m.getTeamSize() + " people");
            }
        }
    }
}

class Employee {
    private final String name;
    private final int baseSalary;

    Employee(String name, int baseSalary) {
        this.name = name;
        this.baseSalary = baseSalary;
    }

    String getName() {
        return name;
    }

    int getBaseSalary() {
        return baseSalary;
    }

    int monthlyPay() {
        return baseSalary;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" + name + ")";
    }
}

class Manager extends Employee {
    private final int teamSize;

    Manager(String name, int baseSalary, int teamSize) {
        super(name, baseSalary);               // the Employee part is built first
        this.teamSize = teamSize;
    }

    int getTeamSize() {
        return teamSize;
    }

    @Override
    int monthlyPay() {
        return super.monthlyPay() + 200 * teamSize;   // reuse the parent's logic, then add to it
    }
}

class Intern extends Employee {
    Intern(String name, int baseSalary) {
        super(name, baseSalary);
    }

    @Override
    int monthlyPay() {
        return getBaseSalary() / 2;            // private baseSalary is reached through a getter
    }
}
```

```text
Employee(Ada) -> 4000
Manager(Grace) -> 5600
Intern(Linus) -> 750
Manager(Alan) -> 5900
Total: 16250
Grace leads 3 people
Alan leads 2 people
```

`toString` is written once in `Employee`, but `getClass()` returns the runtime class, so it prints `Manager(Grace)` for a manager. The first loop never mentions `Manager` or `Intern`; the second uses `instanceof Manager m` because only managers have `getTeamSize()`.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/09-inheritance-and-polymorphism/`](../../code/part-1-core-java/09-inheritance-and-polymorphism/). Compile and run it from there:

```bash
cd code/part-1-core-java/09-inheritance-and-polymorphism
javac -d out *.java
java -cp out Ex1ExtendsBasics      # ...and so on for each class
```

### 1. `extends` and what's inherited: [`Ex1ExtendsBasics.java`](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex1ExtendsBasics.java)

```text
Rex eats
Rex barks
name via getter: Rex
legs (protected field): 4
Rex has 4 legs
rex instanceof Ex1Dog    -> true
rex instanceof Ex1Animal -> true
rex instanceof Object    -> true
parent class: Ex1Animal
grandparent:  java.lang.Object
generic instanceof Ex1Dog -> false
```

`Ex1Dog` uses the inherited `eat()` and reaches the private `name` only through `getName()`. Every dog is an animal and an `Object`, but a plain `Ex1Animal` is not a dog.

### 2. Constructor chaining: [`Ex2ConstructorChain.java`](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex2ConstructorChain.java)

```text
-- new Ex2SportsCar("Zed") --
0. Ex2Car prologue
1. Ex2Vehicle(4)
2. Ex2Car(Zed)
3. Ex2SportsCar(Zed)
built: Zed on 4 wheels
-- new Ex2Child() --
Ex2Base() runs first
Ex2Child() runs second
```

Constructor bodies finish from the top of the hierarchy down. Line `0.` comes from a Java 25 statement placed before `super(4)`. `Ex2Child` never writes `super()`, yet `Ex2Base()` still runs first. The file's header comment holds the "cannot be applied to given types" error from the broken version.

### 3. Overriding vs. overloading: [`Ex3OverrideVsOverload.java`](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex3OverrideVsOverload.java)

```text
plain.speak() -> The animal says ...
cat.speak()   -> The animal says meow!
greet(plain) -> hello, animal
greet(cat)   -> hello, animal
greet(new Ex3Cat()) -> hello, cat
meow meow meow
```

`cat.speak()` runs `Ex3Cat`'s override, which calls `super.speak()`, which in turn calls the overridden `sound()`. The `greet` overloads are picked from the declared type, so `greet(cat)` says "animal". `speak(int)` is an overload living next to the `speak()` override.

### 4. Dynamic dispatch over a mixed array: [`Ex4DynamicDispatch.java`](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex4DynamicDispatch.java)

```text
circle  area   3.14
rect    area   6.00
square  area   4.00
shape   area   0.00
total area 13.14
square of 3: 9.0 (from Ex4Rect.area)
field via Ex4Shape ref:  shape-field
field via Ex4Circle ref: circle-field
```

(`%.2f` uses your system's locale, so some systems print `3,14`.)

One loop handles four classes. `Ex4Square` inherits `area()` from `Ex4Rect`. The same `Ex4Circle` object shows two different `label` values depending on the variable's type, because fields are hidden, not overridden.

### 5. Casts and `instanceof`: [`Ex5CastsAndInstanceof.java`](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex5CastsAndInstanceof.java)

```text
p.name() -> dog
runtime class: Ex5Dog
dog fetches the ball
dog fetches the ball
fish swims
pet does nothing special
null instanceof Ex5Pet -> false
class Ex5Fish cannot be cast to class Ex5Dog (Ex5Fish and Ex5Dog are in unnamed module of loader 'app')
```

The downcast `(Ex5Dog) p` works because `p` really points to a dog. The pattern-matching loop picks the right subtype method safely. The last cast compiles but fails at runtime with `ClassCastException` (caught here only to print its message; `try`/`catch` is lesson 12).

### 6. `equals`, `hashCode` and `toString`: [`Ex6EqualsHashCode.java`](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex6EqualsHashCode.java)

```text
default toString: Ex6Plain@1dbd16a6
default equals:   false (same as a == b)
toString: (1, 2)
p == q      -> false
p.equals(q) -> true
p.equals(r) -> false
p.equals(null)    -> false
p.equals("(1, 2)") -> false
hash p, q: 994, 994
half equals: true, same hash: false
via Object ref: (1, 2), equals q: true
```

(The hash after `Ex6Plain@` may differ on your machine.)

Without overrides, `Ex6Plain` prints as `Ex6Plain@…` and equals only itself. `Ex6Point` compares coordinates and returns equal hash codes for equal points. `Ex6HalfPoint` breaks the `hashCode` rule: equal objects, different hashes.

### 7. `final` and composition: [`Ex7FinalAndComposition.java`](../../code/part-1-core-java/09-inheritance-and-polymorphism/Ex7FinalAndComposition.java)

```text
Java Bank / savings
engine (150 hp) starts
car drives
horsepower: 150
```

`Ex7Savings` overrides `type()` but can't touch the `final` `bankName()`. The header comment shows the three real compile errors: overriding a `final` method, extending `String`, and listing two parents. `Ex7Car` gets engine behaviour by holding an `Ex7Engine` and delegating to it.

## Recap

- `class B extends A` means "a B **is an** A": B inherits A's non-private fields and methods. Every class ultimately extends `Object`.
- Private parent fields exist inside the child object but are reachable only through the parent's methods. `protected` opens a member to subclasses and the package.
- Constructors aren't inherited. Each one starts by running a parent constructor: `super(...)` explicitly, or an implicit `super()` that needs a no-arg parent constructor. Parts are built top down.
- **Overriding** (same signature, chosen at runtime) is not **overloading** (different parameters, chosen at compile time). Mark overrides with `@Override`; call the parent's version with `super.method()`.
- **Polymorphism**: a parent-type variable or array can hold any subtype, and **dynamic dispatch** runs the object's own override. Fields and static methods aren't dispatched.
- The **declared type** decides what you may call; the **runtime type** decides which version runs. Upcasts are implicit; downcasts need a cast and may throw `ClassCastException`. Use `if (x instanceof Dog d)`.
- Override `toString` for readable output. If you override `equals(Object)`, override `hashCode` too, using the same fields (why it matters: lesson 13; records do it for you: lesson 11).
- `final` methods can't be overridden and `final` classes (like `String`) can't be extended.
- Java has single inheritance (interfaces: lesson 10). For "has-a" relationships, prefer composition: hold the other object in a field.

---

<!-- nav -->
[← 08 — Encapsulation, constructors & `static`](08-encapsulation-constructors-static.md) · [📋 Roadmap](../ROADMAP.md) · [10 — Interfaces & abstract classes →](10-interfaces-and-abstract-classes.md)
<!-- /nav -->
