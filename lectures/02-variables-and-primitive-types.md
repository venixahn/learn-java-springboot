# 02 — Variables & Primitive Types

> **Goal:** Store values in variables, know Java's 8 primitive types, and avoid the classic traps (overflow, integer division, lossy casts).

## What is a variable?

A **variable** is a named box that holds a value. In Java, every box has a **fixed type**, and the compiler checks it. This is called **static typing**.

```java
int age = 30;
//│   │    └── value (initializer)
//│   └─────── name
//└─────────── type
```

You can declare a variable first and assign it later:

```java
int score;        // declare
score = 100;      // assign
score = score + 5; // re-assign (now 105)
```

But you **can't read a local variable before giving it a value**. The compiler stops you:

```text
error: variable x might not have been initialized
```

```mermaid
flowchart LR
    A["Declare<br/><code>int score;</code>"] --> B["Assign<br/><code>score = 100;</code>"]
    B --> C["Use<br/><code>println(score)</code>"]
    B --> D["Re-assign<br/><code>score = 105;</code>"]
    D --> C
```

The type never changes. Once `score` is an `int`, it can only ever hold `int` values.

---

## The 8 primitive types

**Primitives** are the simplest building blocks. They hold a raw value directly, with no object around it.

| Type | Size | Range / values | Example literal |
|---|---|---|---|
| `byte` | 8 bit | -128 … 127 | `(byte) 10` |
| `short` | 16 bit | -32,768 … 32,767 | `(short) 1000` |
| **`int`** | 32 bit | about ±2.1 billion | `42`, `1_000_000` |
| `long` | 64 bit | about ±9.2 quintillion | `3_000_000_000L` |
| `float` | 32 bit | about 7 decimal digits of precision | `3.14f` |
| **`double`** | 64 bit | about 15–16 decimal digits of precision | `3.14`, `1e9` |
| **`boolean`** | — | `true` / `false` | `true` |
| `char` | 16 bit | one UTF-16 character | `'A'`, `'\n'` |

```mermaid
flowchart TB
    P["8 primitive types"] --> N["Numbers"]
    P --> B["boolean"]
    P --> C["char<br/>(a single character, stored as a number)"]
    N --> I["Whole numbers<br/>byte · short · <b>int</b> · long"]
    N --> F["Decimals<br/>float · <b>double</b>"]
```

**Rule of thumb:** use `int` for whole numbers, `double` for decimals, and `boolean` for yes/no. Use `long` when values can exceed about 2 billion (IDs, timestamps, file sizes). You'll rarely need `byte`, `short` or `float`.

### Literal tricks

```java
int million   = 1_000_000;      // underscores for readability
long big      = 3_000_000_000L; // L suffix: too big for an int
float pi      = 3.14f;          // f suffix: decimal literals are double by default
int hex       = 0xFF;           // 255
int binary    = 0b1010;         // 10
char letter   = 'A';            // single quotes = char
String text   = "A";            // double quotes = String (NOT a primitive!)
```

---

## `String` is not a primitive

`String` starts with a capital letter because it's a **class**. Its variables hold a **reference** to an object, not the text itself.

```java
int n = 42;
String s = "hello";
```

```mermaid
flowchart LR
    subgraph Stack["Stack (local variables)"]
        n["n = 42"]
        s["s = ➜ (reference)"]
    end
    subgraph Heap["Heap (objects)"]
        obj["String object<br/>&quot;hello&quot;"]
    end
    s --> obj
```

- **Primitive variable:** the box contains the value itself.
- **Reference variable:** the box contains an *address* that points to an object.

This difference matters a lot later (objects, `null`, `==` vs `.equals()`). For now, just remember: **lowercase type = primitive, capitalized type = class.**

---

## `var`: let the compiler infer the type

```java
var count = 10;      // int
var total = 10L;     // long
var price = 9.99;    // double
var name  = "Venix"; // String
```

`var` does **not** make Java dynamically typed. The type is decided once at compile time and stays fixed:

```java
var count = 10;
count = "ten";  // ❌ error: incompatible types: String cannot be converted to int
```

`var` only works for local variables that have an initializer. Use it when the type is obvious from the right-hand side.

---

## `final`: constants

```java
final int MAX_USERS = 100;
MAX_USERS = 200;  // ❌ error: cannot assign a value to final variable MAX_USERS
```

`final` means "assign once". You'll see `final` a lot in Spring Boot code. Making things immutable keeps code predictable.

### Naming conventions

| Kind | Style | Example |
|---|---|---|
| Variables | `camelCase` | `userCount`, `isActive` |
| Constants | `UPPER_SNAKE_CASE` | `MAX_USERS` |
| Classes | `PascalCase` | `String`, `Main` |

---

## Type conversion

### Widening: automatic and safe

A smaller type fits into a bigger one, so Java converts it for you:

```mermaid
flowchart LR
    byte --> short --> int --> long --> float --> double
    char --> int
```

```java
int i = 100;
long l = i;     // ✅ int → long, automatic
double d = l;   // ✅ long → double, automatic
```

### Narrowing: you must cast explicitly

Going the other way can lose information, so Java makes you say so with a **cast** `(type)`:

```java
int i = 3.5;          // ❌ error: possible lossy conversion from double to int
int i = (int) 3.99;   // ✅ 3. The decimal part is chopped off, NOT rounded
byte b = (byte) 200;  // ✅ compiles, but gives -56 (the value wraps around!)
```

### Characters are numbers

```java
System.out.println((int) 'A');  // 65
System.out.println((char) 66);  // B
char c = 'A';
c++;
System.out.println(c);          // B
```

---

## ⚠️ Three classic traps

### 1. Integer overflow: silent wrap-around

```java
int big = Integer.MAX_VALUE;   // 2147483647
System.out.println(big + 1);   // -2147483648 😱 no error, no warning
```

```mermaid
flowchart LR
    A["2,147,483,646"] -->|+1| B["2,147,483,647<br/>(MAX_VALUE)"]
    B -->|+1| C["-2,147,483,648<br/>(MIN_VALUE)"]
    C -.->|wraps around like an odometer| A
```

Fix: use `long`, or `Math.addExact(a, b)`, which throws an error on overflow instead of silently going wrong.

### 2. Integer division throws away the remainder

```java
System.out.println(7 / 2);       // 3   (int / int → int)
System.out.println(7 / 2.0);     // 3.5 (if either side is double → double)
System.out.println(10 / 3 * 3);  // 9, not 10!
```

### 3. Floating-point numbers are not exact

```java
System.out.println(0.1 + 0.2);   // 0.30000000000000004
```

`double` stores numbers in binary, and `0.1` can't be represented exactly in binary (just like 1/3 can't be written exactly in decimal). **Never use `double` for money.** Use `long` cents or `BigDecimal` (covered later).

### Bonus: arithmetic promotes to `int`

```java
byte a = 1, b = 2;
byte c = a + b;   // ❌ error: possible lossy conversion from int to byte
int  c = a + b;   // ✅ byte + byte gives an int
```

---

## Wrapper classes (sneak peek)

Every primitive has a matching class:

| Primitive | Wrapper class |
|---|---|
| `int` | `Integer` |
| `long` | `Long` |
| `double` | `Double` |
| `boolean` | `Boolean` |
| `char` | `Character` |
| … | … |

They contain useful constants and methods:

```java
Integer.MAX_VALUE          // 2147483647
Long.MAX_VALUE             // 9223372036854775807
Integer.parseInt("123")    // String → int
Double.parseDouble("3.5")  // String → double
```

You'll also need wrappers for collections (`List<Integer>`, not `List<int>`). More on that in lesson 13.

---

## Full example

```java
public class Variables {
    public static void main(String[] args) {
        final double TAX_RATE = 0.08;

        String item = "Keyboard";
        int quantity = 3;
        long priceInCents = 4_999;          // $49.99, money stored as cents
        boolean inStock = true;
        char grade = 'A';

        long subtotal = priceInCents * quantity;
        long tax = Math.round(subtotal * TAX_RATE);
        long total = subtotal + tax;

        System.out.println("Item:     " + item + " (grade " + grade + ")");
        System.out.println("In stock: " + inStock);
        System.out.println("Subtotal: " + subtotal / 100 + "." + subtotal % 100);
        System.out.println("Total:    " + total / 100.0);
    }
}
```

```text
Item:     Keyboard (grade A)
In stock: true
Subtotal: 149.97
Total:    161.97
```

(`%` is the remainder operator: `14997 % 100` is `97`. More operators next lesson.)

---

## Try it yourself

Create `src/Variables.java` and experiment:

1. Declare one variable of each of the 8 primitive types and print them all.
2. Print `Long.MAX_VALUE + 1`. What do you expect? What do you get?
3. Compute the average of `5`, `6` and `8` and get `6.333…`, not `6`. (Hint: integer division trap.)
4. Try `int x = 10L;`, read the compiler error, then fix it with a cast.
5. Use `var` for three variables, then try to assign a value of a different type to one of them.
6. Print `(int) '가'` or any non-English character. Characters are just numbers!

Compile and run:

```bash
javac -d out src/Variables.java && java -cp out Variables
```

## Recap

- Variables have a **fixed type** that the compiler checks (static typing).
- There are **8 primitives**. Day-to-day you'll mostly use `int`, `long`, `double`, `boolean` and `char`.
- `String` is a **class**: its variable holds a reference, not the value itself.
- `var` infers the type at compile time; `final` makes a variable assign-once.
- Widening conversions are automatic; narrowing needs a **cast** and may lose data.
- Watch out for **overflow**, **integer division**, and **floating-point imprecision**.
