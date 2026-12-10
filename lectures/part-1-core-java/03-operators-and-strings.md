# 03 — Operators & Strings

<!-- nav -->
[← 02 — Variables & primitive types](02-variables-and-primitive-types.md) · [📋 Roadmap](../ROADMAP.md) · [04 — Control flow (`if`, `switch`, loops) →](04-control-flow.md)
<!-- /nav -->

> **Goal:** Calculate and compare values with Java's operators, and work with text using `String`, its methods, and `StringBuilder`, without falling into the `==` trap.

## Arithmetic operators

| Operator | Meaning | Example | Result |
|---|---|---|---|
| `+` | add | `7 + 2` | `9` |
| `-` | subtract | `7 - 2` | `5` |
| `*` | multiply | `7 * 2` | `14` |
| `/` | divide | `7 / 2` | `3` (int division, lesson 02) |
| `%` | remainder | `7 % 2` | `1` |

```java
System.out.println(7 / 2);    // 3
System.out.println(7.0 / 2);  // 3.5
System.out.println(7 % 2);    // 1
```

### `%`: the remainder operator

`a % b` is what's left over after dividing `a` by `b` as whole numbers. It's handy for "every Nth", odd/even checks, and splitting numbers into units:

```java
int totalSeconds = 7_384;
int minutes = totalSeconds % 3600 / 60;  // 3
int seconds = totalSeconds % 60;         // 4
```

With **negative numbers**, the result takes the sign of the **left** operand:

```java
System.out.println(-7 % 2);                 // -1
System.out.println(7 % -2);                 // 1
System.out.println(-7 / 2);                 // -3 (division rounds toward zero)
System.out.println(Math.floorMod(-7, 2));   // 1  (sign of the right operand)
System.out.println(5.5 % 2);                // 1.5 (works on doubles too)
```

That's why `n % 2 == 1` is a buggy odd check: for `n = -3` it's `-1 == 1`, which is `false`. Use `n % 2 != 0` instead.

---

## Assignment and compound assignment

`=` stores a value. The **compound** operators combine an operation with assignment:

```java
int x = 10;
x += 5;   // x = x + 5  -> 15
x -= 3;   // x = x - 3  -> 12
x *= 2;   // x = x * 2  -> 24
x /= 4;   // x = x / 4  -> 6
x %= 4;   // x = x % 4  -> 2
```

### The hidden cast

`x += y` is **not exactly** `x = x + y`. It's really `x = (type of x) (x + y)`. Usually that makes no difference, but with `byte` it does:

```java
byte b = 10;
b = b + 1;   // ❌ b + 1 is an int (lesson 02: arithmetic promotes to int)
```

```text
ByteAdd.java:4: error: incompatible types: possible lossy conversion from int to byte
        b = b + 1;
              ^
1 error
```

```java
byte b = 10;
b += 1;      // ✅ compiles: means b = (byte) (b + 1) -> 11
```

Because it's a cast, it can also hide overflow and chop off decimals silently:

```java
byte c = 127;
c += 1;      // -128 (wrapped around)

int i = 5;
i += 2.7;    // 7 (i = (int) (5 + 2.7))
```

---

## `++` and `--`: prefix vs postfix

`x++` and `++x` both add 1 to `x` (`--` subtracts 1). The difference is the **value the expression produces**:

```java
int a = 5;
int p = a++;   // p = 5, a = 6  (postfix: use the old value, then add)
int q = ++a;   // q = 7, a = 7  (prefix: add first, then use the new value)
```

```mermaid
flowchart LR
    subgraph Postfix["p = a++ (a starts at 5)"]
        P1["read a: 5"] --> P2["a becomes 6"] --> P3["p gets 5"]
    end
    subgraph Prefix["q = ++a (a starts at 6)"]
        Q1["a becomes 7"] --> Q2["read a: 7"] --> Q3["q gets 7"]
    end
```

On a line of its own (`count++;`), there's no difference. Mixing `++` into bigger expressions makes code hard to read, so most code keeps it on its own line.

---

## Comparison operators

These compare two values and produce a `boolean`:

| Operator | Meaning | `age = 20` | Result |
|---|---|---|---|
| `==` | equal to | `age == 20` | `true` |
| `!=` | not equal to | `age != 20` | `false` |
| `<` / `>` | less / greater than | `age > 18` | `true` |
| `<=` / `>=` | less / greater or equal | `age >= 21` | `false` |

Careful: `=` assigns, `==` compares. And for objects like `String`, `==` asks something different from what you'd expect (see [the `==` trap](#-vs-equals-the-classic-trap) below).

## Logical operators

These combine `boolean` values:

| Operator | Name | `true` when… |
|---|---|---|
| `&&` | AND | both sides are `true` |
| `\|\|` | OR | at least one side is `true` |
| `!` | NOT | flips `true` ↔ `false` |
| `^` | XOR (exclusive or) | exactly one side is `true` |

```java
int age = 20;
boolean hasTicket = false;
System.out.println(age >= 18 && hasTicket);  // false
System.out.println(age >= 18 || hasTicket);  // true
System.out.println(!hasTicket);              // true
```

In Java these only work on `boolean`. Unlike C or JavaScript, numbers are never "truthy":

```java
boolean ok = 5 && 3;   // ❌
```

```text
IntAnd.java:3: error: bad operand types for binary operator '&&'
        boolean ok = 5 && 3;
                       ^
  first type:  int
  second type: int
1 error
```

### Short-circuit: `&&` / `||` vs `&` / `|`

`&&` and `||` stop as soon as the answer is known. If the left side of `&&` is `false`, the right side is **never evaluated**. `&` and `|` (on booleans) always evaluate both sides.

```mermaid
flowchart LR
    A["evaluate left side"] --> B{"left is false?"}
    B -->|"yes"| C["result: false<br/>(right side skipped)"]
    B -->|"no"| D["evaluate right side"] --> E["result: right side's value"]
```

This lets the left side guard the right side:

```java
int count = 0;
System.out.println(count != 0 && 10 / count > 1);  // false (10 / count never runs)
System.out.println(count != 0 & 10 / count > 1);   // throws java.lang.ArithmeticException: / by zero
```

Use `&&` and `||` by default. (`&`, `|` and `^` also work bit by bit on integers, but that's rarely needed in everyday code.)

### The ternary operator `?:`

A compact "pick one of two values":

```java
String label = age >= 18 ? "adult" : "minor";   // "adult"
//             condition   if true   if false
```

Both branches must fit the variable's type:

```java
int label = age >= 18 ? "adult" : "minor";   // ❌
```

```text
TernaryType.java:4: error: incompatible types: bad type in conditional expression
        int label = age >= 18 ? "adult" : "minor";
                                ^
    String cannot be converted to int
TernaryType.java:4: error: incompatible types: bad type in conditional expression
        int label = age >= 18 ? "adult" : "minor";
                                          ^
    String cannot be converted to int
2 errors
```

For anything more than choosing a value, use `if`/`else` (lesson 04).

---

## Operator precedence

When an expression mixes operators, higher rows **bind tighter** (they're grouped first). Operators on the same row group **left to right**, except assignment and `?:`, which group right to left. Grouping is not evaluation order: Java still evaluates operands left to right.

| Precedence | Operators | Example |
|---|---|---|
| 1 (highest) | postfix `x++` `x--` | `a++` |
| 2 | prefix `++x` `--x`, unary `-` `!`, cast `(int)` | `!done`, `(double) n` |
| 3 | `*` `/` `%` | `a * b` |
| 4 | `+` `-` (also string `+`) | `a + b` |
| 5 | `<` `>` `<=` `>=` | `a < b` |
| 6 | `==` `!=` | `a == b` |
| 7 | `&` | |
| 8 | `^` | |
| 9 | `\|` | |
| 10 | `&&` | `a && b` |
| 11 | `\|\|` | `a \|\| b` |
| 12 | `? :` | `c ? x : y` |
| 13 (lowest) | `=` `+=` `-=` … | `x = 5` |

```java
System.out.println(2 + 3 * 4);     // 14
System.out.println((2 + 3) * 4);   // 20
System.out.println(10 - 4 - 3);    // 3  ((10 - 4) - 3, left to right)
int m, n;
m = n = 7;                         // right to left: n = 7 first, then m = 7
```

Here's how `1 + 2 > 2 && 3 * 2 == 6` is grouped:

```mermaid
flowchart TB
    AND["logical AND<br/>true"] --> GT["greater than<br/>true"]
    AND --> EQ["equal to<br/>true"]
    GT --> PLUS["+<br/>3"]
    GT --> TWO["2"]
    PLUS --> ONE["1"]
    PLUS --> TWO2["2"]
    EQ --> TIMES["*<br/>6"]
    EQ --> SIX["6"]
    TIMES --> THREE["3"]
    TIMES --> TWO3["2"]
```

You don't need to memorize the table. When in doubt, **add parentheses**: they cost nothing and make the intent obvious.

---

## Strings

A `String` is an object holding a sequence of `char`s (lesson 02). Two facts shape everything about it.

### 1. Strings are immutable

Once a `String` object is created, its text **never changes**. Methods like `toUpperCase()` return a **new** string:

```java
String s = "hello";
s.toUpperCase();                  // result thrown away
System.out.println(s);            // hello
String upper = s.toUpperCase();
System.out.println(upper);        // HELLO
s = s + "!";                      // s now points to a NEW object
System.out.println(s);            // hello!
```

```mermaid
flowchart LR
    subgraph Stack["Stack"]
        s["s = ➜"]
    end
    subgraph Heap["Heap"]
        o1["#quot;hello#quot;<br/>(unchanged)"]
        o2["#quot;hello!#quot;<br/>(new object)"]
    end
    s -. "before" .-> o1
    s -- "after s = s + #quot;!#quot;" --> o2
```

The variable `s` was re-assigned; the original `"hello"` object was never modified.

### 2. `+` joins strings, left to right

If either side of `+` is a `String`, `+` joins text instead of adding. Since `+` runs left to right, **where** the first string appears matters:

```java
System.out.println(1 + 2 + "3");     // 33
System.out.println("1" + 2 + 3);     // 123
System.out.println("1" + (2 + 3));   // 15
```

```mermaid
flowchart LR
    subgraph A["1 + 2 + #quot;3#quot;"]
        A1["1 + 2"] --> A2["3 + #quot;3#quot;"] --> A3["#quot;33#quot;"]
    end
    subgraph B["#quot;1#quot; + 2 + 3"]
        B1["#quot;1#quot; + 2"] --> B2["#quot;12#quot; + 3"] --> B3["#quot;123#quot;"]
    end
```

A common bug in print statements, and its fix:

```java
System.out.println("Sum: " + 2 + 3);     // Sum: 23
System.out.println("Sum: " + (2 + 3));   // Sum: 5
```

Note that `char + char` is number addition, not text: `'a' + 'b'` is `195`.

`+` is the only arithmetic operator that works on strings:

```java
String s = "abc" - "a";   // ❌
```

```text
StringMinus.java:3: error: bad operand types for binary operator '-'
        String s = "abc" - "a";
                         ^
  first type:  String
  second type: String
1 error
```

---

## Common `String` methods

Positions (indexes) start at **0**. With `String w = "Java is fun";`:

| Call | Result | Notes |
|---|---|---|
| `w.length()` | `11` | number of `char`s |
| `w.charAt(0)` | `J` | the `char` at index 0 |
| `w.charAt(w.length() - 1)` | `n` | the last `char` |
| `w.substring(5)` | `is fun` | from index 5 to the end |
| `w.substring(0, 4)` | `Java` | from 0 up to, **not including**, 4 |
| `w.indexOf("is")` | `5` | first position, or `-1` if not found |
| `w.indexOf("xyz")` | `-1` | |
| `w.contains("fun")` | `true` | |
| `w.startsWith("Java")` | `true` | also `endsWith` |
| `w.toUpperCase()` | `JAVA IS FUN` | also `toLowerCase` |
| `w.replace("fun", "great")` | `Java is great` | replaces every match |
| `w.split(" ")` | `[Java, is, fun]` | an array of 3 strings (arrays: lesson 06) |
| `"  hi  ".strip()` | `hi` | removes leading/trailing whitespace |
| `"   ".isBlank()` | `true` | empty or only whitespace |
| `"   ".isEmpty()` | `false` | only `true` for `""` |
| `"ab".repeat(3)` | `ababab` | |

```mermaid
flowchart LR
    subgraph W["#quot;Java is fun#quot;"]
        i0["0<br/>J"] --- i1["1<br/>a"] --- i2["2<br/>v"] --- i3["3<br/>a"] --- i4["4<br/>(space)"] --- i5["5<br/>i"] --- i6["6<br/>s"] --- i7["7<br/>(space)"] --- i8["8<br/>f"] --- i9["9<br/>u"] --- i10["10<br/>n"]
    end
```

`substring(0, 4)` takes indexes 0–3 (`Java`); `substring(5)` starts at index 5 (`is fun`).

An index past the end fails at runtime:

```java
w.charAt(99);
// throws java.lang.StringIndexOutOfBoundsException: Index 99 out of bounds for length 11
```

**`trim()` vs `strip()`:** `trim()` only removes characters with code ≤ 32 (space, tab, newline…). `strip()` (Java 11+) removes all Unicode whitespace, such as the em space ` `. For `" hi "`, `trim()` leaves length `4` and `strip()` gives length `2`. Prefer `strip()`.

**`length()` counts `char`s, not letters you see.** `"中文".length()` is `2`, which matches here, but some emoji take two `char`s each (lesson 02).

---

## `==` vs `.equals()`: the classic trap

- `==` on references asks: **are these the same object?**
- `.equals()` asks: **do these contain the same text?**

For strings you almost always mean `.equals()`.

To save memory, Java keeps one shared copy of each string **literal** in the **string pool**. Two identical literals point to the same object, so `==` happens to be `true`. Strings created at runtime are separate objects:

```java
String a = "hi";
String b = "hi";
String c = new String("hi");
String part = "h";
String d = part + "i";        // built at runtime

System.out.println(a == b);       // true  (same pooled object)
System.out.println(a == c);       // false (different objects)
System.out.println(a.equals(c));  // true  (same text)
System.out.println(a == d);       // false
System.out.println(a.equals(d));  // true
```

```mermaid
flowchart LR
    subgraph Stack["Stack (local variables)"]
        a["a = ➜"]
        b["b = ➜"]
        c["c = ➜"]
        d["d = ➜"]
    end
    subgraph Heap["Heap"]
        subgraph Pool["String pool"]
            hi1["#quot;hi#quot;"]
        end
        hi2["#quot;hi#quot;<br/>(new String)"]
        hi3["#quot;hi#quot;<br/>(built at runtime)"]
    end
    a --> hi1
    b --> hi1
    c --> hi2
    d --> hi3
```

`a == b` compares two arrows pointing at the same box (`true`). `a == c` compares arrows to two different boxes (`false`), even though both boxes contain `hi`.

Since `==` gives "sometimes true" results, code that uses it for strings can pass simple tests and then fail on real input (text read from a user, a file, or a web request is built at runtime). **Always compare strings with `.equals()`** (or `.equalsIgnoreCase()` to ignore case).

`==` is still correct for primitives: `int x = 5; x == 5` compares values.

---

## Building strings

### `String.format` and `formatted()`

Placeholders get filled in, in order:

```java
String name = "Ada"; int score = 95; double avg = 87.456;
System.out.println(String.format("%s scored %d (avg %.2f)", name, score, avg));
System.out.println("%s scored %d (avg %.2f)".formatted(name, score, avg));
// both print: Ada scored 95 (avg 87.46)
```

| Placeholder | For | Example | Output |
|---|---|---|---|
| `%s` | anything (as text) | `"%s", "Ada"` | `Ada` |
| `%d` | whole numbers | `"%d", 42` | `42` |
| `%.2f` | decimals, 2 places (rounded) | `"%.2f", 87.456` | `87.46` |
| `%5d` / `%-5d` | right / left align in 5 chars | `"[%5d]", 42` | `[   42]` |
| `%05d` | pad with zeros | `"%05d", 42` | `00042` |
| `%n` | newline | | |
| `%%` | a literal `%` | `"100%%"` | `100%` |

`System.out.printf(...)` prints a formatted string directly. (`%f` uses your system's locale, so some systems print `87,46` with a comma.)

### Text blocks `"""`

For multi-line text, a **text block** starts with `"""` and a newline, and ends with `"""`:

```java
String json = """
    {
      "name": "Ada",
      "score": 95
    }
    """;
System.out.print(json);
```

```text
{
  "name": "Ada",
  "score": 95
}
```

The common leading indentation is removed automatically, quotes don't need escaping, and each line ends with a newline (including the last one, because the closing `"""` is on its own line). Text blocks combine well with `formatted()`.

### `StringBuilder`

Because strings are immutable, every concatenation that you store (like `s = s + "!"`) creates a new `String`. Joining many pieces one by one (in a loop, say) creates many throwaway objects. A `StringBuilder` is a **mutable** buffer that grows in place:

```java
StringBuilder sb = new StringBuilder();
for (int k = 1; k <= 5; k++) {      // runs the body for k = 1, 2, 3, 4, 5 (loops: lesson 04)
    sb.append(k).append(' ');
}
System.out.println(sb.toString().strip());   // 1 2 3 4 5
System.out.println(new StringBuilder("stressed").reverse());  // desserts
```

```mermaid
flowchart LR
    E["StringBuilder<br/>(empty)"] -->|"append(1)"| S1["1 "] -->|"append(2)"| S2["1 2 "] -->|"…"| S5["1 2 3 4 5 "]
    S5 -->|"toString()"| R["String<br/>#quot;1 2 3 4 5 #quot;"]
```

It's the same object the whole time; `toString()` makes the final `String`. For a single line like `"Hi " + name`, plain `+` is fine and more readable.

---

## Numbers ↔ strings, and `Math`

```java
int num = Integer.parseInt("123");
System.out.println(num + 1);                       // 124
System.out.println("123" + 1);                     // 1231
System.out.println(Double.parseDouble("3.5") * 2); // 7.0
String sv = String.valueOf(42);                    // "42"
Integer.parseInt("12a");
// throws java.lang.NumberFormatException: For input string: "12a"
```

`parseInt` is strict: even `" 12"` (with a leading space) throws `NumberFormatException`, so `strip()` input first.

The `Math` class has the usual helpers:

| Call | Result |
|---|---|
| `Math.abs(-7)` | `7` |
| `Math.max(3, 9)` / `Math.min(3, 9)` | `9` / `3` |
| `Math.pow(2, 10)` | `1024.0` (always a `double`) |
| `Math.sqrt(16)` | `4.0` |
| `Math.round(2.5)` / `Math.round(-2.5)` | `3` / `-2` (halves round up, toward positive infinity) |
| `Math.floor(2.7)` / `Math.ceil(2.1)` | `2.0` / `3.0` |

Java has no `**` power operator; use `Math.pow`.

---

## Full examples

### [`Operators.java`](../../code/part-1-core-java/03-operators-and-strings/Operators.java)

```java
public class Operators {
    public static void main(String[] args) {
        int totalSeconds = 7_384;

        // / and % together split a number into units
        int hours   = totalSeconds / 3600;
        int minutes = totalSeconds % 3600 / 60;   // % and / have the same precedence: left to right
        int seconds = totalSeconds % 60;

        int laps = 0;
        laps++;                                   // 1
        laps += 2;                                // 3

        boolean longRun = hours >= 2;
        boolean finished = laps >= 3 && totalSeconds > 0;
        String badge = longRun && finished ? "Marathoner" : "Jogger";

        System.out.println("Time:     " + hours + "h " + minutes + "m " + seconds + "s");
        System.out.println("Laps:     " + laps);
        System.out.println("Long run: " + longRun);
        System.out.println("Badge:    " + badge);
        System.out.println("Avg/lap:  " + totalSeconds / laps + "s (int division)");
        System.out.println("Avg/lap:  " + (double) totalSeconds / laps + "s");
    }
}
```

```text
Time:     2h 3m 4s
Laps:     3
Long run: true
Badge:    Marathoner
Avg/lap:  2461s (int division)
Avg/lap:  2461.3333333333335s
```

`"Avg/lap:  " + totalSeconds / laps` works without parentheses because `/` binds tighter than `+`, so the division happens before the join.

### [`Strings.java`](../../code/part-1-core-java/03-operators-and-strings/Strings.java)

```java
public class Strings {
    public static void main(String[] args) {
        String raw = "   ada LOVELACE , ada@example.com   ";

        String line = raw.strip();                         // remove outer whitespace
        int comma = line.indexOf(",");                     // position of the comma
        String name = line.substring(0, comma).strip();    // "ada LOVELACE"
        String email = line.substring(comma + 1).strip();  // "ada@example.com"

        String first = name.split(" ")[0];
        String last = name.split(" ")[1];
        String pretty = first.substring(0, 1).toUpperCase() + first.substring(1).toLowerCase()
                + " " + last.charAt(0) + last.substring(1).toLowerCase();

        boolean validEmail = !email.isBlank() && email.contains("@");
        String domain = email.substring(email.indexOf("@") + 1);

        String card = """
                +--------------------------+
                | %-24s |
                | %-24s |
                +--------------------------+
                """.formatted(pretty, domain);

        System.out.println("Name:   " + pretty + " (" + pretty.length() + " chars)");
        System.out.println("Email:  " + email + (validEmail ? " (ok)" : " (invalid)"));
        System.out.println("Same?   " + "ada@example.com".equals(email));
        System.out.print(card);
    }
}
```

```text
Name:   Ada Lovelace (12 chars)
Email:  ada@example.com (ok)
Same?   true
+--------------------------+
| Ada Lovelace             |
| example.com              |
+--------------------------+
```

(`name.split(" ")[0]` picks the first piece of the split; `[0]` is array indexing, covered in lesson 06. `"ada@example.com".equals(email)` puts the literal first, a common habit that also works when `email` is `null`.)

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/03-operators-and-strings/`](../../code/part-1-core-java/03-operators-and-strings/). Compile and run it from there:

```bash
cd code/part-1-core-java/03-operators-and-strings
javac -d out *.java
java -cp out Ex1Remainder      # ...and so on for each class
```

### 1. Remainders and negative numbers: [`Ex1Remainder.java`](../../code/part-1-core-java/03-operators-and-strings/Ex1Remainder.java)

```text
 7 %  3 = 1
-7 %  3 = -1
 7 % -3 = 1
-7 % -3 = -1
Math.floorMod(-7, 3) = 2
-3 % 2 == 1 -> false   (wrong for negatives)
-3 % 2 != 0 -> true    (works for any sign)
4096 % 10 = 6, 4096 / 10 = 409
5.5 % 2 = 1.5
```

The sign of `%` follows the left operand, so an odd check must test `!= 0`, not `== 1`. `% 10` and `/ 10` peel digits off a number.

### 2. Prefix vs postfix: [`Ex2IncrementPuzzle.java`](../../code/part-1-core-java/03-operators-and-strings/Ex2IncrementPuzzle.java)

```text
b = a++  -> b = 5, a = 6
d = ++c  -> d = 6, c = 6
x++ + ++x -> y = 8, x = 5
i = i++  -> i = 5
j++; ++j; -> j = 7
```

`i = i++` leaves `i` unchanged: `i++` produces the old value `5`, and that `5` is assigned back to `i` after the increment. On its own line, `j++` and `++j` are identical.

### 3. The hidden cast in `+=`: [`Ex3CompoundCast.java`](../../code/part-1-core-java/03-operators-and-strings/Ex3CompoundCast.java)

The broken line `b = b + 1;` gives this compiler error:

```text
Ex3CompoundCast.java:17: error: incompatible types: possible lossy conversion from int to byte
        b = b + 1;
              ^
1 error
```

The file uses the fixed line (an explicit cast) and prints:

```text
b = 12
127 += 1 as a byte -> -128
10 += 2.9 as an int -> 12
```

`b += 1` compiles because it includes a cast back to `byte`. The same cast silently wraps overflow and drops decimals.

### 4. Short-circuit evaluation: [`Ex4ShortCircuit.java`](../../code/part-1-core-java/03-operators-and-strings/Ex4ShortCircuit.java)

```text
&&  -> false
&   -> java.lang.ArithmeticException: / by zero
||  -> true, right side ran 0 time(s)
|   -> true, right side ran 1 time(s)
true ^ false -> true
true ^ true  -> false
```

`&&` and `||` skip the right side once the answer is known, which makes `count != 0 && total / count > 10` safe. `&` and `|` always evaluate both sides.

### 5. Concatenation order: [`Ex5ConcatOrder.java`](../../code/part-1-core-java/03-operators-and-strings/Ex5ConcatOrder.java)

```text
33
123
15
3345
195
ab
Fruit: 23
Fruit: 5
Product: 6
Half: 1.5
```

`+` adds numbers until it meets a `String`, then joins everything after it. `*` and `/` bind tighter than `+`, so they need no parentheses, but a `+` meant as addition does.

### 6. `==` vs `.equals()`: [`Ex6StringEquality.java`](../../code/part-1-core-java/03-operators-and-strings/Ex6StringEquality.java)

```text
a == b          -> true
a == c          -> false
a.equals(c)     -> true
a == d          -> false
a.equals(d)     -> true
a == e          -> true
a == d.intern() -> true
"HI".equalsIgnoreCase(a) -> true
```

`e = "h" + "i"` joins two literals at **compile time**, so it's pooled like `"hi"`; `d = part + "i"` is built at runtime and is a new object. `intern()` returns the pooled copy. These rules are why `==` on strings is unreliable, and `.equals()` is always right.

### 7. Building and converting: [`Ex7BuildAndConvert.java`](../../code/part-1-core-java/03-operators-and-strings/Ex7BuildAndConvert.java)

```text
Squares: 1, 4, 9, 16, 25
Reversed: desserts
"42" + 1                  = 421
Integer.parseInt("42") + 1 = 43
Double.parseDouble("2.5") * 2 = 5.0
String.valueOf(3.14).length() = 4
parseInt("4 2") -> java.lang.NumberFormatException: For input string: "4 2"
Ada   |    7|    3.14|
Linus | 1234|    1.41|
Math.pow(2, 10) = 1024.0, Math.round(2.5) = 3
```

(The `%8.2f` columns depend on your system's locale: on a German system they print `3,14` and `1,41`.)

`StringBuilder` grows one buffer in place; `setLength` trims the trailing `", "`. A string that looks like a number is still text until `parseInt`/`parseDouble` converts it, and invalid input throws `NumberFormatException`.

## Recap

- Arithmetic: `+ - * / %`. `%` takes the sign of the left operand.
- Compound assignment (`+=` …) includes a hidden cast; `x++` yields the old value, `++x` the new one.
- Comparisons produce `boolean`; `&&`/`||` short-circuit, `&`/`|` don't. `?:` picks one of two values.
- `*` `/` `%` bind tighter than `+` `-`, which bind tighter than comparisons, then `&&`, then `||`. When in doubt, use parentheses.
- Strings are **immutable**: methods return new strings. `+` joins text left to right.
- Compare strings with **`.equals()`**, never `==`. The string pool makes `==` only sometimes true.
- Use `formatted()`/`String.format` for layout, text blocks for multi-line text, and `StringBuilder` for building strings piece by piece.

---

<!-- nav -->
[← 02 — Variables & primitive types](02-variables-and-primitive-types.md) · [📋 Roadmap](../ROADMAP.md) · [04 — Control flow (`if`, `switch`, loops) →](04-control-flow.md)
<!-- /nav -->
