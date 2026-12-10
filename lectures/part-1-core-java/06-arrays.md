# 06 — Arrays

<!-- nav -->
[← 05 — Methods](05-methods.md) · [📋 Roadmap](../ROADMAP.md) · [07 — Classes & objects →](07-classes-and-objects.md)
<!-- /nav -->

> **Goal:** Store many values of one type in a single fixed-size array, loop over it, understand that an array variable is a reference, and use the `java.util.Arrays` helpers.

## What an array is

An **array** is a numbered row of slots that all hold the same type. You pick its **length** when you create it, and that length never changes.

```java
int[] scores = new int[5];               // 5 int slots, all 0
String[] days = {"Mon", "Tue", "Wed"};   // length 3, filled in right away
double[] prices = new double[] {1.5, 2.25, 0.99};
```

| Form | When to use it |
|---|---|
| `new int[5]` | you know the length, the values come later |
| `{1, 2, 3}` | you know the values now (only allowed in a declaration) |
| `new int[] {1, 2, 3}` | you know the values, but you're not in a declaration (e.g. re-assigning, or passing to a method) |

The type `int[]` reads as "array of `int`". The short `{...}` form only works in a declaration: `nums = {1, 2, 3};` on an existing variable is a compile error, so write `nums = new int[] {1, 2, 3};`.

### Indexes start at 0

```java
scores[0] = 90;     // first slot
scores[1] = 72;
scores[4] = 85;     // last slot: length - 1
System.out.println(scores.length);   // 5
```

```mermaid
flowchart LR
    subgraph S["scores (length 5)"]
        i0["[0]<br/>90"] --- i1["[1]<br/>72"] --- i2["[2]<br/>0"] --- i3["[3]<br/>0"] --- i4["[4]<br/>85"]
    end
```

`length` is a **field**, not a method, so there are no parentheses (unlike `String`'s `length()` from lesson 03):

```java
System.out.println(nums.length());   // ❌
```

```text
LengthCall.java:4: error: cannot find symbol
        System.out.println(nums.length());
                               ^
  symbol:   method length()
  location: variable nums of type int[]
1 error
```

### Default values

`new` fills every slot with the type's default value:

| Element type | Default |
|---|---|
| `int`, `long`, `short`, `byte` | `0` |
| `double`, `float` | `0.0` |
| `boolean` | `false` |
| `char` | `'\u0000'` (the character with code 0, invisible) |
| any object type (`String`, arrays…) | `null` |

`null` means "no object here". Calling a method on a `null` element (for example `.length()` on a slot of a fresh `new String[3]`) throws a `NullPointerException` (more in lesson 17).

### Out of bounds

Valid indexes are `0` to `length - 1`. Anything else fails **at runtime** (the compiler doesn't check it):

```java
int[] nums = {4, 5, 6};
System.out.println(nums[3]);
// throws java.lang.ArrayIndexOutOfBoundsException: Index 3 out of bounds for length 3
```

Negative indexes throw the same exception (`Index -1 out of bounds for length 3`). The most common cause is a loop with `<=` instead of `<`: `i <= nums.length` runs one step too far.

---

## Looping over an array

Use the **classic `for`** when you need the index, and the **enhanced `for`** (read it as "for each `double p` in `prices`") when you only need the values:

```java
for (int i = 0; i < prices.length; i++) {
    System.out.println("prices[" + i + "] = " + prices[i]);   // prices[0] = 1.5 ...
}
double total = 0;
for (double p : prices) {
    total += p;
}
System.out.println(total);   // 4.74
```

The enhanced `for` copies each element into the loop variable, so **assigning to that variable doesn't change the array**:

```java
int[] nums = {1, 2, 3, 4};
for (int n : nums) {
    n = n * 10;          // changes only the local n
}
// nums is still [1, 2, 3, 4]
```

You also need the classic `for` to walk backwards, to skip elements, or to compare neighbours (`arr[i]` with `arr[i + 1]`).

---

## Arrays are objects (reference types)

An array lives on the **heap**. The variable holds only a **reference** (an arrow) to it, just like a `String` variable in lesson 03. Copying the variable copies the arrow, not the array. Two variables pointing to the same array are called **aliases**:

```java
int[] a = {1, 2, 3};
int[] b = a;          // b points to the SAME array
b[0] = 99;
System.out.println(Arrays.toString(a));   // [99, 2, 3]
int[] c = Arrays.copyOf(a, a.length);     // an independent copy (Arrays helpers: below)
c[0] = -1;                                // a is unchanged: [99, 2, 3]
```

```mermaid
flowchart LR
    subgraph Stack["Stack (local variables)"]
        a["a = ➜"]
        b["b = ➜"]
        c["c = ➜"]
    end
    subgraph Heap["Heap"]
        arr1["int array<br/>[99, 2, 3]"]
        arr2["int array<br/>[99, 2, 3]<br/>(a copy)"]
    end
    a --> arr1
    b --> arr1
    c --> arr2
```

### Passing an array to a method

Java is always **pass-by-value** (lesson 05). For an array, the value that gets copied is the **reference**. The method's parameter points to the caller's array, so the method can change its contents:

```java
static void doubleAll(int[] arr) {
    for (int i = 0; i < arr.length; i++) {
        arr[i] *= 2;
    }
}

int[] a = {1, 42, 3};
doubleAll(a);          // a is now [2, 84, 6]
```

```mermaid
flowchart LR
    subgraph Main["main's frame"]
        ma["a = ➜"]
    end
    subgraph DA["doubleAll's frame"]
        pa["arr = ➜<br/>(copy of the reference)"]
    end
    subgraph Heap["Heap"]
        arr["int array<br/>[2, 84, 6]"]
    end
    ma --> arr
    pa --> arr
```

But re-pointing the parameter (`arr = new int[3];`) only changes the method's own copy of the arrow. The caller's variable still points to the old array. Exercise 3 below shows both cases.

### `==` vs `Arrays.equals`

Like strings, `==` on arrays asks "same object?". Arrays don't override `equals`, so `p.equals(q)` asks the same thing. To compare **contents**, use `Arrays.equals`:

```java
int[] p = {1, 2, 3};
int[] q = {1, 2, 3};
System.out.println(p == q);               // false (two different arrays)
System.out.println(p.equals(q));          // false (same as ==)
System.out.println(Arrays.equals(p, q));  // true  (same elements, same order)
```

---

## Printing an array: `[I@…`

Printing an array variable directly doesn't show its contents:

```java
int[] nums = {1, 2, 3};
System.out.println(nums);                  // [I@2b2fa4f7
System.out.println(new String[2]);         // [Ljava.lang.String;@1dbd16a6
```

The text is the array's **type code**, an `@`, and the object's **hash code** in hex:

| Part | Meaning |
|---|---|
| `[` | "array of" (one `[` per dimension) |
| `I`, `D`, `Z`, `C`… | `int`, `double`, `boolean`, `char`… |
| `Ljava.lang.String;` | an object type, written with its full name |
| `@2b2fa4f7` | the hash code in hex: an identity number, **not** a memory address you can use, and it may differ between runs and machines |

Use `Arrays.toString(nums)` to see `[1, 2, 3]`.

---

## The `java.util.Arrays` helpers

`Arrays` is a class full of `static` methods for arrays. It lives in the `java.util` package, so a file that uses it starts with `import java.util.Arrays;` (packages and imports: lesson 18). With `int[] nums = {42, 7, 19, 3, 25};`, row by row (so everything after `sort` uses the **sorted** `nums`):

| Call | Result | Notes |
|---|---|---|
| `Arrays.toString(nums)` | `"[42, 7, 19, 3, 25]"` | readable text |
| `Arrays.sort(nums)` | nums becomes `[3, 7, 19, 25, 42]` | sorts **in place**, returns nothing |
| `Arrays.binarySearch(nums, 25)` | `3` | index of the value; **array must be sorted first** |
| `Arrays.binarySearch(nums, 5)` | `-2` | not found: a negative number, `-(insertion point) - 1` |
| `Arrays.fill(z, 7)` | z becomes `[7, 7, 7, 7]` | sets every slot |
| `Arrays.copyOf(nums, 7)` | `[3, 7, 19, 25, 42, 0, 0]` | new array; extra slots get defaults |
| `Arrays.copyOf(nums, 2)` | `[3, 7]` | shorter: cut off |
| `Arrays.copyOfRange(nums, 1, 4)` | `[7, 19, 25]` | from 1 up to, **not including**, 4 |
| `Arrays.equals(p, q)` | `true` / `false` | same length and same elements in order |
| `Arrays.deepToString(grid)` | `"[[1, 2], [3, 4]]"` | for arrays inside arrays |

`binarySearch` repeatedly halves the search range, which only works if the values are in order. On unsorted data it doesn't throw; it just returns a meaningless answer (in Exercise 4 it reports `42` as missing from `{42, 7, 19, 3, 25}`).

`sort` changes the array you pass in. To keep the original order, sort a copy: `int[] sorted = Arrays.copyOf(nums, nums.length);` (or `nums.clone()`).

---

## Multi-dimensional arrays

Java has no true grid type. A 2D array is an **array of arrays**: each element of the outer array is a reference to a row.

```java
int[][] grid = {
    {1, 2, 3},
    {4, 5, 6}
};
System.out.println(grid[1][2]);        // 6   (row 1, column 2)
System.out.println(grid.length);       // 2   (number of rows)
System.out.println(grid[0].length);    // 3   (length of row 0)
```

`new int[3][4]` creates 3 rows of 4 zeros each; a loop inside a loop visits every cell ([Exercise 5](../../code/part-1-core-java/06-arrays/Ex5Grid.java)).

### Jagged arrays

Since every row is its own array, rows can have **different lengths**:

```java
int[][] jag = {{1}, {2, 3}, {4, 5, 6}};
System.out.println(Arrays.deepToString(jag));   // [[1], [2, 3], [4, 5, 6]]
System.out.println(jag[2].length);              // 3
```

```mermaid
flowchart LR
    subgraph Stack["Stack"]
        jag["jag = ➜"]
    end
    subgraph Heap["Heap"]
        outer["outer array (length 3)<br/>each slot holds a row reference"]
        r0["[1]"]
        r1["[2, 3]"]
        r2["[4, 5, 6]"]
    end
    jag --> outer
    outer -->|"[0]"| r0
    outer -->|"[1]"| r1
    outer -->|"[2]"| r2
```

`new int[4][]` creates only the outer array; its four row slots start as `null` until you assign rows to them. Always use `grid[r].length` (not `grid[0].length`) for the inner loop, so the code works for jagged arrays too.

For printing, `Arrays.toString(grid)` shows only the row references (`[[I@2b2fa4f7, [I@1dbd16a6]`); use `Arrays.deepToString(grid)`.

---

## Arrays you've already met

### `String[] args`

`main(String[] args)` from lesson 01 receives the command-line arguments as an array of strings. With `java -cp out Ex6SplitVarargs red green blue`, `args` is `[red, green, blue]` and `args.length` is `3`. With no arguments it's an **empty** array (length `0`), not `null`.

### `String.split` returns an array

```java
String[] colors = "red,green,blue".split(",");
System.out.println(colors.length);   // 3
System.out.println(colors[1]);       // green (so lesson 03's split(" ")[0] picked the first word)
```

### Varargs are arrays

A parameter written `int... numbers` accepts any number of `int` arguments, including none. Inside the method, `numbers` is just an `int[]`. With a `static int sum(int... numbers)` that adds up the array ([Exercise 6](../../code/part-1-core-java/06-arrays/Ex6SplitVarargs.java)):

```java
sum();                      // 0  (numbers is an empty array)
sum(1, 2, 3, 4);            // 10 (Java builds new int[] {1, 2, 3, 4})
sum(new int[] {10, 20});    // 30 (an existing array is passed as-is)
```

A varargs parameter must be the **last** parameter, and a method can have only one. `String.format(String format, Object... args)` from lesson 03 is a varargs method.

## The limitation: fixed size

An array's length is set once. `length` is `final`, so `data.length = 4;` is a compile error (full error in Exercise 7). To "grow" an array you create a new, longer one and copy the old values across (`data = Arrays.copyOf(data, data.length + 1);`). Doing that by hand for every insert is tedious and error-prone. `ArrayList` does exactly this for you and grows automatically (lesson 13).

```mermaid
flowchart LR
    O["old array<br/>[1, 2, 3]<br/>length 3"] -->|"Arrays.copyOf(data, 4)"| N["new array<br/>[1, 2, 3, 0]<br/>length 4"]
    N -->|"data[3] = 4"| F["[1, 2, 3, 4]"]
    V["data = ➜"] -. "before" .-> O
    V -- "after" --> N
```

---

## Full example

[`ArrayBasics.java`](../../code/part-1-core-java/06-arrays/ArrayBasics.java) puts the first sections together (creating, indexing, both loops, aliasing vs. `copyOf`). The bigger example is below.

### [`Gradebook.java`](../../code/part-1-core-java/06-arrays/Gradebook.java)

```java
import java.util.Arrays;

public class Gradebook {
    public static void main(String[] args) {
        String[] names = "Ada,Linus,Grace".split(",");
        int[][] grades = {
            {90, 85, 77},       // Ada
            {60, 70, 80},       // Linus
            {95, 100, 98}       // Grace
        };

        System.out.println("Raw: " + Arrays.deepToString(grades));

        for (int row = 0; row < grades.length; row++) {
            int[] g = grades[row];
            int[] sorted = Arrays.copyOf(g, g.length);   // sort a copy, keep the original order
            Arrays.sort(sorted);
            System.out.printf("%-6s %s avg %.1f, best %d%n",
                    names[row], Arrays.toString(g), average(g), sorted[sorted.length - 1]);
        }

        bonus(grades[1], 5);    // the method changes Linus's row in place
        System.out.println("Linus after bonus: " + Arrays.toString(grades[1]));

        System.out.println("Overall avg: " + String.format("%.2f", average(flatten(grades))));
    }

    static double average(int... values) {   // varargs: values is an int[]
        int sum = 0;
        for (int v : values) {
            sum += v;
        }
        return (double) sum / values.length;
    }

    static void bonus(int[] row, int points) {
        for (int i = 0; i < row.length; i++) {
            row[i] = Math.min(100, row[i] + points);
        }
    }

    static int[] flatten(int[][] grid) {
        int count = 0;
        for (int[] row : grid) {
            count += row.length;
        }
        int[] flat = new int[count];
        int next = 0;
        for (int[] row : grid) {
            for (int v : row) {
                flat[next++] = v;
            }
        }
        return flat;
    }
}
```

```text
Raw: [[90, 85, 77], [60, 70, 80], [95, 100, 98]]
Ada    [90, 85, 77] avg 84.0, best 90
Linus  [60, 70, 80] avg 70.0, best 80
Grace  [95, 100, 98] avg 97.7, best 100
Linus after bonus: [65, 75, 85]
Overall avg: 85.56
```

(`%.1f` and `%.2f` use your system's locale, so some systems print `84,0` and `85,56`.)

`grades[1]` is a reference to Linus's row, so `bonus` changes the row inside `grades`. `average(g)` passes an existing `int[]` to a varargs method, and `flatten` builds a new array of exactly the right length by counting first.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/06-arrays/`](../../code/part-1-core-java/06-arrays/). Compile and run it from there:

```bash
cd code/part-1-core-java/06-arrays
javac -d out *.java
java -cp out Ex1DefaultsAndBounds      # ...and so on for each class
java -cp out Ex6SplitVarargs red green blue
```

### 1. Default values and bounds: [`Ex1DefaultsAndBounds.java`](../../code/part-1-core-java/06-arrays/Ex1DefaultsAndBounds.java)

```text
int[3]     -> [0, 0, 0]
double[3]  -> [0.0, 0.0, 0.0]
boolean[3] -> [false, false, false]
String[3]  -> [null, null, null]
char[1]    -> 0 as a number (the invisible char '\u0000')
new int[0].length = 0
nums.length = 3, last = nums[2] = 30
nums[3]  -> java.lang.ArrayIndexOutOfBoundsException: Index 3 out of bounds for length 3
nums[-1] -> java.lang.ArrayIndexOutOfBoundsException: Index -1 out of bounds for length 3
new int[-1] -> java.lang.NegativeArraySizeException: -1
```

A new array is never "empty" in the sense of holding garbage: every slot has its type's default. An array of length `0` is legal; a negative length throws `NegativeArraySizeException`.

### 2. Classic `for` vs enhanced `for`: [`Ex2ForVsForEach.java`](../../code/part-1-core-java/06-arrays/Ex2ForVsForEach.java)

```text
after enhanced for: [1, 2, 3, 4]
after classic for:  [10, 20, 30, 40]
max 25 at index 2
reversed: 9 21 25 18 12
sum = 85
```

Assigning to the enhanced-for variable changed nothing. Writing into the array, finding a position, and walking backwards all need the index; a plain sum doesn't.

### 3. References and methods: [`Ex3References.java`](../../code/part-1-core-java/06-arrays/Ex3References.java)

```text
a = [1, 42, 3], b = [1, 42, 3]
after doubleAll(a): [2, 84, 6]
after replace(a):   [2, 84, 6]
after addOne(x):    x = 5
p == q              -> false
p.equals(q)         -> false
Arrays.equals(p, q) -> true
```

`doubleAll` changes the caller's array through the copied reference. `replace` points its own parameter at a new array, which the caller never sees, and `addOne` only changes its copy of the `int`. Only `Arrays.equals` compares contents.

### 4. The `Arrays` helpers: [`Ex4ArraysClass.java`](../../code/part-1-core-java/06-arrays/Ex4ArraysClass.java)

```text
println(nums)    -> [I@2b2fa4f7
Arrays.toString  -> [42, 7, 19, 3, 25]
binarySearch 42 (unsorted) -> -6
after sort       -> [3, 7, 19, 25, 42]
binarySearch 42  -> 4
binarySearch 19  -> 2
binarySearch 20  -> -4
copyOf(nums, 7)  -> [3, 7, 19, 25, 42, 0, 0]
copyOf(nums, 2)  -> [3, 7]
copyOfRange 1..4 -> [7, 19, 25]
fill with '-'    -> ----------
sorted words     -> [Apple, apple, banana, pear]
equals           -> true
```

(The hash after `[I@` may differ on your machine.)

On the unsorted array, `binarySearch` reports `42` as missing even though it's there. A negative result means "not found": `20` would be inserted at index 3, so it returns `-3 - 1 = -4`. Strings sort by `char` code, so uppercase `Apple` comes before lowercase `apple`.

### 5. 2D and jagged arrays: [`Ex5Grid.java`](../../code/part-1-core-java/06-arrays/Ex5Grid.java)

```text
  1  2  3  4
  2  4  6  8
  3  6  9 12
toString on 2D: [[I@764c12b6, [I@c387f44, [I@4e0e2f2a]
table.length = 3, table[0].length = 4
triangle before: [null, null, null, null]
triangle after:  [[1], [2, 2], [3, 3, 3], [4, 4, 4, 4]]
board[1][2] = O
deepToString: [[X, O, X], [ , X, O], [O,  , X]]
```

(The hashes after `[I@` may differ on your machine.)

`Arrays.toString` on a 2D array prints the row references, because each element is an `int[]`. `new int[4][]` starts with `null` rows; each row is then created with its own length.

### 6. `args`, `split` and varargs: [`Ex6SplitVarargs.java`](../../code/part-1-core-java/06-arrays/Ex6SplitVarargs.java)

Run as `java -cp out Ex6SplitVarargs red green blue`:

```text
args = [red, green, blue] (length 3)
split("-")  -> [2026, 12, 08], year = 2026
split(" +") -> [one, two, three] (length 3)
split(" ")  -> [one, , two] (length 3)
sum()           = 0
sum(5)          = 5
sum(1, 2, 3, 4) = 10
sum(new int[] {10, 20}) = 30
describe("a", "b") -> String[] of length 2: [a, b]
describe()         -> String[] of length 0: []
2026 | 12 | 08
```

Run with no arguments, the first line is `args = [] (length 0)`. `split(" ")` on two spaces yields an empty string between them; `split(" +")` (a pattern meaning "one or more spaces") doesn't. A varargs call with no arguments gets an empty array, not `null`. `String.join` does the reverse of `split`.

### 7. Fixed size: [`Ex7FixedSize.java`](../../code/part-1-core-java/06-arrays/Ex7FixedSize.java)

The broken line `data.length = 4;` gives this compiler error:

```text
Ex7FixedSize.java:17: error: cannot assign a value to final variable length
        data.length = 4;
            ^
1 error
```

The file uses the fixed line (copy into a longer array) and prints:

```text
grown: [1, 2, 3, 4]
  grew to capacity 4
  grew to capacity 8
size 7, capacity 8
used part: [10, 20, 30, 40, 50, 60, 70]
whole buffer: [10, 20, 30, 40, 50, 60, 70, 0]
```

Keeping a separate `size` and doubling the capacity when full is how a growable list works inside. `ArrayList` (lesson 13) does this bookkeeping for you.

## Recap

- An array holds a fixed number of values of one type: `new int[5]`, `{1, 2, 3}`, or `new int[] {1, 2, 3}`.
- Indexes run from `0` to `length - 1`; `length` is a field (no `()`). Anything outside throws `ArrayIndexOutOfBoundsException`.
- New arrays are filled with defaults: `0`, `0.0`, `false`, `'\u0000'`, or `null`.
- Use the classic `for` when you need the index or want to write elements; the enhanced `for` to just read them.
- Array variables hold **references**: `b = a` makes an alias, and a method that receives an array can change its contents.
- Compare contents with `Arrays.equals`, not `==`. Print with `Arrays.toString` / `Arrays.deepToString`, not `println(arr)` (`[I@…`).
- `Arrays.sort` sorts in place; `binarySearch` only works on sorted arrays; `copyOf`/`copyOfRange` make new arrays.
- A 2D array is an array of row arrays, and rows may differ in length (jagged).
- `String[] args`, `split`'s result and varargs parameters are all ordinary arrays.
- Arrays can't grow; `ArrayList` (lesson 13) can.

---

<!-- nav -->
[← 05 — Methods](05-methods.md) · [📋 Roadmap](../ROADMAP.md) · [07 — Classes & objects →](07-classes-and-objects.md)
<!-- /nav -->
