# 05 — Methods

<!-- nav -->
[← 04 — Control flow (`if`, `switch`, loops)](04-control-flow.md) · [📋 Roadmap](../ROADMAP.md) · [06 — Arrays →](06-arrays.md)
<!-- /nav -->

> **Goal:** Split a program into small, named, reusable pieces: declare and call `static` methods, pass arguments and return results, overload them, and understand how the call stack makes recursion work.

## Why methods?

Without methods, `main` grows into one long list of statements, and any logic needed twice gets copy-pasted. A **method** is a named block of code that you write once and **call** whenever you need it:

```java
static int rectangle(int width, int height) {
    return width * height;
}

System.out.println(rectangle(3, 4));   // 12   (called from main)
System.out.println(rectangle(5, 2));   // 10
```

Methods give you **reuse** (a fix happens in one place), **names** (`rectangle(3, 4)` says *what*, the body says *how*), and **smaller pieces** that can be checked on their own. You've been using methods since lesson 01: `main` is one, and `println`, `length()`, `Math.max` are methods written by someone else.

## Anatomy of a method

```java
public static int add(int a, int b) {
    return a + b;
}
```

| Part | Here | Meaning |
|---|---|---|
| Modifiers | `public static` | who can call it (`public`, lesson 18), and `static` (see below) |
| Return type | `int` | the type of the value it gives back, or `void` for nothing |
| Name | `add` | a verb in camelCase, like `add`, `printReport`, `isValid` |
| Parameters | `(int a, int b)` | input variables, each with a type; `()` if none |
| Body | `{ ... }` | the statements that run on each call |

The name plus the parameter types, `add(int, int)`, is the method's **signature**. The return type is not part of it.

**`static` for now.** Every method in this lesson is `static`, like `main`, which means it can be called without creating an object first. Objects arrive in lesson 07, and the full meaning of `static` in lesson 08. Leaving `static` off a `void greet()` and calling it from `main` fails with `error: non-static method greet() cannot be referenced from a static context`. The order of methods inside a class doesn't matter: `main` can call a method declared below it.

## Calling and returning

A call jumps into the method, runs its body, and comes back with the result. The call expression is then **replaced by the returned value**:

```java
int total = add(2, 3);           // add(2, 3) becomes 5
int more = add(total, 10) * 2;   // (15) * 2 -> 30
System.out.println(add(1, 1));   // 2: a call can be an argument
```

`return` does two things: it hands back a value **and** ends the method at once (code right after it would be unreachable, and javac rejects it with `error: unreachable statement`).

A method with a non-`void` return type must return a value on **every** path. If any path can reach the closing `}`, it fails:

```java
static int sign(int n) {
    if (n > 0) {
        return 1;
    } else if (n < 0) {
        return -1;
    }
}   // ❌ what if n is 0?
```

```text
MissingReturn.java:8: error: missing return statement
    }   // ❌ what if n is 0?
    ^
1 error
```

### `void` methods

A `void` method does something (like printing) and gives nothing back. It can still use a bare `return;` to stop early. Handling special cases first like this, called a **guard clause**, keeps the main logic un-nested (more in [Exercise 5](#5-early-return-ex5earlyreturnjava)):

```java
static void greet(String name) {
    if (name.isBlank()) {
        return;                         // nothing to greet: stop here
    }
    System.out.println("Hello, " + name + "!");
}
```

Since there is no value, a `void` call can't be stored: `String s = greet();` gives `error: incompatible types: void cannot be converted to String`.

## Parameters vs. arguments

- A **parameter** is the variable in the declaration: `width` and `height` in `rectangle(int width, int height)`.
- An **argument** is the actual value passed in a call: `3` and `4` in `rectangle(3, 4)`.

Arguments are matched to parameters **by position**, and they must match in number and (compatible) type:

```java
static int add(int a, int b) { return a + b; }

int r = add(1);        // ❌ too few
```

```text
WrongCount.java:6: error: method add in class WrongCount cannot be applied to given types;
        int r = add(1);
                ^
  required: int,int
  found:    int
  reason: actual and formal argument lists differ in length
1 error
```

A wrong type fails too (`add(1, "2")` gives `error: incompatible types: String cannot be converted to int`). An argument may be **widened** to fit (lesson 02), so `add('a', 1)` compiles (`'a'` is the `int` 97), but narrowing never happens automatically: `add(1.5, 2)` gives `error: incompatible types: possible lossy conversion from double to int`.

## Java is always pass-by-value

When you call a method, each parameter gets a **copy** of the argument's value. Assigning to the parameter changes the copy, never the caller's variable:

```java
static void addTen(int n)    { n = n + 10; }                // n is 15 here
static void shout(String s)  { s = s.toUpperCase() + "!"; } // s points to a new "HELLO!"

int score = 5;
String word = "hello";
addTen(score);
shout(word);
System.out.println(score + " " + word);   // 5 hello
```

With a `String`, the variable holds a **reference** (an arrow to the object, lesson 03), and the arrow is what gets copied. Pointing the parameter at a new string doesn't move the caller's arrow:

```mermaid
flowchart LR
    subgraph Stack["Stack"]
        W["word (main) = ➜"]
        P["s (shout) = ➜"]
    end
    subgraph Heap["Heap"]
        H1["#quot;hello#quot;"]
        H2["#quot;HELLO!#quot;<br/>(new object)"]
    end
    W --> H1
    P -. "before" .-> H1
    P -- "after s = ..." --> H2
```

(And since strings are immutable, the method can't change the `"hello"` object either.) The usual fix is to **return** the new value and let the caller store it: `word = shouted(word);`. See [Exercise 1](#1-pass-by-value-ex1passbyvaluejava).

Object references are always passed by value like this too. What happens when a method uses that copied reference to **modify** an object (rather than reassign the parameter) is a topic for lesson 07.

## Overloading

Several methods in one class can share a **name** if their **parameter lists differ** (in number, types, or order of types). This is **overloading**, and `println` is the classic example: there's a `println(int)`, a `println(String)`, a `println(double)`, and more.

```java
static int max(int a, int b)           { return a > b ? a : b; }
static double max(double a, double b)  { return a > b ? a : b; }
static int max(int a, int b, int c)    { return max(max(a, b), c); }

max(3, 9)       // 9    -> max(int, int)
max(2.5, 1.0)   // 2.5  -> max(double, double)
max(4, 8, 6)    // 8    -> max(int, int, int)
```

The return type alone can't tell overloads apart, because a call doesn't say which type it wants back. Adding `static double parse(String s)` next to `static int parse(String s)` gives `error: method parse(String) is already defined in class ReturnTypeOnly`.

### How the compiler picks one

The choice is made at **compile time**, from the argument types:

```mermaid
flowchart TB
    C["a call like show(x)"] --> P1{"Phase 1: an exact match,<br/>or one by widening?"}
    P1 -->|"yes"| MS["pick the most specific one<br/>(the closest widening)"]
    P1 -->|"no"| P2{"Phase 2: a match using<br/>wrapper types like Integer?"}
    P2 -->|"yes"| MS
    P2 -->|"no"| P3{"Phase 3: a varargs match?"}
    P3 -->|"yes"| MS
    P3 -->|"no"| ERR["compile error"]
```

With `show(int)`, `show(long)` and `show(double)` available:

| Call | Picks | Why |
|---|---|---|
| `show(5)` | `show(int)` | exact |
| `show(5L)` | `show(long)` | exact |
| `show(b)` with `byte b` | `show(int)` | of these, `byte` widens to `int`, `long` and `double`; `int` is closest |
| `show('A')` | `show(int)` | `char` widens to `int` (prints `65`) |
| `show(1.5f)` | `show(double)` | `float` only widens to `double` |

If two methods fit equally well, like `pair(int, long)` and `pair(long, int)` for the call `pair(1, 2)`, the call is **ambiguous** and doesn't compile (`error: reference to pair is ambiguous`, shown in full in [Exercise 2](#2-which-overload-ex2overloadpickerjava)). Overload only when the methods really do the same job for different inputs; otherwise, give them different names.

## Varargs: any number of arguments

A parameter written `Type... name` accepts **zero or more** arguments of that type:

```java
static int sum(int... nums) {
    int total = 0;
    for (int n : nums) {        // for-each over the values (arrays: lesson 06)
        total += n;
    }
    return total;
}

sum()            // 0
sum(4)           // 4
sum(1, 2, 3, 4)  // 10
```

Inside the method, `nums` is an **array** (lesson 06), and `nums.length` tells how many values came in. `String.format`, `formatted` and `printf` are varargs methods, which is why they accept any number of values.

A method can have only **one** varargs parameter, and it must be the **last** one: `join(String separator, String... parts)` is fine, `sum(int... nums, int bonus)` is a compile error (see [Exercise 3](#3-varargs-ex3varargsjava)). In overload resolution varargs is the **last resort** (phase 3 above), so `show(5)` prefers `show(int)` over `show(int...)`.

## Local variables and scope

Parameters and variables declared inside a method are **local**: they exist only while that method call runs, and only inside the block `{ }` that declares them.

```java
public class OutOfScope {
    public static void main(String[] args) {
        int count = 3;                         // visible in all of main
        for (int i = 0; i < count; i++) {      // i: only inside the loop
            int doubled = i * 2;               // doubled: only inside the loop body
        }
        System.out.println(doubled);           // ❌ out of scope
    }
}
```

```text
OutOfScope.java:7: error: cannot find symbol
        System.out.println(doubled);           // ❌ out of scope
                           ^
  symbol:   variable doubled
  location: class OutOfScope
1 error
```

An inner block also can't redeclare a name that's still in scope (`error: variable count is already defined in method main(String[])`).

But **different methods** can use the same names freely: a `count` in `main` and a `count` in another method are two unrelated variables. A method can't see another method's locals: apart from class fields (lesson 08), anything it needs must come in as a parameter.

## The call stack

Each call gets its own **stack frame**: a small block of memory holding that call's parameters and local variables. Calling a method **pushes** a frame on top of the stack; returning **pops** it. Only the top frame is running.

Take `main` calling `average(90, 80)`, which calls `sum(90, 80)`:

```mermaid
sequenceDiagram
    participant main
    participant average
    participant sum
    main->>average: average(90, 80)
    average->>sum: sum(90, 80)
    Note over sum: total = 170
    sum-->>average: 170
    Note over average: 170 / 2.0
    average-->>main: 85.0
```

While `sum` runs, the stack looks like this:

```mermaid
flowchart TB
    subgraph Stack["Call stack (top is running)"]
        F3["sum<br/>nums = 90, 80<br/>total = 170"]
        F2["average<br/>nums = 90, 80"]
        F1["main<br/>args"]
    end
    F3 --- F2 --- F1
```

When `sum` returns, its frame (and its `total`) is gone, and `average` continues where it left off. This is why locals of one call can't leak into another, and why each call to the same method gets **fresh** variables.

## Recursion

A **recursive** method calls itself on a smaller version of the problem. It needs two parts:

1. a **base case** that returns directly, without calling itself;
2. a **recursive case** that moves closer to the base case.

```java
static long factorial(int n) {
    if (n <= 1) {
        return 1;                    // base case
    }
    return n * factorial(n - 1);     // recursive case
}
```

`factorial(4)` pushes four frames, then the results flow back as each one returns:

```mermaid
flowchart TB
    A["factorial(4)<br/>4 * factorial(3)"] -->|"calls"| B["factorial(3)<br/>3 * factorial(2)"]
    B -->|"calls"| C["factorial(2)<br/>2 * factorial(1)"]
    C -->|"calls"| D["factorial(1)<br/>base case"]
    D -.->|"returns 1"| C
    C -.->|"returns 2"| B
    B -.->|"returns 6"| A
    A -.->|"returns 24"| R["result: 24"]
```

Fibonacci (`fib(n) = fib(n - 1) + fib(n - 2)`) translates just as directly, but it's slow: each call makes **two** more calls, so `fib(30)` makes 2,692,537 calls (see [Exercise 6](#6-recursion-ex6recursionjava)). A simple loop does the same in 30 steps. Recursion shines when the problem itself is recursive (like walking a folder tree); for simple counting, a loop is usually clearer and cheaper.

### `StackOverflowError`

Every call adds a frame, and the stack has a limited size. Without a base case, the calls never stop:

```java
public class Forever {
    static int countDown(int n) {
        return countDown(n - 1);   // no base case
    }
    public static void main(String[] args) {
        countDown(3);
    }
}
```

This throws `java.lang.StackOverflowError` (output trimmed):

```text
Exception in thread "main" java.lang.StackOverflowError
	at Forever.countDown(Forever.java:3)
	at Forever.countDown(Forever.java:3)
	at Forever.countDown(Forever.java:3)
	...
```

The same `at Forever.countDown` line repeats 1,024 times, because the JVM stops printing after that many frames by default; the real stack was deeper. A `StackOverflowError` almost always means a missing or unreachable base case.

## Methods of another class

To call a `static` method of **your own class**, the name is enough: `sum(1, 2)`. For a `static` method of **another class**, put the class name in front (without it, javac looks only in your own class and reports `cannot find symbol`):

```java
int big = Math.max(3, 9);             // 9
double root = Math.sqrt(16);          // 4.0
int n = Integer.parseInt("42");       // 42
```

`ClassName.method(...)` works for your own classes too: with two files `Main.java` and `Geometry.java` in the same folder, `main` can call `Geometry.rectangle(3, 4)`. (Methods like `"hi".length()` are called *on an object* instead of a class; that's lesson 07.)

## Good method design

- **One job per method.** If you need "and" to describe it (`readAndValidateAndPrint`), split it.
- **Clear names.** Verbs for actions (`printReport`, `addTen`), `is`/`has` for `boolean` results (`isLeapYear`, `hasScores`).
- **Return values instead of printing**, when the caller might want to use the result. `average(...)` returning a `double` can be printed, compared or stored; one that only prints can't.
- **Few parameters, inputs in, result out.** A method that depends only on a handful of parameters is easy to test and reuse.

```mermaid
flowchart LR
    M["printDayOfYear"] --> V["isValidDate"]
    M --> D["dayOfYear"]
    V --> DM["daysInMonth"]
    D --> DM
    DM --> L["isLeapYear"]
```

That's the structure of [Exercise 7](#7-small-methods-ex7smallmethodsjava): each box is a few lines and does one thing.

## Full example

### [`Methods.java`](../../code/part-1-core-java/05-methods/Methods.java)

```java
// A small grade report built from small static methods.
// Each method does one job; main just calls them in order.
public class Methods {
    public static void main(String[] args) {
        printReport("Ada", 92, 88, 95);
        printReport("Linus", 71, 64, 58, 80);
        printReport("Grace");                       // no scores at all
        System.out.println("Best of all: " + Math.max(best(92, 88, 95), best(71, 64, 58, 80)));
    }

    // void: does something (prints) and gives nothing back
    static void printReport(String name, int... scores) {
        if (scores.length == 0) {
            System.out.println(name + ": no scores yet");
            return;                                  // early return: nothing else to do
        }
        double avg = average(scores);
        System.out.printf("%-6s avg %5.1f  best %3d  grade %s%n",
                name, avg, best(scores), letter(avg));
    }

    static int sum(int... nums) {
        int total = 0;
        for (int n : nums) {                         // for-each over the values (arrays: lesson 06)
            total += n;
        }
        return total;
    }

    static double average(int... nums) {
        return (double) sum(nums) / nums.length;     // a method calling another method
    }

    static int best(int... nums) {
        int max = Integer.MIN_VALUE;
        for (int n : nums) {
            max = Math.max(max, n);                  // a static method of another class
        }
        return max;
    }

    static String letter(double avg) {
        if (avg >= 90) return "A";                   // each return ends the method
        if (avg >= 80) return "B";
        if (avg >= 70) return "C";
        return "F";
    }
}
```

```text
Ada    avg  91.7  best  95  grade A
Linus  avg  68.3  best  80  grade F
Grace: no scores yet
Best of all: 95
```

(`%5.1f` uses your system's locale, so some systems print `91,7`.) `main` reads like a summary, and each helper is a few lines. `printReport` passes its `scores` straight on to `average` and `best`: a varargs method also accepts values already gathered into an array.

## Exercises

All code for this lesson is in [`code/part-1-core-java/05-methods/`](../../code/part-1-core-java/05-methods/). Compile and run it from there:

```bash
cd code/part-1-core-java/05-methods
javac -d out *.java
java -cp out Ex1PassByValue      # ...and so on for each class
```

### 1. Pass-by-value: [`Ex1PassByValue.java`](../../code/part-1-core-java/05-methods/Ex1PassByValue.java)

```text
inside addTen:    n     = 15
after addTen:     score = 5
inside shout:     s     = HELLO!
after shout:      word  = hello
with return:      score = 15, word = HELLO!
```

Both methods change only their own copy: `n` gets a copy of `5`, and `s` gets a copy of the arrow to `"hello"`. Returning the new value and assigning it (`score = plusTen(score)`) is how a method's result reaches the caller.

### 2. Which overload?: [`Ex2OverloadPicker.java`](../../code/part-1-core-java/05-methods/Ex2OverloadPicker.java)

The broken call `pair(1, 2);` gives this compiler error:

```text
Ex2OverloadPicker.java:32: error: reference to pair is ambiguous
        pair(1, 2);
        ^
  both method pair(int,long) in Ex2OverloadPicker and method pair(long,int) in Ex2OverloadPicker match
1 error
```

The file uses `pair(1, 2L)` instead and prints:

```text
show(int)     <- 5
show(long)    <- 5
show(int)     <- 3
show(int)     <- 65
show(double)  <- 1.5
show(String)  <- hi
show(int...)  <- 0 value(s)
show(int...)  <- 3 value(s)
pair(int, long)
```

A `byte` or `char` argument goes to `show(int)`, the closest widening, and a `float` goes to `show(double)`. The varargs version only runs when no fixed-size overload fits.

### 3. Varargs: [`Ex3Varargs.java`](../../code/part-1-core-java/05-methods/Ex3Varargs.java)

Putting a parameter after the varargs (`sum(int... nums, int bonus)`) gives `error: varargs parameter must be the last parameter` (full text in the file's comment). The fixed file prints:

```text
sum()           = 0
sum(4)          = 4
sum(1, 2, 3, 4) = 10
red, green, blue
start -> end
[]
join has 3 parts
```

Zero arguments are allowed and give an empty array. `join` has a fixed parameter first and the varargs last, the same shape as `String.format(String format, Object... args)`.

### 4. Scope: [`Ex4Scope.java`](../../code/part-1-core-java/05-methods/Ex4Scope.java)

Printing `doubled` after the loop fails with `cannot find symbol`, as in [`OutOfScope.java`](#local-variables-and-scope) above (the file's comment has the exact error). The fixed file keeps the value in a variable declared before the loop, and prints:

```text
lastDoubled = 4
triple(count) = 9
main's count is still 3
```

A variable lives until the `}` of its block. The `count` inside `triple` is a separate local that happens to share the name, so `main`'s `count` stays `3`.

### 5. Early return: [`Ex5EarlyReturn.java`](../../code/part-1-core-java/05-methods/Ex5EarlyReturn.java)

Without the final `return 0;` in `sign`, javac reports `missing return statement`, as shown above. With it, the file prints:

```text
sign(-8) = -1, sign(0) = 0, sign(42) = 1
age -1: invalid
age 4: free
age 30: $12
age 70: $6
1 2 3 4 stopped at 5 because 5*5 > 20
```

Guard clauses in `ticketPrice` handle the special ages first. In the `void` method `countTo`, `return;` leaves both the loop and the method, so the line after the loop never prints.

### 6. Recursion: [`Ex6Recursion.java`](../../code/part-1-core-java/05-methods/Ex6Recursion.java)

```text
factorial(5)  = 120
factorial(20) = 2432902008176640000
factorial(21) = -4249290049419214848  (overflowed long)
fib(20) = 6765 took 21891 calls
fib(30) = 832040 took 2692537 calls
fibLoop(30) = 832040 with one loop
countDown(3) -> java.lang.StackOverflowError
more than 1,000 calls deep? true
```

`21!` overflows a `long` (lesson 02), recursion or not. Naive `fib` repeats the same work over and over, while the loop needs 30 steps. `countDown` runs until the stack is full; the exact depth varies by machine, so only "more than 1,000" is printed. The file catches the error just to keep going (catching is lesson 12).

### 7. Small methods: [`Ex7SmallMethods.java`](../../code/part-1-core-java/05-methods/Ex7SmallMethods.java)

```text
isLeapYear(2024) = true
isLeapYear(1900) = false
isLeapYear(2000) = true
daysInMonth(2, 2025) = 28
daysInMonth(2, 2024) = 29
2026-12-08 is day 342
2024-12-31 is day 366
2025-02-30 is not a valid date
```

Each method does one job and is named after it, so `printDayOfYear` reads almost like plain English. `daysInMonth` is reused by both `isValidDate` and `dayOfYear` instead of repeating the month table.

## Recap

- A method is a named, reusable block: `modifiers returnType name(parameters) { body }`. Use `void` when nothing comes back.
- `return` hands back a value and ends the method; every path of a non-`void` method must return. Guard clauses return early.
- Parameters are the declared variables; arguments are the values passed in, matched by position.
- **Java is always pass-by-value**: a method gets copies, so reassigning a parameter (even a `String` one) never changes the caller's variable. Return the new value instead.
- Overloads share a name but differ in parameter types. The compiler picks exact or closest widening first, varargs last, and rejects ambiguous calls. The return type alone can't distinguish overloads.
- `Type... name` accepts zero or more arguments; it must be the last parameter.
- Locals live only inside their block and their call. Each call gets its own stack frame.
- Recursion needs a base case; without one you get a `StackOverflowError`.
- All methods here are `static` (lesson 08 explains it fully). Call your own class's methods by name, and other classes' with `ClassName.method()`, like `Math.max`.
- Keep methods small, single-purpose and clearly named.

---

<!-- nav -->
[← 04 — Control flow (`if`, `switch`, loops)](04-control-flow.md) · [📋 Roadmap](../ROADMAP.md) · [06 — Arrays →](06-arrays.md)
<!-- /nav -->
