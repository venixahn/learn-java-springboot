# 10 — Interfaces & abstract classes

<!-- nav -->
[← 09 — Inheritance & polymorphism](09-inheritance-and-polymorphism.md) · [📋 Roadmap](../ROADMAP.md) · [11 — Records & enums →](11-records-and-enums.md)
<!-- /nav -->

> **Goal:** Write classes that are only meant as a base for others (`abstract`), describe what a type *can do* with interfaces, combine several interfaces in one class, and know which of the two tools to reach for.

## Why "abstract"?

In lesson 09 every class in a hierarchy could be instantiated: `new Employee(...)` made sense. Some parent classes don't. Take shapes: a circle has an area, a rectangle has an area, but what is the area of "a shape"? There is no sensible body for that method, and no one should ever create a plain shape.

```java
abstract class Shape {
    private final String name;

    protected Shape(String name) { this.name = name; }   // yes, a constructor

    public abstract double perimeter();                 // no body, just a ;

    public String getName() { return name; }
}
```

- An **abstract method** has a signature but no body. It says "every concrete shape has this method, but each one decides how it works".
- An **abstract class** is marked `abstract`. It may contain abstract methods, and it **cannot be instantiated**.
- A class with even one abstract method must be declared `abstract`. (The reverse isn't required: an abstract class may have no abstract methods at all, just to forbid `new`.)

Everything else from lessons 07–09 still works: an abstract class can have fields, constructors, `static` members, private helpers and ordinary methods.

### You can't instantiate it

```java
Ex1Animal x = new Ex1Animal("generic");   // ❌ Ex1Animal is abstract
```

```text
Ex1AbstractBasics.java:24: error: Ex1Animal is abstract; cannot be instantiated
        Ex1Animal x = new Ex1Animal("generic");
                      ^
1 error
```

The constructor is still useful: subclasses call it with `super(name)`, exactly as in lesson 09. So it is often `protected`, meaning "for subclasses". Variables of the abstract type are fine too: `Ex1Animal a = new Ex1Dog("Rex");` is ordinary polymorphism.

`abstract final class` is `error: illegal combination of modifiers: abstract and final` ("must be extended" versus "can't be"), and an abstract method with a body is `error: abstract methods cannot have a body`.

### A subclass must fill in the blanks

A class that extends an abstract class has two options for each inherited abstract method: **implement it** (override it with a body), or be declared `abstract` itself. Forgetting is a compile error, reported on the class:

```java
class Ex1Fish extends Ex1Animal {          // ❌ no sound() method
    Ex1Fish(String name) { super(name); }
}
```

```text
Ex1AbstractBasics.java:60: error: Ex1Fish is not abstract and does not override abstract method sound() in Ex1Animal
class Ex1Fish extends Ex1Animal {
^
1 error
```

This is the main benefit: the compiler now guarantees that every concrete animal has a `sound()`, so `Ex1Animal.introduce()` can safely call it.

```mermaid
flowchart BT
    AN["Ex1Animal (abstract)<br/>name, constructor,<br/>introduce(), abstract sound()"]
    DO["Ex1Dog<br/>sound() = woof"] -->|"extends"| AN
    FI["Ex1Fish<br/>sound() = ..."] -->|"extends"| AN
    PU["Ex1Puppy<br/>overrides sound() again"] -->|"extends"| DO
    PE["Ex1Pet (abstract)<br/>adds abstract owner()"] -->|"extends"| AN
    PA["Ex1Parrot<br/>implements sound() and owner()"] -->|"extends"| PE
```

`Ex1Pet` stays abstract, so it may leave `sound()` open and even add another abstract method. The first concrete class below it, `Ex1Parrot`, has to implement both ([Exercise 1](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex1AbstractBasics.java)).

### The template-method pattern

A common use of an abstract class: it fixes the **order of the steps** of an algorithm in one method, and leaves some of the steps to the subclasses. That method is the **template method**, and it is usually `final` so no subclass can change the recipe:

```java
abstract class Ex2Beverage {
    final void prepare() {          // the template method
        step("boil water");
        brew();                     // abstract: each drink must say how
        step("pour into cup");
        addExtras();                // a "hook": empty by default, may be overridden
    }

    abstract void brew();
    void addExtras() { }
    // ...
}
```

```mermaid
flowchart LR
    P["prepare()<br/>final, in Ex2Beverage"] --> S1["boil water<br/>(fixed)"]
    S1 --> S2["brew()<br/>abstract: the subclass<br/>must implement it"]
    S2 --> S3["pour into cup<br/>(fixed)"]
    S3 --> S4["addExtras()<br/>hook: the subclass<br/>may override it"]
```

`Ex2Tea` and `Ex2Coffee` only write `brew()` and `addExtras()`; neither repeats the boiling and pouring. Dynamic dispatch (lesson 09) makes it work: the call to `brew()` inside `prepare()` runs the subclass's version. Trying to override `prepare()` itself fails with `prepare() in Ex2Coffee cannot override prepare() in Ex2Beverage` / `overridden method is final` ([Exercise 2](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex2TemplateMethod.java)). The full example's `Shape.describe()` is a template method too.

---

## Interfaces: a contract of what a type can do

A class has exactly one parent (lesson 09). But a duck is a bird that can also **swim** and **fly**, and so can things that aren't birds at all: fish swim, planes fly. An **interface** describes such an ability as a list of methods, with no state:

```java
interface Ex3Swimmer {
    void swim();                    // implicitly public and abstract
}

interface Ex3Flyer {
    int MAX_ALTITUDE_M = 12_000;    // implicitly public static final
    void fly();
}
```

A class signs the contract with `implements`, and must then implement every abstract method of the interface (or be `abstract`), just as with an abstract class:

```java
class Ex3Duck extends Ex3Bird implements Ex3Swimmer, Ex3Flyer {
    @Override public void swim() { ... }
    @Override public void fly()  { ... }
}
```

- `extends` comes first and names at most **one** class; `implements` can list **many** interfaces, separated by commas.
- An interface is a type. `Ex3Swimmer s = duck;` works, and `duck instanceof Ex3Flyer` is `true`.
- Like an abstract class, an interface can't be instantiated: `new Ex3Swimmer()` is `error: Ex3Swimmer is abstract; cannot be instantiated`.
- An interface can't have instance fields or constructors. Every field is a **constant**: `public static final`, whether you write those words or not.
- An interface can itself `extend` other interfaces (`interface Amphibian extends Ex3Swimmer, Ex3Walker`).

```mermaid
flowchart BT
    DU["Ex3Duck"] -->|"extends"| BI["Ex3Bird"]
    DU -.->|"implements"| SW["Ex3Swimmer (interface)<br/>swim()"]
    DU -.->|"implements"| FL["Ex3Flyer (interface)<br/>fly(), MAX_ALTITUDE_M"]
    FS["Ex3Fish"] -.->|"implements"| SW
    PL["Ex3Plane"] -.->|"implements"| FL
```

Solid arrows are "is-a" through `extends`, dotted ones are "can-do" through `implements`. `Ex3Fish` and `Ex3Plane` have nothing in common with birds, yet one `Ex3Swimmer[]` array holds a duck and a fish, and one loop calls `swim()` on both ([Exercise 3](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex3MultipleInterfaces.java)).

### Implementations must be `public`

Because interface methods are implicitly `public`, the implementing method must be `public` too. Leaving it out makes the method package-private, which is "weaker" than the original, and lesson 09's rule says an override can't reduce visibility:

```text
Ex3MultipleInterfaces.java:73: error: swim() in Ex3Duck cannot implement swim() in Ex3Swimmer
    void swim() { System.out.println(name + " paddles"); }
         ^
  attempting to assign weaker access privileges; was public
1 error
```

And because interface fields are `final`, `Ex3Flyer.MAX_ALTITUDE_M = 20_000;` fails with `error: cannot assign a value to static final variable MAX_ALTITUDE_M`. Constants are best kept to values that really belong to the contract; a utility class (lesson 08) or an enum (lesson 11) is often a better home for the rest.

---

## Interfaces with code: `default`, `static`, `private`

Originally interfaces held only abstract methods and constants. Since Java 8 and 9 they can also contain three kinds of methods **with** bodies:

| Kind | Written as | Who calls it | Inherited by implementers? |
|---|---|---|---|
| abstract | `String hello();` | callers, on an object | yes, and must be implemented |
| `default` | `default String greet(String n) { ... }` | callers, on an object | yes, and may be overridden |
| `static` | `static String formal(String n) { ... }` | `Ex4Greeter.formal(...)` | no |
| `private` | `private static String frame(String t) { ... }` | only the interface's own methods | no |

```java
interface Ex4Greeter {
    String hello();
    default String greet(String name) {
        return frame(hello() + ", " + name + "!");
    }
    static String formal(String name) {
        return name.isEmpty() ? "Dear guest" : frame("Dear " + name);
    }
    private static String frame(String text) {
        return "[ " + text + " ]";
    }
}
```

A **default method** is a normal instance method that every implementer inherits. `Ex4English` writes only `hello()` and gets `greet()` for free; `Ex4Pirate` overrides `greet()` with its own version. The main reason defaults exist: an interface that's already implemented by many classes can gain a new method without breaking any of them.

A default method can call the abstract ones (`hello()` above), but it can't use instance fields (state), because an interface has none. That's the big difference from an abstract class.

A **static method** belongs to the interface and must be called through its name. Calling it through an object, which works for static methods of a class (lesson 08), is an error here ([Exercise 4](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex4DefaultMethods.java)):

```text
Ex4DefaultMethods.java:25: error: illegal static interface method call
        System.out.println(en.formal("Ada"));
                                    ^
  the receiver expression should be replaced with the type qualifier 'Ex4Greeter'
1 error
```

A **private method** is a helper: private instance methods help the default methods, and private static methods can also help the static ones. It's invisible to implementers and callers.

### The diamond: two defaults with the same name

A class may implement two interfaces that both provide a default method with the same signature. Which one should it inherit? Java refuses to guess:

```java
interface Ex5Walker  { default String move() { return "walks"; } }
interface Ex5Swimmer { default String move() { return "swims"; } }

class Ex5Frog implements Ex5Walker, Ex5Swimmer { }    // ❌
```

```text
Ex5DiamondDefaults.java:37: error: types Ex5Walker and Ex5Swimmer are incompatible;
class Ex5Frog implements Ex5Walker, Ex5Swimmer { }
^
  class Ex5Frog inherits unrelated defaults for move() from types Ex5Walker and Ex5Swimmer
1 error
```

```mermaid
flowchart BT
    FR["Ex5Frog<br/>which move()?"] -.->|"implements"| WA["Ex5Walker<br/>default move() = walks"]
    FR -.->|"implements"| SW["Ex5Swimmer<br/>default move() = swims"]
    WA -.-> Q["two unrelated defaults:<br/>compile error until Ex5Frog<br/>overrides move() itself"]
    SW -.-> Q
```

The fix is to override the method in the class. Inside, `InterfaceName.super.method()` calls one particular interface's default, so the class can pick one or combine both:

```java
class Ex5Frog implements Ex5Walker, Ex5Swimmer {
    @Override
    public String move() {
        return Ex5Walker.super.move() + ", then " + Ex5Swimmer.super.move();
    }
}
```

`new Ex5Frog().move()` returns `walks, then swims`. This is the interface version of lesson 09's `super.method()`, and it only works for interfaces the class implements directly.

Interfaces have no instance fields, so unlike multiple inheritance of classes, the only possible conflict is between method bodies, and javac reports it. When a method could come from several places, the rules are:

1. **A class wins.** A method declared in the class or one of its superclasses beats any interface default.
2. **The more specific interface wins.** If `B extends A` and both have a default `m()`, `B`'s is used.
3. **Otherwise it's the error above**, and the class must override the method.

`Ex5Robot extends Ex5Machine implements Ex5Walker`, and `Ex5Machine` has its own `public String move()`, so a robot `rolls on wheels` and `Ex5Walker`'s default is ignored ([Exercise 5](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex5DiamondDefaults.java)).

---

## Programming to an interface

When a variable, parameter or array only needs an ability, give it the **interface** type, not a class:

```java
Measurable[] things = {circle, rectangle, new Plot("garden", 120)};
double total = Measurable.totalArea(things);    // works for anything Measurable
```

`totalArea` doesn't know about circles or plots. Any class written later that implements `Measurable` works with it unchanged. You'll see this constantly with the collections library (lesson 13):

```java
List<String> names = new ArrayList<>();         // type: the List interface; object: an ArrayList
```

The rest of the code only uses `List` methods, so switching to another kind of list later means changing one word. Spring Boot is built on the same idea: your classes depend on interfaces, and Spring supplies the implementing object at startup, which makes parts easy to swap and to test (lessons 34, 37 and 44).

---

## Abstract class or interface?

| | Abstract class | Interface |
|---|---|---|
| A class can have | **one** (it `extends` it) | **many** (it `implements` them) |
| Instance fields (state) | yes | no, only `public static final` constants |
| Constructors | yes, called with `super(...)` | no |
| Method bodies | any methods | `default`, `static` and `private` methods |
| Member access | any (`private`, `protected`, ...) | abstract and default methods are always `public` |
| Relationship | "is-a" with shared code and state | "can-do", across unrelated classes |
| `new` | not allowed | not allowed |

Rules of thumb:

- **Start with an interface** when you describe an ability or a contract (`Measurable`, `Comparable`, `List`). It doesn't use up the class's one `extends`, and unrelated classes can implement it.
- **Use an abstract class** when closely related classes share **state and code**: fields, a constructor that checks them, a template method.
- Both together is common: an interface for the contract, and an abstract class that implements it partly so concrete classes have less to write. The full example does this with `Measurable` and `Shape`.

---

## Functional interfaces (a preview)

An interface with exactly **one abstract method** is a **functional interface**. Default and static methods don't count, and neither do public `Object` methods such as `equals` (`Comparator` declares one). The annotation `@FunctionalInterface` asks javac to check it:

```java
@FunctionalInterface
interface Ex6Check {
    boolean test(int n);                          // the single abstract method
    default String describe(int n) { ... }        // allowed: it has a body
}
```

Such an interface is really "a method you can pass around". `count(numbers, check)` counts the numbers for which `check.test(n)` is true, and the caller decides what the test is. Writing a whole named class for each test is a lot of ceremony, so Java has **anonymous classes**: a class without a name, declared and instantiated in one expression:

```java
Ex6Check big = new Ex6Check() {
    @Override
    public boolean test(int n) {
        return n > 10;
    }
};
```

Lesson 15 replaces those six lines with a **lambda**, `n -> n > 10`, which works for any functional interface. Adding a second abstract method breaks that, and javac says so at the annotation ([Exercise 6](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex6FunctionalInterface.java)):

```text
Ex6FunctionalInterface.java:52: error: Unexpected @FunctionalInterface annotation
@FunctionalInterface
^
  Ex6Check is not a functional interface
    multiple non-overriding abstract methods found in interface Ex6Check
```

javac also flags the lambda and both classes that implement `Ex6Check`, because none of them has the new method: `4 errors` in total.

---

## `sealed`: choosing who may implement

Normally anyone can implement an interface or extend a non-final class. A **sealed** type lists the only types that are allowed to, with `permits`:

```java
sealed interface Ex7Payment permits Ex7Card, Ex7Cash, Ex7Voucher { ... }

final class Ex7Card implements Ex7Payment { ... }
final class Ex7Cash implements Ex7Payment { ... }
non-sealed class Ex7Voucher implements Ex7Payment { ... }
```

Any other class that tries is rejected:

```text
Ex7Sealed.java:99: error: class is not allowed to extend sealed class: Ex7Payment (as it is not listed in its 'permits' clause)
final class Ex7Crypto implements Ex7Payment {
      ^
1 error
```

(javac says "class" and "extend" even though `Ex7Payment` is an interface.) Each permitted type must say how the hierarchy continues below it, or it's `error: sealed, non-sealed or final modifiers expected`:

| Modifier on the permitted type | Meaning |
|---|---|
| `final` | no subtypes at all |
| `sealed ... permits ...` | its own closed list |
| `non-sealed` | open again: anyone may extend it |

```mermaid
flowchart BT
    CA["Ex7Card (final)"] -.->|"implements"| PA["Ex7Payment<br/>sealed interface<br/>permits Card, Cash, Voucher"]
    CS["Ex7Cash (final)"] -.->|"implements"| PA
    VO["Ex7Voucher (non-sealed)"] -.->|"implements"| PA
    GV["Ex7GiftVoucher"] -->|"extends, allowed"| VO
    CR["Ex7Crypto"] -.->|"not in permits:<br/>compile error"| PA
```

`sealed` classes work the same way (`sealed abstract class Shape permits Circle, Square`). The permitted types must be in the same package as the sealed type (or the same module, once you use modules). The value of sealing: code that handles an `Ex7Payment` knows the complete list of cases. Lesson 11's records and pattern-matching `switch` build on that, and javac can then check that every case is handled ([Exercise 7](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex7Sealed.java)).

---

## Full example

### [`ShapeGallery.java`](../../code/part-1-core-java/10-interfaces-and-abstract-classes/ShapeGallery.java)

The example combines both tools. `Measurable` is an interface with one abstract method, a default, a static and a private method. `Shape` is an abstract class that implements it, holds a name, counts its instances and has a template method. `Resizable` is a second interface that only some shapes implement, and `Plot` is `Measurable` without being a `Shape`.

```mermaid
flowchart BT
    SH["Shape (abstract)<br/>name, describe(),<br/>abstract perimeter()"] -.->|"implements"| ME["Measurable (interface)<br/>area(), sizeLabel(),<br/>totalArea()"]
    PL["Plot"] -.->|"implements"| ME
    CI["Circle"] -->|"extends"| SH
    RE["Rectangle"] -->|"extends"| SH
    TR["Triangle"] -->|"extends"| SH
    CI -.->|"implements"| RS["Resizable (interface)<br/>resize()"]
    RE -.->|"implements"| RS
```

```java
interface Measurable {
    double area();
    default String sizeLabel() { ... }                    // "circle is small"
    static double totalArea(Measurable[] items) { ... }   // sums area()
    private static String category(double area) { ... }   // small, medium or large
}

abstract class Shape implements Measurable {
    private final String name;
    protected Shape(String name) { this.name = name; count++; }   // count is a static counter

    public abstract double perimeter();
    // area() comes from Measurable and is still abstract here

    public final String describe() {                      // template method
        return String.format("%-9s area %6.2f, perimeter %5.2f", name, area(), perimeter());
    }
    // getName(), created(), toString() returns the name
}

class Circle extends Shape implements Resizable { ... }   // area, perimeter, resize
```

`Shape` doesn't implement `area()`, which is allowed because it is abstract. `main` describes three shapes, sums the areas of a `Measurable[]` that mixes shapes and a plot, and resizes only the shapes that are `instanceof Resizable`:

```text
circle    area   3.14, perimeter  6.28
rectangle area  12.00, perimeter 14.00
triangle  area   6.00, perimeter 12.00
total area: 135.14
circle is small
rectangle is medium
plot garden is large
resized: circle    area  12.57, perimeter 12.57
resized: rectangle area  48.00, perimeter 28.00
not resizable: triangle
shapes created: 3
```

`%.2f` and `%6.2f` use your locale's decimal separator, so on a German system you'd see `3,14`. `Plot` has no `perimeter()` and no `describe()`, but it gets `sizeLabel()` from the interface like the shapes do. `Triangle` never signed `Resizable`, so the pattern-matching `instanceof` skips it.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/10-interfaces-and-abstract-classes/`](../../code/part-1-core-java/10-interfaces-and-abstract-classes/). Compile and run it from there:

```bash
cd code/part-1-core-java/10-interfaces-and-abstract-classes
javac -d out *.java
java -cp out ShapeGallery
java -cp out Ex1AbstractBasics      # ...and so on for each class
```

### 1. Abstract classes: [`Ex1AbstractBasics.java`](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex1AbstractBasics.java)

```text
Rex says woof
Nemo says ...
Bit says yip (woof)
animals created: 3
Tweety says tweet, owned by Granny
```

`Ex1Animal` has a field, a constructor, a static counter and a normal method that calls the abstract `sound()`. The two compile errors from the start of the lesson are recorded in the file, and `Ex1Pet` shows an abstract subclass of an abstract class.

### 2. The template method: [`Ex2TemplateMethod.java`](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex2TemplateMethod.java)

```text
tea:
  boil water
  steep the tea bag for 3 minutes
  pour into cup
  add lemon
coffee with milk:
  boil water
  drip water through the ground coffee
  pour into cup
  add milk
black coffee:
  boil water
  drip water through the ground coffee
  pour into cup
```

All three drinks follow the same `final` recipe. The black coffee's `addExtras()` does nothing, so its list ends after pouring.

### 3. Several interfaces: [`Ex3MultipleInterfaces.java`](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex3MultipleInterfaces.java)

```text
-- swimmers --
Donald paddles
fish wiggles its tail
-- flyers --
Donald flaps low over the pond
plane cruises at 12000 m
max altitude: 12000 m
duck is a Swimmer: true, a Flyer: true, a Bird: true
[Donald, Daisy] is an ArrayList
```

The same duck object sits in a swimmer array and a flyer array. `Ex3Plane` uses the inherited constant `MAX_ALTITUDE_M` without a prefix, and the last line is the `List`/`ArrayList` preview.

### 4. `default`, `static` and `private` methods: [`Ex4DefaultMethods.java`](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex4DefaultMethods.java)

```text
[ Hello, Ada! ]
[ Bonjour, Ada! ]
Ahoy, Ada, ye landlubber!
[ Dear Ada ]
Dear guest
```

English and French inherit the default `greet()`, which frames the text through the private helper. The pirate overrides it, so its line has no frame.

### 5. The diamond conflict: [`Ex5DiamondDefaults.java`](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex5DiamondDefaults.java)

```text
frog:  walks, then swims
as Ex5Walker:  walks, then swims
as Ex5Swimmer: walks, then swims
duck:  swims
robot: rolls on wheels
```

The frog combines both defaults with `X.super.move()`, and its override runs whichever interface type the variable has. The duck picks one default; the robot's superclass method beats the interface default.

### 6. A functional interface: [`Ex6FunctionalInterface.java`](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex6FunctionalInterface.java)

```text
even:  4
big:   3
small: 3
15 passes, 7 fails
anonymous class name: Ex6FunctionalInterface$1
```

The same `count` method works with a named class, an anonymous class and a one-line lambda preview. javac names the anonymous class `Ex6FunctionalInterface$1`, after the class it appears in.

### 7. A sealed interface: [`Ex7Sealed.java`](../../code/part-1-core-java/10-interfaces-and-abstract-classes/Ex7Sealed.java)

```text
Ex7Card 50.00 (card 1234-5678)         fee  50 cents
Ex7Cash 20.00                          fee   0 cents
Ex7Voucher 15.00                       fee  25 cents
Ex7GiftVoucher 10.00 "Happy birthday"  fee  25 cents
```

Only the three permitted classes implement `Ex7Payment`, so `fee` can treat "not a card, not cash" as a voucher. `Ex7GiftVoucher` is allowed because `Ex7Voucher` is `non-sealed`; the card calls the interface's default with `Ex7Payment.super.describe()`.

## Recap

- An **abstract method** has no body; a class with one must be **abstract**, and an abstract class can't be created with `new`.
- Abstract classes can still have fields, constructors (called via `super(...)`), and normal methods.
- A concrete subclass must implement every inherited abstract method, or javac reports "is not abstract and does not override abstract method".
- The **template method** pattern: a `final` method in the abstract class fixes the steps; subclasses fill in abstract steps and optional hooks.
- An **interface** is a "can-do" contract. A class `extends` one class but can `implement` many interfaces.
- Interface methods are implicitly `public abstract` (implementations must be `public`); interface fields are `public static final` constants.
- `default` methods give implementers a body they may override; `static` methods are called as `Interface.method()`; `private` methods are internal helpers.
- Two unrelated defaults with the same signature are a compile error; the class overrides the method and may call `X.super.m()`. A superclass method beats an interface default.
- **Program to an interface**: declare variables and parameters with the interface type (`List<String> list = new ArrayList<>()`). Spring Boot relies on this heavily.
- Interface for abilities and contracts; abstract class for related classes that share state and code; often both.
- A **functional interface** has one abstract method (`@FunctionalInterface` checks it). Anonymous classes implement one inline; lambdas are lesson 15.
- `sealed ... permits` limits who may implement or extend a type; each permitted type is `final`, `sealed` or `non-sealed`. Records and pattern-matching `switch` use this in lesson 11.

---

<!-- nav -->
[← 09 — Inheritance & polymorphism](09-inheritance-and-polymorphism.md) · [📋 Roadmap](../ROADMAP.md) · [11 — Records & enums →](11-records-and-enums.md)
<!-- /nav -->
