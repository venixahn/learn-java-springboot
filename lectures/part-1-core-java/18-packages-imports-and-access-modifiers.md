# 18 — Packages, imports & access modifiers

<!-- nav -->
[← 17 — `Optional` & null handling](17-optional-and-null-handling.md) · [📋 Roadmap](../ROADMAP.md) · [19 — Annotations (built-in, custom, retention) →](19-annotations.md)
<!-- /nav -->

> **Goal:** Put classes into packages, compile and run them with `-d out` and a fully qualified name, read and write every kind of `import`, and choose between `public`, `protected`, package-private and `private` on purpose.

## Why packages?

Every class so far lived in one flat folder. That stops working quickly: two libraries both want a class called `Date`, a project with 500 classes needs some structure, and a helper class should be usable by its neighbours but not by the whole world. A **package** solves all three:

- **Namespace.** `java.util.Date` and `java.sql.Date` are two different classes with the same simple name. The package is part of the name.
- **Organization.** Related classes sit together, in packages like `com.example.shop.model` and `com.example.shop.cart`.
- **Access control.** A class or member without `public` is visible only inside its own package (details below).

A class declares its package in the **first statement** of the file (only comments may come before it):

```java
package com.example.shop.model;

public class Product { ... }
```

The **fully qualified class name** (FQCN) is the package plus the simple name: `com.example.shop.model.Product`. That's what the JVM actually uses. `Product` is only a short form that the compiler expands for you.

### Naming

Package names are all **lowercase**, dot-separated, and by convention start with a domain name you own, reversed: a company at `example.com` uses `com.example...`, so its packages can't collide with anyone else's. `java.*` and `javax.*` belong to the JDK. The parts after the domain are up to you, usually a project and then a feature or layer: `com.example.shop.cart`.

### Directory = package

Each part of the package name is one folder. The source file of `com.example.shop.model.Product` is `src/com/example/shop/model/Product.java`, and its compiled class is `out/com/example/shop/model/Product.class`:

```mermaid
flowchart LR
    subgraph Folders["folders under src/ (and out/)"]
        F1["com/example/shop/"] --> F2["com/example/shop/model/"]
        F1 --> F3["com/example/shop/cart/"]
    end
    subgraph Packages["packages"]
        P1["com.example.shop"]
        P2["com.example.shop.model"]
        P3["com.example.shop.cart"]
    end
    subgraph Names["fully qualified class names"]
        N1["com.example.shop.Main"]
        N2["com.example.shop.model.Product"]
        N3["com.example.shop.cart.Cart"]
    end
    F1 --- P1 --- N1
    F2 --- P2 --- N2
    F3 --- P3 --- N3
```

For the **compiled** classes the rule is strict: the JVM looks for `com.example.shop.model.Product` in `com/example/shop/model/Product.class` and nowhere else. For **sources**, `javac` doesn't check the folder when you list the files yourself, but every tool and IDE expects the same layout, so always keep it.

Despite the folder nesting, **packages are not nested for Java**. `com.example.shop.model` is a "subpackage" only by name; it gets no special access to `com.example.shop`, and the other way round. Classes in one still need an `import` to use classes in the other ([Exercise 1](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex1/Ex1PackageNames.java)).

---

## Compiling and running with packages

This lesson's code folder has a source tree instead of a flat folder:

```text
code/part-1-core-java/18-packages-imports-and-access-modifiers/
└── src/
    ├── Ex6DefaultPackage.java
    └── com/example/
        ├── shop/        Main.java
        │   ├── model/   Product.java, Money.java, PriceRules.java
        │   └── cart/    Cart.java, CartLine.java
        └── ex1/ ... ex6/   the exercises
```

From inside that folder, two commands build and run it:

```bash
javac -d out $(find src -name "*.java")
java -cp out com.example.shop.Main
```

| Part | Meaning |
|---|---|
| `$(find src -name "*.java")` | the shell replaces this with the list of every `.java` file under `src/` |
| `-d out` | put the `.class` files under `out/`, **creating one folder per package part** |
| `-cp out` | the classpath: the JVM searches for classes starting at `out/` |
| `com.example.shop.Main` | the class to start, by its **fully qualified** name |

The result shows the packages turned into folders (`find out -name "*.class" | sort`):

```text
out/Ex6DefaultPackage.class
out/com/example/ex1/Ex1PackageNames.class
out/com/example/ex1/util/Ex1Greeter.class
out/com/example/ex2/Ex2Imports.class
out/com/example/ex3/app/Ex3PackagePrivate.class
out/com/example/ex3/app/Ex3SubCounter.class
out/com/example/ex3/lib/Ex3Counter.class
out/com/example/ex3/lib/Ex3CounterHelper.class
out/com/example/ex4/app/Ex4ProtectedAccess.class
out/com/example/ex4/app/Ex4SavingsAccount.class
out/com/example/ex4/base/Ex4Account.class
out/com/example/ex4/base/Ex4Auditor.class
out/com/example/ex5/Ex5Helper.class
out/com/example/ex5/Ex5TopLevelRules$Ex5Nested.class
out/com/example/ex5/Ex5TopLevelRules.class
out/com/example/ex6/Ex6NamedTool.class
out/com/example/shop/Main.class
out/com/example/shop/cart/Cart.class
out/com/example/shop/cart/CartLine.class
out/com/example/shop/model/Money.class
out/com/example/shop/model/PriceRules.class
out/com/example/shop/model/Product.class
```

Every class gets its own file, even package-private ones like `CartLine` and nested ones like `Ex5Nested` (`Outer$Nested.class`). Without `-d`, `javac` writes each `.class` file next to its source, which mixes sources and output and is easy to run from the wrong place.

How the JVM turns the name on the command line into a file:

```mermaid
sequenceDiagram
    participant You
    participant JVM
    participant Loader as Class loader
    You->>JVM: java -cp out com.example.shop.Main
    JVM->>Loader: load "com.example.shop.Main"
    Loader->>Loader: dots become folders:<br/>com/example/shop/Main.class
    Loader->>Loader: look for it under each classpath entry:<br/>out/com/example/shop/Main.class
    Loader->>Loader: check: does the file declare<br/>exactly that name?
    Loader-->>JVM: class loaded
    JVM->>JVM: run main(String[])
```

### Getting it wrong

The three classic mistakes, all run from the code folder (the last one from inside `out/com/example/shop/`):

```text
$ java -cp out Main
Error: Could not find or load main class Main
Caused by: java.lang.ClassNotFoundException: Main

$ java com.example.shop.Main
Error: Could not find or load main class com.example.shop.Main
Caused by: java.lang.ClassNotFoundException: com.example.shop.Main

$ cd out/com/example/shop
$ java Main
Error: Could not find or load main class Main
Caused by: java.lang.NoClassDefFoundError: Main (wrong name: com/example/shop/Main)
```

1. **Simple name instead of FQCN.** There is no `out/Main.class`; the class is called `com.example.shop.Main`.
2. **No `-cp out`.** Without `-cp` (and without a `CLASSPATH` variable), the classpath is the current directory, which has `src/` and `out/` but no `com/` folder.
3. **Running from inside the package folder.** Here the loader *does* find `Main.class` in the current directory, opens it, and sees that the class inside calls itself `com/example/shop/Main` (the JVM's internal spelling with slashes). The name doesn't match the request, so it fails with `wrong name`. The classpath must point at the **root** of the package tree, never into it.

`java -cp out com.example.shop.Main.class` fails as well (`ClassNotFoundException: com.example.shop.Main.class`): the argument is a class name, not a file name, as in lesson 01.

---

## The default (unnamed) package

A file without a `package` line belongs to the **unnamed package**. Lessons 01–17 used it, which kept the commands short: `java -cp out WordStatsDemo`. [Exercise 6](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/Ex6DefaultPackage.java) shows its empty package name, `Ex6DefaultPackage in package ""`.

Real projects avoid it, for three reasons:

- **Classes in it can't be imported** by any class in a named package. There is no name to write: `import Ex6DefaultPackage;` gives `error: '.' expected`, and using the class without an import gives `cannot find symbol`. The other direction works, so the unnamed package can only sit "on top" of everything.
- **No namespace.** Every project's `Main` and `Utils` would collide.
- **No structure** for access control: everything is in one package, so package-private hides nothing.

The JLS itself describes unnamed packages as a convenience for small or temporary programs. Everything from here on, including Maven projects (lesson 27) and Spring Boot (lesson 32+), uses named packages.

---

## Imports

An `import` lets you write a class's simple name instead of its FQCN. It goes after the `package` line and before the class. Without any import, the FQCN always works: `java.time.LocalDate date = java.time.LocalDate.of(2026, 12, 8);` compiles on its own.

| Form | Example | Brings in |
|---|---|---|
| single-type | `import java.util.List;` | one class or interface |
| on-demand | `import java.util.*;` | every public type of **one** package, as needed |
| static single | `import static java.lang.Math.sqrt;` | one static member |
| static on-demand | `import static java.lang.Math.*;` | every static member of one class |
| (automatic) | none | all of `java.lang`: `String`, `Math`, `System`, `Integer`, ... |
| (automatic) | none | all types in the class's **own** package |

Three things to know about them:

- **`*` is not recursive.** `import java.util.*;` brings in `java.util.List` but not `java.util.function.Function`: that's a different package, which only *looks* nested. Without its own import, `Function` gives `error: cannot find symbol` ([Exercise 2](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex2/Ex2Imports.java)).
- **Static imports** drop the class name for static members: after `import static java.lang.Math.*;` you write `sqrt(16)`, `max(3, 7)` and `PI`. Handy for constants and math-heavy code. Used everywhere, they make it hard to tell where a method comes from.
- **On-demand imports are not slower** and don't make the program bigger. Many style guides still prefer single-type imports because the reader sees exactly which classes a file uses, and IDEs write them for you.

### Imports are compile-time only

An import is a hint for the compiler and nothing more. The compiler writes the **full** name into the bytecode, so the `.class` file has no imports at all. `javap -c` on `Ex2Imports` (shortened):

```text
 0: new           #9      // class java/util/ArrayList
73: invokestatic  #74     // Method java/lang/Math.sqrt:(D)D
90: new           #85     // class java/util/Date
```

`sqrt(16)` from the static import became a call to `java/lang/Math.sqrt`, and the `Date` that `java.util.*` resolved became `java/util/Date`. Importing a package loads nothing; classes are still loaded only when the program first uses them (lesson 25).

### Name clashes

`java.util` and `java.sql` both have a class called `Date`. With both on-demand imports, the simple name is ambiguous:

```java
import java.util.*;
import java.sql.*;
...
Date utilDate = new Date(0);
```

```text
src/com/example/ex2/Ex2Imports.java:44: error: reference to Date is ambiguous
        Date utilDate = new Date(0);                       // java.util.Date
        ^
  both class java.sql.Date in java.sql and class java.util.Date in java.util match
```

The compiler doesn't guess. There are two fixes: a single-type `import java.util.Date;` (it wins over any `*` import), or the **FQCN** for one of the two. `Ex2Imports` does the second: it imports only `java.util.*` and writes `java.sql.Date sqlDate = java.sql.Date.valueOf("2026-12-08");` in full. The same happens with `java.util.List` and `java.awt.List`. How the compiler resolves a simple name, in order:

```mermaid
flowchart TB
    S["simple name, e.g. Date"] --> A{"declared in this file,<br/>or a single-type import?"}
    A -- "yes" --> W1["use that class"]
    A -- "no" --> B{"a class in the<br/>same package?"}
    B -- "yes" --> W2["use that class"]
    B -- "no" --> C{"how many on-demand<br/>imports match?<br/>(java.lang counts as one)"}
    C -- "exactly one" --> W3["use that class"]
    C -- "none" --> E1["error: cannot find symbol"]
    C -- "two or more" --> E2["error: reference to Date is ambiguous"]
```

The order explains why a single-type import fixes a clash, and why your own class called `String` in your own package would quietly shadow `java.lang.String` (don't do that).

---

## Access modifiers in full

Lesson 08 introduced `public` and `private`, and lesson 09 `protected`, briefly. With packages, all four levels finally differ:

| Modifier | Same class | Same package | Subclass in another package | Any other class |
|---|---|---|---|---|
| `public` | yes | yes | yes | yes |
| `protected` | yes | yes | yes (through its own type) | no |
| *(none)*: **package-private** | yes | yes | no | no |
| `private` | yes | no | no | no |

Each level includes everything the one below allows:

```mermaid
flowchart TB
    subgraph PUB["public: everyone"]
        subgraph PROT["protected: + subclasses in other packages"]
            subgraph PKG["package-private: + the same package"]
                subgraph PRIV["private"]
                    C["the class itself"]
                end
            end
        end
    end
```

### Package-private: the level without a keyword

Leaving out the modifier doesn't mean "public" or "private". It means **this package only**. Lessons 01–17 used it all the time (`static void helper()`, lesson 13's `class Ex3PlainCard`) without noticing, because everything was in one package. [Exercise 3](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex3/app/Ex3PackagePrivate.java) has a public class `Ex3Counter` with a package-private field `int count`, and a package-private helper class, both in `com.example.ex3.lib`. Inside `lib` they work together freely. From `com.example.ex3.app`:

```text
src/com/example/ex3/app/Ex3PackagePrivate.java:40: error: count is not public in Ex3Counter; cannot be accessed from outside package
        c.count = 99;
         ^
```

A package-private **class** can't even be imported from outside: `error: Ex3CounterHelper is not public in com.example.ex3.lib; cannot be accessed from outside package`, reported at the `import` line (plus the same error again where the class is used). And unlike `protected`, package-private gives a **subclass** in another package nothing: `Ex3SubCounter extends Ex3Counter` gets the same `count is not public` error and must use the public `increment()`.

### `protected` from another package

`protected` adds subclasses to package access. The subtle part: a subclass in **another** package may use the protected members only on objects of **its own type** (usually `this`), not on any object of the parent type. [Exercise 4](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex4/app/Ex4ProtectedAccess.java) has `Ex4Account` (with `protected long balanceCents`) in `com.example.ex4.base`, and the subclass `Ex4SavingsAccount` in `com.example.ex4.app`:

```java
public void addInterest(int percent) {
    long interest = balanceCents * percent / 100; // this.balanceCents: OK
    balanceCents += interest;
    log("added " + interest + " cents interest");  // protected method: OK
}

public void takeOver(Ex4SavingsAccount other) {
    balanceCents += other.balanceCents;          // other is a SavingsAccount: OK
    other.balanceCents = 0;
}
```

If the parameter were `Ex4Account other`, the same line would fail with `error: balanceCents has protected access in Ex4Account`. An `Ex4Account` might be some other subclass, and `Ex4SavingsAccount` has no business reading another family's protected state:

```mermaid
flowchart LR
    subgraph Base["package com.example.ex4.base"]
        A["Ex4Account<br/>protected balanceCents"]
        AU["Ex4Auditor<br/>(same package)"]
    end
    subgraph App["package com.example.ex4.app"]
        S["Ex4SavingsAccount<br/>extends Ex4Account"]
        M["Ex4ProtectedAccess<br/>(not a subclass)"]
    end
    AU -- "any Ex4Account: OK" --> A
    S -- "this, or another Ex4SavingsAccount: OK" --> A
    S -. "through an Ex4Account reference: error" .-> A
    M -. "any access: error" .-> A
```

`Ex4Auditor` reads `account.balanceCents` without being a subclass, because `protected` includes the package. And `Ex4ProtectedAccess`, a non-subclass in another package, gets `has protected access` for the field, for the protected method `log(String)`, and for the protected constructor: `new Ex4Account(100)` fails with `error: Ex4Account(long) has protected access in Ex4Account`, while `super(balanceCents)` in the subclass is fine.

### Top-level classes: `public` or nothing

The four levels apply to **members** (fields, methods, constructors, nested classes). A **top-level** class, one not nested in another class, has only two options ([Exercise 5](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex5/Ex5TopLevelRules.java)):

- `public class X`: usable from any package. It must be in a file named `X.java`.
- `class X`: package-private. Any file in the package may hold it, and one file may hold several.

```text
src/com/example/ex5/Ex5TopLevelRules.java:32: error: modifier private not allowed here
private class Ex5Secret { }
        ^

src/com/example/ex5/Ex5TopLevelRules.java:32: error: class Ex5Helper is public, should be declared in a file named Ex5Helper.java
public class Ex5Helper {
       ^
```

So a file holds at most one public top-level class. `protected` on a top-level class gives `modifier protected not allowed here`. A **nested** class is a member, so `private static class Ex5Nested` inside `Ex5TopLevelRules` is fine. Interface methods are still implicitly `public` (lesson 10).

Lesson 09's rule that an override can't be **less visible** than the method it overrides follows the same order as the table: `private` < package-private < `protected` < `public`. `Object.toString()` is `public`, so `Ex5Helper`'s override must be too. Without `public` it would be package-private:

```text
src/com/example/ex5/Ex5TopLevelRules.java:38: error: toString() in Ex5Helper cannot override toString() in Object
    String toString() {          // Object.toString() is public, so this must be too
           ^
  attempting to assign weaker access privileges; was public
```

Making an override *more* visible (a `protected` method overridden as `public`) is allowed.

---

## Choosing access

**Use the smallest access that works.** Start with `private` for fields and package-private for helpers, and open up only when another package really needs something. Every `public` member is a promise: other code may depend on it, so changing it later breaks them. Something that was never visible can be changed freely.

| Typical member | Usual access |
|---|---|
| fields | `private` (constants: `public static final` is common) |
| the class's real API: constructors, methods others call | `public` |
| helpers used by a few classes of the same package | package-private |
| hooks meant for subclasses | `protected`, sparingly |

How to cut packages: **package-by-layer** groups classes by technical role (`controller`, `service`, `repository`), and **package-by-feature** groups them by business area (`cart`, `catalog`, `payment`). Package-by-feature lets package-private hide a whole feature's internals, while package-by-layer forces almost everything to be `public`. Spring Boot projects (lesson 32+) are always split into packages, and lesson 36 shows the layered style. Maven (lesson 27) puts the source tree under `src/main/java/` instead of `src/`, with the same `com/example/...` folders below it.

### Beyond packages: modules

Since Java 9, the JDK itself is split into **modules** (`java.base`, `java.sql`, `java.desktop`, ...), and a project can be too. A module is a group of packages with a `module-info.java` file that lists which packages it **exports** and which modules it **requires**. A `public` class in a package that isn't exported is invisible to other modules, which adds a boundary above packages. Most applications, including the Spring Boot apps later in this course, run on the classpath without a `module-info.java`; you'll mostly meet modules as names in error messages and stack traces, like the `java.base/` prefix in lesson 12's traces.

---

## Full example

### [`com.example.shop.Main`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/shop/Main.java)

A tiny shop split into three packages. Arrows mean "uses". The `public` classes form each package's API; the package-private ones are implementation details:

```mermaid
flowchart LR
    subgraph Shop["com.example.shop"]
        M["Main"]
    end
    subgraph Cart["com.example.shop.cart"]
        C["Cart (public)"]
        CL["CartLine (package-private)"]
    end
    subgraph Model["com.example.shop.model"]
        P["Product (public)"]
        MO["Money (public)"]
        PR["PriceRules (package-private)"]
    end
    M --> C
    M --> P
    M -- "import static" --> MO
    C --> CL
    C --> MO
    CL --> P
    P --> PR
    P --> MO
```

- [`Product`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/shop/model/Product.java) has `private` fields and `public` getters, and checks its price with the package-private [`PriceRules`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/shop/model/PriceRules.java).
- [`Cart`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/shop/cart/Cart.java) is the public face of its package; it stores package-private [`CartLine`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/shop/cart/CartLine.java) records that nobody outside ever sees.
- `Main` imports `Cart` and `Product` and statically imports `Money.format`. Adding `import com.example.shop.cart.CartLine;` gives `error: CartLine is not public in com.example.shop.cart; cannot be accessed from outside package` (the full text is in `Main.java`).

```java
package com.example.shop;

import static com.example.shop.model.Money.format;

import com.example.shop.cart.Cart;
import com.example.shop.model.Product;
```

```text
running com.example.shop.Main
Product is com.example.shop.model.Product
pen @ 2.50 EUR, notebook @ 11.99 EUR
pen        x3  7.50 EUR
notebook   x2  23.98 EUR
total:          31.48 EUR
statically imported format: 31.48 EUR
rejected: bad price: 5000000
```

`Class.getName()` returns the FQCN. The last line is `PriceRules` at work, reached only through `Product`'s public constructor. The receipt lines use `printf`, which formats with the default locale (lesson 03).

---

## Exercises

All code for this lesson is under [`code/part-1-core-java/18-packages-imports-and-access-modifiers/src/`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/), one package per exercise. Compile everything at once, then run each class by its fully qualified name:

```bash
cd code/part-1-core-java/18-packages-imports-and-access-modifiers
javac -d out $(find src -name "*.java")
java -cp out com.example.shop.Main
java -cp out com.example.ex1.Ex1PackageNames
java -cp out com.example.ex2.Ex2Imports
java -cp out com.example.ex3.app.Ex3PackagePrivate
java -cp out com.example.ex4.app.Ex4ProtectedAccess
java -cp out com.example.ex5.Ex5TopLevelRules
java -cp out Ex6DefaultPackage
```

### 1. Package names: [`Ex1PackageNames.java`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex1/Ex1PackageNames.java)

```text
simple name:  Ex1PackageNames
package:      com.example.ex1
full name:    com.example.ex1.Ex1PackageNames
greeter:      com.example.ex1.util.Ex1Greeter
Hello, packages!
String is     java.lang.String
Math is       java.lang.Math
FQCN, no import: 2026-12-08 is a java.time.LocalDate
```

The FQCN is package plus simple name. `Ex1Greeter` in the "subpackage" `com.example.ex1.util` still needs an import (without it: `cannot find symbol`), `java.lang` needs none, and an FQCN like `java.time.LocalDate` works with no import at all.

### 2. Imports and a name clash: [`Ex2Imports.java`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex2/Ex2Imports.java)

```text
java.util.*:     [Scala, Kotlin, Java]
Function import: 8
static import:   sqrt(16) = 4.0, max(3, 7) = 7, PI = 3.141592653589793
Date is          java.util.Date
java.sql.Date is java.sql.Date: 2026-12-08
```

`java.util.*` covers `List`, `ArrayList`, `Collections`, `Comparator` and `Date`, but `Function` needs its own import. The static import drops `Math.`, and `java.sql.Date` is written as an FQCN to avoid the `reference to Date is ambiguous` error shown in the file's header.

### 3. Package-private across packages: [`Ex3PackagePrivate.java`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex3/app/Ex3PackagePrivate.java)

```text
after 2 increments: 2
  (helper in com.example.ex3.lib set count directly)
after reset:        0
subclass bumped:    10
```

Inside `com.example.ex3.lib`, the helper class sets the package-private `count` directly. From `com.example.ex3.app`, only the public methods work, for the subclass too; the header has the three `not public ... cannot be accessed from outside package` errors.

### 4. `protected` across packages: [`Ex4ProtectedAccess.java`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex4/app/Ex4ProtectedAccess.java)

```text
  [Ex4SavingsAccount] added 500 cents interest
savings balance: 10500
after takeOver:  13000 and 0
auditor read balanceCents = 13000
```

The subclass [`Ex4SavingsAccount`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex4/app/Ex4SavingsAccount.java) uses the protected field and method on its own type, and the protected constructor through `super(...)`, and the same-package [`Ex4Auditor`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex4/base/Ex4Auditor.java) reads the field without being a subclass. The `has protected access` errors for a parent-typed reference and for a non-subclass are in the two files' headers.

### 5. Top-level class rules: [`Ex5TopLevelRules.java`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex5/Ex5TopLevelRules.java)

```text
Ex5TopLevelRules: public
Ex5Helper: (package-private)
Ex5Nested: private static
Ex5Helper.help() -> helping, an Ex5Helper
```

`java.lang.reflect.Modifier` prints the modifiers each class really has: one public top-level class per file, any number of package-private ones, and `private` only for the nested class. `private` or `public` in the wrong place, or an override without `public`, gives the errors shown above.

### 6. The unnamed package: [`Ex6DefaultPackage.java`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/Ex6DefaultPackage.java)

```text
Ex6DefaultPackage in package ""
com.example.ex6.Ex6NamedTool in package "com.example.ex6"
hello from the unnamed package
```

The class without a `package` line sits directly in `src/` and `out/`, has the package name `""`, and is run by its simple name. It can import [`Ex6NamedTool`](../../code/part-1-core-java/18-packages-imports-and-access-modifiers/src/com/example/ex6/Ex6NamedTool.java), but `Ex6NamedTool` can't refer to it at all (`'.' expected` / `cannot find symbol`).

## Recap

- A **package** is a namespace, an organizing unit and an access boundary. Declare it with `package com.example.x;` as the first statement; names are lowercase reverse domains.
- The FQCN is package plus simple name. Each package part is a folder: `com.example.shop.Main` is `com/example/shop/Main.class`. "Subpackages" are separate packages with no special access.
- Build with `javac -d out $(find src -name "*.java")`, run with `java -cp out com.example.shop.Main`. A simple name or a missing `-cp` gives `ClassNotFoundException`; running from inside the package folder gives `NoClassDefFoundError: Main (wrong name: com/example/shop/Main)`.
- The **unnamed package** (no `package` line) is for tiny programs; its classes can't be imported from named packages.
- Imports: single-type (`java.util.List`), on-demand (`java.util.*`, one package, not its subpackages), `import static` for static members; `java.lang` and your own package come automatically. Imports exist only at compile time.
- Two `*` imports with the same simple name give `reference to Date is ambiguous`; fix it with a single-type import or the FQCN.
- Access levels: `public` (everyone), `protected` (package + subclasses, which in another package only through their own type), package-private (no keyword: package only), `private` (class only).
- A top-level class is `public` (in a same-named file, at most one per file) or package-private; `private` and `protected` are only for members, including nested classes.
- Use the smallest access that works. Package-by-feature lets package-private hide internals. Modules (`module-info.java`) add a boundary above packages.

---

<!-- nav -->
[← 17 — `Optional` & null handling](17-optional-and-null-handling.md) · [📋 Roadmap](../ROADMAP.md) · [19 — Annotations (built-in, custom, retention) →](19-annotations.md)
<!-- /nav -->
