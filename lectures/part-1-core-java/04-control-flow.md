# 04 — Control Flow (`if`, `switch`, loops)

<!-- nav -->
[← 03 — Operators & strings](03-operators-and-strings.md) · [📋 Roadmap](../ROADMAP.md) · [05 — Methods →](05-methods.md)
<!-- /nav -->

> **Goal:** Make a program choose between paths with `if` and `switch`, repeat work with `while`, `do-while` and `for`, and steer loops with `break` and `continue`, while avoiding the classic traps (dangling `else`, fall-through, off-by-one).

So far every program ran top to bottom, one line after another. **Control flow** statements change that: they pick which lines run, and how many times. Everything in this lesson stays inside `main`; splitting code into methods is lesson 05.

## `if`, `else if`, `else`

An `if` runs its block only when the condition is `true`. Add `else if` for more conditions and `else` for "none of the above":

```java
int temperature = 25;
if (temperature > 30) {
    System.out.println("hot");
} else if (temperature > 15) {
    System.out.println("mild");
} else {
    System.out.println("cold");
}
// mild
```

```mermaid
flowchart TB
    S["temperature = 25"] --> C1{"temperature above 30?"}
    C1 -->|"true"| H["print hot"]
    C1 -->|"false"| C2{"temperature above 15?"}
    C2 -->|"true"| M["print mild"]
    C2 -->|"false"| K["print cold"]
    H --> N["next statement"]
    M --> N
    K --> N
```

The conditions are checked **top to bottom**, and only the **first** true branch runs, so order matters: with `score = 95`, a chain that tests `score >= 50` before `score >= 90` never reaches the second branch. Put the most specific condition first.

### The condition must be a `boolean`

Java has no "truthy" numbers (lesson 03), so an `int` is not a condition. This also catches the classic typo of `=` instead of `==`, because `x = 5` is an assignment whose value is the `int` 5:

```java
int x = 3;
if (x = 5) { ... }   // ❌ meant x == 5
```

```text
IfAssign.java:4: error: incompatible types: int cannot be converted to boolean
        if (x = 5) {
              ^
1 error
```

### Blocks, braces and the dangling `else`

The braces `{ }` group statements into a **block**. Without braces, an `if` controls exactly **one** statement, no matter how the code is indented ([Exercise 1](#1-the-dangling-else-ex1danglingelsejava) shows a `bonus = 100;` that always runs). Nested `if`s without braces have a second trap. An `else` always pairs with the **nearest** `if` that doesn't have an `else` yet:

```java
if (temperature > 20)
    if (raining)
        System.out.println("warm rain");
else                                  // indented like it belongs to the first if...
    System.out.println("it's cold");  // ...but it belongs to if (raining)
```

With `temperature = 5`, this prints **nothing**: the outer `if` is false, and the `else` is inside it. This is called the **dangling else**.

```mermaid
flowchart LR
    subgraph Looks["How it looks"]
        A1{"temperature above 20?"} -->|"true"| A2{"raining?"}
        A1 -->|"false"| A3["print it's cold"]
        A2 -->|"true"| A4["print warm rain"]
    end
    subgraph Is["How Java reads it"]
        B1{"temperature above 20?"} -->|"true"| B2{"raining?"}
        B1 -->|"false"| B3["(nothing)"]
        B2 -->|"true"| B4["print warm rain"]
        B2 -->|"false"| B5["print it's cold"]
    end
```

The fix for both traps is the same: **always use braces**, even for one-line bodies.

The compiler also tracks which branches assign a variable: if some path through an `if` chain might leave a local variable unassigned, reading it afterwards doesn't compile. A final `else` that assigns it too fixes that.

## `switch`: choosing among many values

To compare **one** value against a list of constants, `switch` reads better than a long `else if` chain (ranges like `score >= 90` still need `if`). Java has two styles of case labels: the classic **colon** `case X:` and the newer **arrow** `case X ->`.

### Classic `switch` and fall-through

```java
int day = 6;
switch (day) {
    case 6:
        System.out.println("Saturday");
    case 7:
        System.out.println("Sunday");
        break;
    default:
        System.out.println("weekday");
}
// Saturday
// Sunday
```

With colon labels, `switch` jumps to the matching `case` and then keeps going **through the following cases** until it hits a `break` (or the end of the switch). This is **fall-through**. Here `case 6` had no `break`, so `Sunday` printed too. `default` runs when no case matches. Forgotten `break`s are a classic bug; stacking empty cases so they share code is the one common deliberate use ([Exercise 2](#2-fall-through-in-a-classic-switch-ex2fallthroughjava)).

### Arrow `switch`: no fall-through

With `case X ->`, only the matching case runs. One case can list **several labels**, separated by commas:

```java
switch (day) {
    case 6, 7 -> System.out.println("weekend");
    default -> System.out.println("weekday");
}
// weekend
```

The body after `->` is a single expression, a block `{ ... }`, or a `throw` (lesson 12). A switch must use one style throughout: mixing colon and arrow cases is a compile error. Prefer the arrow form in new code.

### Switch expressions and `yield`

A `switch` can also be an **expression**: the whole thing has a value that you can assign or print. Note the `;` after the closing brace, because it ends the assignment:

```java
String kind = switch (day) {
    case 6, 7 -> "weekend";
    default -> "weekday";
};
System.out.println(kind);   // weekend
```

A switch expression must produce a value for **every** possible input, so for an `int` or a `String` it needs a `default` (the compiler error is shown in [Exercise 3](#3-switch-expressions-and-yield-ex3switchexpressionjava)). A switch *statement* with plain constant labels has no such rule: if nothing matches, nothing runs.

When a case needs more than one line, use a block and hand back its value with **`yield`**:

```java
String cmd = "stop";
int code = switch (cmd) {
    case "go" -> 1;
    case "stop" -> {
        System.out.println("stopping...");
        yield 0;
    }
    default -> -1;
};
System.out.println(code);
// stopping...
// 0
```

Without the `yield`, the block ends without a value:

```java
    case "stop" -> {
        System.out.println("stopping...");
    }                // ❌ no yield
```

With the example wrapped in a `main` method (`String cmd` on line 3), javac says:

```text
YieldMissing.java:8: error: switch rule completes without providing a value
            }
            ^
  (switch rules in switch expressions must either provide a value or throw)
1 error
```

### What can you switch on?

| Type | Example label | Notes |
|---|---|---|
| `int`, `short`, `byte`, `char` | `case 6`, `case 'A'` | |
| `String` | `case "stop"` | compared like `.equals()`, case-sensitive |
| enums | `case MONDAY` | lesson 11 |
| `long`, `float`, `double`, `boolean` | | rejected in standard Java 25 |

Switching on a `long`, `float`, `double` or `boolean` is rejected even if the switch has only a `default`. Since Java 21, `switch` is built on **patterns** (a case can match a *kind* of value, not just a constant), and extending that to these primitive types is still a preview feature in Java 25. That's why the error talks about patterns:

```text
OnlyDefault.java:4: error: primitive patterns are a preview feature and are disabled by default.
        switch (big) {
               ^
  (use --enable-preview to enable primitive patterns)
1 error
```

Switching on a `String` that is `null` throws `java.lang.NullPointerException`, unless the switch has a `case null` label (Java 21+). Matching on the **type** of an object (`case Circle c -> ...`) is pattern matching, which pays off with records (lesson 11).

## Loops

### `while` and `do-while`

A `while` loop checks the condition **before** each pass. A `do-while` loop runs the body **first** and checks at the end, so its body always runs **at least once**:

```java
int i = 1;
while (i <= 3) {
    System.out.println("while " + i);   // while 1, while 2, while 3
    i++;
}

int tries = 10;
do {
    System.out.println("do " + tries);  // do 10 (just once)
    tries++;
} while (tries <= 3);    // note the ; at the end
```

```mermaid
flowchart LR
    subgraph W["while"]
        WC{"condition true?"} -->|"yes"| WB["body"]
        WB --> WC
        WC -->|"no"| WN["after the loop"]
    end
    subgraph D["do-while"]
        DB["body"] --> DC{"condition true?"}
        DC -->|"yes"| DB
        DC -->|"no"| DN["after the loop"]
    end
```

`tries <= 3` was false from the start, yet the `do-while` body ran once. A `while` with a false condition runs **zero** times. Something inside the body must eventually make the condition false (here `i++`), or the loop never ends.

### `for`: counting loops

A `for` loop puts the three parts of a counting loop on one line:

```java
for (int k = 0; k < 3; k++) {
//   init       condition  update
    System.out.println("for " + k);   // for 0, for 1, for 2 (one per line)
}
```

```mermaid
flowchart TB
    I["init: int k = 0<br/>(runs once)"] --> C{"condition: k below 3?"}
    C -->|"true"| B["body"]
    B --> U["update: k++"]
    U --> C
    C -->|"false"| N["after the loop"]
```

It's the same as a `while` loop with the init before it and the update at the end of the body.

### Enhanced `for`: one element at a time

The **enhanced for** (or "for-each") visits each element of an array or collection in order, with no index to manage. Read the `:` as "in":

```java
int[] primes = {2, 3, 5, 7};           // a small array (arrays: lesson 06)
int sum = 0;
for (int p : primes) {
    sum += p;
}
System.out.println(sum);               // 17
```

For a `String`, `s.toCharArray()` gives its chars as an array, so `for (char c : s.toCharArray())` visits each char ([`Loops.java`](#loopsjava) counts vowels this way). Use it when you need every element and don't care about the position. When you need the index (to skip some, go backwards, or compare neighbors), use a classic `for`.

| Loop | Checks condition | Body runs | Typical use |
|---|---|---|---|
| `while` | before each pass | 0 or more times | repeat until something changes |
| `do-while` | after each pass | 1 or more times | do once, then maybe repeat |
| `for` | before each pass | 0 or more times | count from A to B |
| enhanced `for` | (no condition) | once per element | visit every element |

## `break` and `continue`

- **`break`** leaves the loop immediately (it also leaves a `switch`, as seen above).
- **`continue`** skips the rest of the current pass. A `while` goes straight to its condition; a `for` runs its update (`n++`) first.

```java
for (int n = 1; n <= 10; n++) {
    if (n % 2 == 0) {
        continue;    // skip even numbers
    }
    if (n > 7) {
        break;       // stop completely
    }
    System.out.print(n + " ");
}
// 1 3 5 7
```

```mermaid
flowchart TB
    C{"condition"} -->|"true"| B1["start of body"]
    B1 --> Q1{"continue?"}
    Q1 -->|"yes"| U["for loop: update<br/>while loop: straight to condition"]
    Q1 -->|"no"| Q2{"break?"}
    Q2 -->|"yes"| N["after the loop"]
    Q2 -->|"no"| B2["rest of body"]
    B2 --> U
    U --> C
    C -->|"false"| N
```

### Labeled `break`

In nested loops, a plain `break` only leaves the **innermost** loop. To leave an outer loop, put a **label** (a name followed by `:`) before it, as in `outer: for (...)`, and write `break outer;` inside the inner loop. `continue outer;` likewise jumps to the next pass of the labeled loop. Labels are rare in practice; [Exercise 5](#5-break-continue-and-labels-ex5breakcontinuejava) shows plain and labeled versions side by side.

**Infinite loops.** `while (true)` or `for (;;)` never stops on its own, so a `break` inside is the only exit. That's a common "search until found" pattern. Accidental infinite loops usually come from a forgotten update (no `i++` in a `while`); **Ctrl+C** stops a hung program in a terminal.

## Off-by-one errors

The most common loop bug is running **one time too many or too few**, usually from mixing up `<` and `<=`:

| Loop header | Values of `i` | Passes |
|---|---|---|
| `for (int i = 1; i < 5; i++)` | 1 2 3 4 | 4 |
| `for (int i = 1; i <= 5; i++)` | 1 2 3 4 5 | 5 |
| `for (int i = 0; i < 5; i++)` | 0 1 2 3 4 | 5 |

Indexes start at 0, so the idiomatic loop over a `String` is `for (int i = 0; i < s.length(); i++)`. Using `<=` reads one index past the end and throws `StringIndexOutOfBoundsException` ([Exercise 6](#6-off-by-one-errors-ex6offbyonejava)).

## Variable scope in blocks and loops

A local variable exists from its declaration to the closing `}` of the block it was declared in. This is its **scope**. Outside that block, the name doesn't exist.

```mermaid
flowchart TB
    subgraph Main["main block: total lives here"]
        T["int total = 0;"]
        subgraph Loop["for loop: k and square live here"]
            K["k counts from 1 to 3"] --> SQ["body: int square = k * k;<br/>square is new on every pass"]
        end
        P["println(total): OK<br/>println(k): error"]
        T --> Loop
        Loop --> P
    end
```

So a `for` loop's own variable doesn't exist after the loop, and a value that must survive the loop has to be declared **before** it. Inner blocks can see outer variables, but they can't declare a local variable with the same name. Both mistakes, with their real compiler errors, are in [Exercise 7](#7-variable-scope-ex7scopejava). Two loops one after another can each declare `i`, because each `i` lives only inside its own loop.

## Full examples

[`Conditions.java`](../../code/part-1-core-java/04-control-flow/Conditions.java) prices a ticket with an `if` chain and two switch expressions (one with multiple labels, one with a `yield` block). It prints:

```text
(weekend surcharge applied)
Age 34 on SAT (weekend)
Price: 12 + 3 = 15
Tip: weekdays are cheaper
```

### [`Loops.java`](../../code/part-1-core-java/04-control-flow/Loops.java)

```java
public class Loops {
    public static void main(String[] args) {
        // do-while: run the body first, then check (always runs at least once)
        int number = 4_096;
        int digitSum = 0;
        do {
            digitSum += number % 10;   // last digit
            number /= 10;              // drop the last digit
        } while (number != 0);
        System.out.println("Digit sum of 4096: " + digitSum);

        // nested for loops: a small multiplication table
        for (int row = 1; row <= 3; row++) {
            for (int col = 1; col <= 4; col++) {
                System.out.printf("%4d", row * col);
            }
            System.out.println();
        }

        // enhanced for over the chars of a String, with continue
        String word = "Programming";
        int vowels = 0;
        for (char ch : word.toLowerCase().toCharArray()) {
            if ("aeiou".indexOf(ch) == -1) {
                continue;              // not a vowel: skip to the next char
            }
            vowels++;
        }
        System.out.println("Vowels in " + word + ": " + vowels);
    }
}
```

```text
Digit sum of 4096: 19
   1   2   3   4
   2   4   6   8
   3   6   9  12
Vowels in Programming: 3
```

The digit sum uses `do-while` because every number has at least one digit. The inner `for` runs completely for each pass of the outer one, so the table has 3 × 4 cells (`printf` formats with your system's locale; plain `%4d` integers like these look the same in common locales). `"aeiou".indexOf(ch)` returns `-1` for any char that isn't a vowel.

## Exercises

All code for this lesson is in [`code/part-1-core-java/04-control-flow/`](../../code/part-1-core-java/04-control-flow/). Compile and run it from there:

```bash
cd code/part-1-core-java/04-control-flow
javac -d out *.java
java -cp out Ex1DanglingElse      # ...and so on for each class
```

### 1. The dangling else: [`Ex1DanglingElse.java`](../../code/part-1-core-java/04-control-flow/Ex1DanglingElse.java)

```text
Without braces:
  (end of unbraced if)
With braces:
  it's cold
Bonus for score 40: 100
```

Without braces, the `else` pairs with the inner `if (raining)`, so nothing prints before the end marker for 5 degrees. The bonus line shows the other brace trap: only the first statement after an `if` belongs to it, so `bonus = 100` runs even for a score of 40.

### 2. Fall-through in a classic switch: [`Ex2FallThrough.java`](../../code/part-1-core-java/04-control-flow/Ex2FallThrough.java)

```text
Missing breaks, level 2:
  intermediate
  advanced
  unknown
With breaks, level 2:
  intermediate
Month 4 has 30 days
Arrow switch, level 2:
  intermediate
```

Without `break`, a colon `case` runs every case below it, including `default`. Stacked empty cases (`case 4: case 6: case 9: case 11:`) use fall-through on purpose. Arrow cases never fall through.

### 3. Switch expressions and `yield`: [`Ex3SwitchExpression.java`](../../code/part-1-core-java/04-control-flow/Ex3SwitchExpression.java)

Without the `default` case, the `char` switch expression gives this compiler error:

```text
Ex3SwitchExpression.java:19: error: the switch expression does not cover all possible input values
        String size = switch (code) {
                      ^
1 error
```

The file includes the `default` and prints:

```text
Size M: medium
lime is green
Days in 2/2024: 29
Place 2: silver
```

A switch expression must have a value for every input, so a `char` or `String` switch needs a `default`. Blocks hand back their value with `yield`, which also works with colon-style cases.

### 4. Four kinds of loops: [`Ex4LoopKinds.java`](../../code/part-1-core-java/04-control-flow/Ex4LoopKinds.java)

```text
while:        1 2 3 4 5 
do-while:     1 2 3 4 5 
for:          1 2 3 4 5 
enhanced for: 1 2 3 4 5 
while with a false condition ran 0 time(s)
do-while with a false condition ran 1 time(s)
countdown by 2: 10 8 6 4 2 
```

All four loops can count from 1 to 5. The difference shows when the condition is false from the start: `while` skips the body, `do-while` runs it once.

### 5. `break`, `continue` and labels: [`Ex5BreakContinue.java`](../../code/part-1-core-java/04-control-flow/Ex5BreakContinue.java)

```text
continue skips multiples of 3: 1 2 4 5 7 8 10 
break at the first number from 22 whose square ends in 6: 24 (576)
plain break:
  row 1, col 1
  row 2, col 1
  row 3, col 1
labeled break:
  row 1, col 1
labeled continue:
  row 1: *
  row 2: **
  row 3: *** (full)
```

`while (true)` with a `break` searches until found. A plain `break` in the inner loop only ends that row, while `break grid` ends both loops. `continue rows` jumps to the next row, skipping the `(full)` line for rows that stop early.

### 6. Off-by-one errors: [`Ex6OffByOne.java`](../../code/part-1-core-java/04-control-flow/Ex6OffByOne.java)

```text
for (i = 1; i < 5; i++)  runs 4 times
for (i = 1; i <= 5; i++) runs 5 times
for (i = 0; i < 5; i++)  runs 5 times
Posts for a 10 m fence: 6
i < length():  l o o p 
i <= length(): l o o p 
  java.lang.StringIndexOutOfBoundsException: Index 4 out of bounds for length 4
backwards:     p o o l 
```

A 10 m fence with posts every 2 m needs 6 posts, because both ends need one. `i <= length()` reads one index past the last char and throws; `try`/`catch` (lesson 12) lets the program report it and continue.

### 7. Variable scope: [`Ex7Scope.java`](../../code/part-1-core-java/04-control-flow/Ex7Scope.java)

Using the loop variable after the loop, and redeclaring `total` inside the loop, give these compiler errors:

```text
Ex7Scope.java:31: error: cannot find symbol
        System.out.println("Last i: " + i);
                                        ^
  symbol:   variable i
  location: class Ex7Scope
1 error
```

```text
Ex7Scope.java:35: error: variable total is already defined in method main(String[])
            int total = k;
                ^
1 error
```

The file uses the fixed versions and prints:

```text
Last i: 2
Total: 10
first loop, i = 0
first loop, i = 1
second loop, i = 10
second loop, i = 11
pass 1: counter = 1
pass 2: counter = 1
pass 3: counter = 1
Status: adult
```

A variable declared before the loop survives it; the loop's own `i` doesn't. A variable declared inside the body (`counter`) starts fresh on every pass, so it never gets past 1.

## Recap

- `if` / `else if` / `else` runs the **first** true branch only. Conditions must be `boolean`.
- **Always use braces.** Without them an `if` controls one statement, and an `else` pairs with the nearest `if`.
- Classic `case X:` **falls through** until a `break`. Arrow `case X ->` never does, and one case can list several labels.
- A **switch expression** produces a value, must cover every input (usually with `default`), and uses `yield` to return a value from a block.
- `while` checks first (0+ passes), `do-while` checks last (1+ passes), `for` packs init/condition/update into one line, and the enhanced `for` visits each element.
- `break` leaves a loop, `continue` skips to the next pass, and a **label** lets either one target an outer loop.
- Watch for **off-by-one** errors (start at `0`, loop while `i < length`). A variable's **scope** ends at the `}` of its block. A `for` loop's variable doesn't exist after the loop.

---

<!-- nav -->
[← 03 — Operators & strings](03-operators-and-strings.md) · [📋 Roadmap](../ROADMAP.md) · [05 — Methods →](05-methods.md)
<!-- /nav -->
