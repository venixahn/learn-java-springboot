# 20 — Reflection

<!-- nav -->
[← 19 — Annotations (built-in, custom, retention)](19-annotations.md) · [📋 Roadmap](../ROADMAP.md) · [21 — Nested, inner & anonymous classes →](21-nested-inner-and-anonymous-classes.md)
<!-- /nav -->

> **Goal:** Use the reflection API (`Class`, `Field`, `Method`, `Constructor`) to inspect classes at run time, create objects and call methods by name, read annotations, and know the limits: strong encapsulation of the JDK, missing parameter names, and the costs that make reflection a framework tool rather than an everyday one.

## Code that reads code

Every program so far has called methods whose names were written into the source: `calc.add(40)`. The compiler checked that `add` exists and takes an `int`.

A framework can't work that way. Spring has never seen your `OrderService`, JUnit doesn't know the names of your test methods, and Jackson doesn't know your `Customer` has an `email` field. Yet all of them find these things and use them. They do it with **reflection**: the JVM keeps a description of every loaded class, and the `java.lang.reflect` API lets a program read that description and act on it.

```mermaid
flowchart LR
    SRC["your class<br/>with annotations"] -- "javac" --> CF["Customer.class<br/>(names, types, annotations)"]
    CF -- "JVM loads it" --> CO["a Class object<br/>describing Customer"]
    CO -- "getDeclaredFields<br/>getMethods<br/>getAnnotation" --> FW["framework code"]
    FW --> J["JUnit: run each @Test method"]
    FW --> SP["Spring: create beans,<br/>fill in dependencies"]
    FW --> JK["Jackson: turn fields<br/>into JSON"]
    FW --> HB["Hibernate: map fields<br/>to table columns"]
```

Lesson 19 showed annotations as labels on code. Reflection is how something *reads* those labels at run time. C# has the same pair: attributes plus `System.Reflection` work the same way as Java's annotations plus `java.lang.reflect`.

---

## The `Class` object

For every class, interface, record, enum, array type and primitive in use, the JVM holds exactly one `java.lang.Class` object (per class loader; lesson 25). It is the entry point to everything else in this lesson. There are three ways to get one ([Exercise 1](../../code/part-1-core-java/20-reflection/Ex1ClassObjects.java)):

```java
Class<Ex1Dog> byLiteral = Ex1Dog.class;              // 1. class literal: type known in the source
Class<?> byObject = pet.getClass();                  // 2. ask an object (pet is an Ex1Animal variable)
Class<?> byName = Class.forName("Ex1Dog");           // 3. a String, known only at run time
```

`byLiteral` prints as `class Ex1Dog`, and `byLiteral == byObject` and `byObject == byName` are both `true`: all three give the **same** object, so `==` works on `Class`. `getClass()` returns the *runtime* class: `pet` is declared as `Ex1Animal` but holds an `Ex1Dog`. `Class<?>` means "a `Class` of some type I don't know" (the wildcard from lesson 14).

`Class.forName` is the one frameworks lean on, because the name can come from a config file, a command-line argument or a scan of the classpath. It needs the **fully-qualified** name (lesson 18): `Class.forName("java.util.ArrayList")` works, while `Class.forName("ArrayList")` throws `java.lang.ClassNotFoundException: ArrayList`, a checked exception.

### Names, parents and interfaces

| Call | On `ArrayList` / `Ex1Dog` | Result |
|---|---|---|
| `getName()` | `ArrayList` | `java.util.ArrayList` |
| `getSimpleName()` | `ArrayList` | `ArrayList` |
| `getPackageName()` | `ArrayList` | `java.util` |
| `getSuperclass()` | `Ex1Dog` | `class Ex1Animal` |
| `getInterfaces()` | `Ex1Dog` | `[interface Ex1Greeter, interface java.lang.Comparable]` |
| `Object.class.getSuperclass()` | | `null`: the top of the tree |

Primitives and arrays have `Class` objects too: `int.class` prints as `int`, and `String[].class.getName()` is the JVM's internal name `[Ljava.lang.String;` (its simple name is `String[]`). `getInterfaces()` lists only the interfaces the class itself names, and returns plain `Class` objects, so `Comparable` appears without its `<Ex1Dog>` (erasure, lesson 14; `getGenericInterfaces()` can still read the declared type argument).

`Ex1Greeter.class.isInstance(pet)` is `true`: it is `instanceof` with the type supplied at run time.

---

## Inspecting members

From a `Class` you reach objects describing each member: `Field`, `Method`, `Constructor`, and for records `RecordComponent`. Each method parameter is described by a `Parameter`.

```mermaid
flowchart TB
    C["Class object"] --> SUP["getSuperclass()<br/>getInterfaces()"]
    C --> F["Field<br/>name, type, modifiers,<br/>get and set a value"]
    C --> M["Method<br/>name, return type,<br/>parameter types, invoke"]
    C --> K["Constructor<br/>parameter types,<br/>newInstance"]
    C --> RC["RecordComponent<br/>(records only)"]
    M --> P["Parameter<br/>type, name"]
    K --> P
    F --> AN["annotations on it"]
    M --> AN
    C --> AN
```

### `getFields` vs `getDeclaredFields`

There are two families of lookup methods, and the difference matters ([Exercise 2](../../code/part-1-core-java/20-reflection/Ex2InspectMembers.java)). `Ex2Circle extends Ex2Shape`, and each declares a mix of public, protected, package-private and private fields:

```mermaid
flowchart LR
    subgraph GF["getFields()"]
        A1["public fields of Ex2Circle"]
        A2["public fields inherited<br/>from Ex2Shape and above"]
    end
    subgraph GDF["getDeclaredFields()"]
        B1["ALL fields written in Ex2Circle:<br/>public, protected,<br/>package-private, private"]
    end
```

`getFields()` returns `PI_ISH`, `color` (from `Ex2Shape`) and `radius`. `getDeclaredFields()` returns `PI_ISH`, `id`, `label` and `radius`, private `label` included, but not `color`. The full listing is in the exercise.

The same split exists for methods (`getMethods` / `getDeclaredMethods`) and constructors (`getConstructors` / `getDeclaredConstructors`). The `getMethods()` count for `Ex2Circle` is 11: its two public methods plus nine public methods inherited from `Object` (`equals`, `hashCode`, `toString`, `getClass`, `notify`, `notifyAll` and three `wait`s). To see every field of a class *including private inherited ones*, a framework walks up with `getSuperclass()` and calls `getDeclaredFields()` at each level.

The single-item versions take a name: `getField("color")`, `getDeclaredField("label")`, and for methods also the parameter types, `getMethod("scale", double.class)`, because methods can be overloaded.

**The order is unspecified.** The Javadoc of `getDeclaredFields` and `getDeclaredMethods` says "the elements in the returned array are not sorted and are not in any particular order". It is often source order in practice, but nothing guarantees it, so every listing in this lesson sorts by name first.

### Methods, constructors and `Modifier`

A `Method` gives `getName()`, `getReturnType()`, `getParameterTypes()` and `getParameterCount()`; a `Constructor` gives the same minus the return type. Exercise 2 lists all four declared methods of `Ex2Circle`, private `describe(String, int)` included, and both constructors, `public Ex2Circle()` and `private Ex2Circle(double,java.lang.String)`.

`getModifiers()` returns an `int` with one bit per keyword. The static helpers in `java.lang.reflect.Modifier` decode it: `Modifier.isPublic(m)`, `isStatic`, `isPrivate`, `isFinal`, `isAbstract`, and `Modifier.toString(m)` for the readable form (`"public static final"`, or `""` for package-private). The `toString` of a `Method` itself shows the whole signature: `public double Ex2Circle.area()`.

---

## Creating objects and calling methods by name

Once you have a `Class`, `getDeclaredConstructor(...)` finds a constructor by its parameter types, and `newInstance(...)` calls it. `getMethod` plus `invoke` calls a method ([Exercise 3](../../code/part-1-core-java/20-reflection/Ex3CreateAndInvoke.java)):

```java
String className = "Ex3Calculator";                         // could come from a config file
Class<?> type = Class.forName(className);
Object calc = type.getDeclaredConstructor().newInstance(); // the no-arg constructor

Method add = type.getMethod("add", int.class);
add.invoke(calc, 40);                                       // same as calc.add(40)
add.invoke(calc, 2);
Object result = type.getMethod("total").invoke(calc);       // 42, boxed to Integer
type.getMethod("version").invoke(null);                     // static: no target, "1.0"
```

`invoke(target, args...)` takes the object to call the method on and the arguments as `Object...`, boxing primitives on the way in. It always returns `Object`, so a primitive result comes back boxed (`total() returned 42 (a Integer)`) and a `void` method returns `null`.

`getDeclaredConstructor().newInstance()` is exactly how frameworks create your objects, and why many of them (JPA entities, JUnit test classes, Jackson's default mode) want a no-argument constructor. The older `Class.newInstance()` is deprecated since Java 9 in favour of this form.

### The exceptions

Almost everything can fail, and most failures are **checked** exceptions sharing one parent, `ReflectiveOperationException`:

| Exception | When |
|---|---|
| `ClassNotFoundException` | `Class.forName("Ex3Calcualtor")`: no such class |
| `NoSuchMethodException` | `getMethod("subtract", int.class)`: `Ex3Calculator.subtract(int)` |
| `NoSuchFieldException` | `getField` / `getDeclaredField` with an unknown name |
| `IllegalAccessException` | the member exists but access is not allowed (next section) |
| `InstantiationException` | `newInstance` on an abstract class |
| `InvocationTargetException` | the called method or constructor itself threw |

Catching or declaring `ReflectiveOperationException` covers all six. Passing an argument of the wrong type is different: `add.invoke(calc, "forty")` throws the **unchecked** `java.lang.IllegalArgumentException: argument type mismatch`.

### `InvocationTargetException` wraps the real exception

If the method being invoked throws, `invoke` doesn't let that exception out directly. It wraps it:

```mermaid
sequenceDiagram
    participant R as reflective caller
    participant I as Method.invoke
    participant D as divideTotalBy(0)
    R->>I: invoke(calc, 0)
    I->>D: call
    D-->>I: throws ArithmeticException
    I-->>R: throws InvocationTargetException<br/>with the ArithmeticException as its cause
    Note over R: e.getCause() gives the original
```

```text
caught:   java.lang.reflect.InvocationTargetException
getCause: java.lang.ArithmeticException: / by zero
```

The wrapper has no message of its own; the useful part is always `getCause()`. The wrapping lets the caller tell "reflection failed" (the other exceptions) from "the method ran and threw" (this one). A test runner needs exactly that distinction, as the full example shows.

---

## Fields, private members and `setAccessible`

A `Field` reads and writes a value on a given object: `get(obj)` / `set(obj, value)`, plus typed versions such as `getLong` and `setInt` that skip boxing ([Exercise 4](../../code/part-1-core-java/20-reflection/Ex4FieldAccess.java)):

```java
Field owner = Ex4Account.class.getField("owner");   // a public field
owner.get(acc)                                      // "Ada"
owner.set(acc, "Grace");                            // acc is now "Grace has 100"
```

Reflection still respects access modifiers by default. A private field can be *found* with `getDeclaredField`, but `balance.get(acc)` throws `IllegalAccessException: class Ex4FieldAccess cannot access a member of class Ex4Account with modifiers "private"`.

`setAccessible(true)` switches the language access check off for that one `Field`, `Method` or `Constructor` object:

```java
balance.setAccessible(true);
balance.getLong(acc)               // 100
balance.setLong(acc, 1_000_000);   // acc is now "Grace has 1000000"
secret.setAccessible(true);
secret.invoke(acc)                 // "PIN 1234", a private method
```

That is how Hibernate fills private fields when loading an entity from the database, and how Jackson and JUnit reach non-public members. It is also plainly a way around `private`, the encapsulation from lesson 08. The class's author gets no say.

### Strong encapsulation: the JDK says no

Doing the same to a JDK class fails. `String` keeps its characters in a private field named `value`:

```java
Field value = String.class.getDeclaredField("value");   // private final byte[] java.lang.String.value
value.trySetAccessible()                                 // false
value.setAccessible(true);                               // throws
```

```text
setAccessible(true) -> java.lang.reflect.InaccessibleObjectException: Unable to make field private final byte[] java.lang.String.value accessible: module java.base does not "opens java.lang" to unnamed module @70dea4e
```

The `@70dea4e` is the identity hash of the unnamed module object and may differ from run to run. `InaccessibleObjectException` is unchecked; `trySetAccessible()` asks the same question and returns `false` instead of throwing.

The reason is the **module system** added in Java 9 (lesson 18 pointed at it). The JDK is split into modules, and `java.base` holds `java.lang`, `java.util` and the rest of the core. A module decides which packages it *exports* (public types usable at compile time and run time) and which it *opens* (private members reachable by reflection). `java.base` exports `java.lang` but doesn't open it. Code in this lesson sits in the **unnamed module**, the one for everything on the classpath.

```mermaid
flowchart TB
    U["your code<br/>(unnamed module, on the classpath)"]
    U -- "setAccessible on your own<br/>private members: allowed" --> OWN["Ex4Account.balance"]
    U -- "public API of exported packages:<br/>allowed" --> PUB["String.length()"]
    U -- "setAccessible on private<br/>JDK members: refused" --> PRIV["String.value"]
    PRIV -.- X["InaccessibleObjectException,<br/>unless the launch command says<br/>--add-opens java.base/java.lang=ALL-UNNAMED"]
```

The history, briefly:

- **Java 9–15:** modules existed, but the JDK still allowed classpath code reflective access to the internals of packages that existed in JDK 8, by default, printing an "illegal reflective access" warning.
- **Java 16** (JEP 396): the default flipped to deny.
- **Java 17** (JEP 403): the `--illegal-access` switch that could turn it back on was removed. The JDK's internals have been strongly encapsulated ever since, and Java 25 is no different.

The escape hatch that remains is explicit: the person launching the program can open a package with `--add-opens`. Run as `java --add-opens java.base/java.lang=ALL-UNNAMED -cp out Ex4FieldAccess`, Exercise 4 prints `trySetAccessible() = true` and `setAccessible(true) worked`. Libraries that still need that flag document it; in a normal application you shouldn't. A small set of critical internals, such as `sun.misc.Unsafe`, was left accessible on purpose for existing libraries; that's a topic for another day.

---

## Reading annotations, for real

Lesson 19 used `isAnnotationPresent` briefly. The full set, on any `Class`, `Field`, `Method`, `Constructor` or `Parameter`:

| Call | Returns |
|---|---|
| `isAnnotationPresent(A.class)` | `true` / `false` |
| `getAnnotation(A.class)` | the annotation object, or `null` if absent |
| `getAnnotations()` | all of them, as an array |

The annotation object implements the annotation's interface, so its elements are read by calling them like methods: `col.name()`. Only annotations with `@Retention(RetentionPolicy.RUNTIME)` are visible here. `CLASS` and `SOURCE` ones are simply not there ([Exercise 5](../../code/part-1-core-java/20-reflection/Ex5ReadingAnnotations.java)).

Exercise 5 builds a tiny Hibernate-style mapper. `@Ex5Table` names the table, `@Ex5Column` marks fields (with an optional column name), and `@Ex5Skip` excludes one:

```java
@Ex5Table("customers")
class Ex5Customer {
    @Ex5Column(name = "customer_id") int id = 7;
    @Ex5Column String email = "ada@example.org";
    @Ex5Skip @Ex5Column String password = "hunter2";
    @Ex5BuildOnly @Ex5Column String city = "London";   // @Ex5BuildOnly has CLASS retention
    String notMapped = "ignored";
}
```

The core of `toRow`:

```java
for (Field f : fields) {                                   // sorted by name
    Ex5Column col = f.getAnnotation(Ex5Column.class);
    if (col == null || f.isAnnotationPresent(Ex5Skip.class)) {
        continue;
    }
    String column = col.name().isEmpty() ? f.getName() : col.name();
    f.setAccessible(true);
    sb.append(" ").append(column).append("=").append(f.get(obj));
}
```

```text
customers: city=London email=ada@example.org customer_id=7
annotations on city: [@Ex5Column(name="")]
@Ex5BuildOnly visible? false
```

`password` is skipped, `notMapped` has no `@Ex5Column`, and `@Ex5BuildOnly` is invisible at run time because of its retention. The same applies to `@Override` (`SOURCE`), while `@Deprecated` is `RUNTIME`: `Thread.class.getMethod("stop").isAnnotationPresent(Deprecated.class)` is `true`.

This loop is, in miniature, what JPA's `@Entity` and `@Column` processing and Jackson's `@JsonProperty` handling do.

---

## Records and parameter names

### `getRecordComponents`

A record's `Class` knows it is a record, and lists its components **in declaration order**, which `getDeclaredFields` doesn't promise ([Exercise 6](../../code/part-1-core-java/20-reflection/Ex6RecordsAndParameters.java)):

```java
for (RecordComponent rc : type.getRecordComponents()) {
    Object value = rc.getAccessor().invoke(p);       // calls p.x(), p.y(), p.label()
    ...
}
```

For `new Ex6Point(3, 4, "A")` this prints `int x = 3`, `int y = 4` and `String label = A`. `getAccessor()` returns the accessor `Method`. With the component types, the canonical constructor can be found and called, which is how Jackson builds records from JSON. For a non-record, `isRecord()` is `false` and `getRecordComponents()` returns `null`.

### Parameter names need `-parameters`

`Method.getParameters()` describes each parameter. Its **type** is always available, but its **name** is only stored in the `.class` file if javac was given the `-parameters` flag. Without it, reflection makes names up:

```bash
javac -d out *.java                 # default
javac -parameters -d out *.java     # keeps parameter names
```

| `greet(String name, int times)` | plain `javac` | `javac -parameters` |
|---|---|---|
| first parameter | `String arg0` | `String name` |
| second parameter | `int arg1` | `int times` |
| `isNamePresent()` | `false` | `true` |

The record's canonical constructor is an exception: Exercise 6 prints `x y label` for its parameters under both commands, because javac records the names of a record's canonical constructor parameters anyway.

This matters for Spring. In a controller method such as `getUser(@PathVariable Long id)`, Spring matches the `{id}` in the URL to the parameter **named** `id`. With `arg0` it can't, and since Spring Framework 6.1 there is no fallback that guesses names from debug information. Projects generated by Spring Boot turn `-parameters` on in the Maven or Gradle build for you (in Maven, the Spring Boot parent POM that lesson 36 uses sets it); the alternative is spelling the name out, `@PathVariable("id")`.

---

## Why app code rarely uses reflection

Reflection trades away the compiler's help ([Exercise 7](../../code/part-1-core-java/20-reflection/Ex7CostsAndAlternatives.java)). A typo in a direct call doesn't compile:

```java
s.toUppercase()
// error: cannot find symbol
//   symbol:   method toUppercase()
//   location: variable s of type String
```

The same typo as a string compiles without complaint and fails only when that line runs:

```text
reflective: java.lang.NoSuchMethodException: java.lang.String.toUppercase()
```

| Cost | What it means |
|---|---|
| No compile-time checking | wrong names, parameter types and argument types all become run-time exceptions; renaming a method in the IDE won't update a `"name"` string |
| Everything is `Object` | `invoke` returns `Object`, so results need casts; arguments are boxed into an array |
| Slower | each `invoke` checks the arguments and access, and the JIT can optimize it less well than a plain call; lookups such as `getMethod` search the members and hand back a fresh copy on every call, which is why frameworks look things up once and cache the result |
| Breaks encapsulation | `setAccessible(true)` reads and writes `private` state, bypassing the invariants a class protects |
| Harder to follow | "find usages" in an IDE doesn't see calls made through strings |

So ordinary application code almost never needs it. Frameworks are different: their whole job is to work with classes they've never seen, so they pay the cost once at startup (scan, look up, cache) and hide it behind annotations. You write `@Test` or `@Autowired`; the framework writes the reflection.

### Alternatives, briefly

- **`java.lang.invoke.MethodHandles`**: a handle is looked up once, with its full type, and access is checked at lookup time. After that it is called like a function: `(String) h.invokeExact(s)` returns `REFLECTION`. The JIT can optimize handles well. Since JDK 18 (JEP 416), core reflection is itself implemented on top of method handles.
- **Compile-time code generation**: an annotation processor (a plug-in that javac runs) reads the annotations while compiling and writes plain Java source, so nothing is looked up at run time. Dagger (DI), MapStruct (object mapping) and Micronaut work this way, and Spring Boot's AOT processing does something similar for native images.

---

## Full example

### [`MiniTestRunner.java`](../../code/part-1-core-java/20-reflection/MiniTestRunner.java)

A tiny JUnit. The file declares a `@Check` annotation (`RUNTIME` retention, `METHOD` target, with an optional display name), a `PriceCalculator` to test, and `PriceCalculatorChecks`, a class of checks for it. One check has a wrong expectation, one triggers an exception, one is `static` (not allowed), and `helperNotACheck` has no annotation.

The runner takes the class **name** as a `String` (from `args[0]`, defaulting to `"PriceCalculatorChecks"`), so it knows nothing about the class at compile time:

```mermaid
flowchart TB
    A["Class.forName(className)"] --> B["getDeclaredMethods()<br/>keep those with @Check"]
    B --> C["sort by name<br/>(the JDK order is unspecified)"]
    C --> D{"static, or has<br/>parameters?"}
    D -- "yes" --> SK["SKIP"]
    D -- "no" --> E["new instance via<br/>getDeclaredConstructor().newInstance()"]
    E --> F["setAccessible(true), invoke"]
    F -- "returns normally" --> P["PASS"]
    F -- "InvocationTargetException" --> G{"getCause() is<br/>CheckFailed?"}
    G -- "yes" --> FL["FAIL"]
    G -- "no" --> ER["ERROR"]
```

The heart of it:

```java
Object instance = type.getDeclaredConstructor().newInstance();   // fresh per check
m.setAccessible(true);
try {
    m.invoke(instance);
    System.out.println("  PASS " + label);
    passed++;
} catch (InvocationTargetException e) {
    Throwable cause = e.getCause();                              // unwrap
    String kind = cause instanceof CheckFailed ? "FAIL" : "ERROR";
    System.out.println("  " + kind + " " + label + ": " + cause);
    failed++;
}
```

```text
Running 5 checks in PriceCalculatorChecks
  ERROR a bad percent is rejected: java.lang.IllegalArgumentException: percent out of range: 150
  FAIL discountRoundsDown: CheckFailed: expected 66 but was 67
  PASS discountTenPercent
  SKIP staticCheck: must be non-static with no parameters
  PASS total multiplies price by quantity
2 passed, 2 failed
ignored (no @Check): [assertEquals, helperNotACheck]
```

The checks run in name order (`badPercent`, `discountRoundsDown`, ...), and the label comes from `@Check("...")` when one is given. Sorting is what makes the output repeatable: `getDeclaredMethods` promises no order, and JUnit likewise uses a deterministic but intentionally non-obvious order unless told otherwise. JUnit makes the same failure/error split: an assertion failure is a *failure*, any other exception an *error* in the test. It also creates a fresh test-class instance for each test method by default, so state can't leak from one check to the next. `helperNotACheck` would throw if run, but no `@Check` means the runner never touches it. Lesson 29 uses the real JUnit.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/20-reflection/`](../../code/part-1-core-java/20-reflection/). Compile and run it from there:

```bash
cd code/part-1-core-java/20-reflection
javac -d out *.java
java -cp out MiniTestRunner
java -cp out Ex1ClassObjects      # ...and so on for each class
```

Exercise 6 is also shown compiled with `javac -parameters -d out *.java`, and Exercise 4 run with `java --add-opens java.base/java.lang=ALL-UNNAMED -cp out Ex4FieldAccess`.

### 1. `Class` objects: [`Ex1ClassObjects.java`](../../code/part-1-core-java/20-reflection/Ex1ClassObjects.java)

```text
byLiteral = class Ex1Dog
same object? true, true
getName()        = java.util.ArrayList
getSimpleName()  = ArrayList
getPackageName() = java.util
forName("ArrayList") -> java.lang.ClassNotFoundException: ArrayList
Ex1Dog superclass    = class Ex1Animal
Ex1Animal superclass = class java.lang.Object
Object superclass    = null
Ex1Dog interfaces    = [interface Ex1Greeter, interface java.lang.Comparable]
int.class        = int, isPrimitive true
String[].class   = [Ljava.lang.String; / String[]
isInterface      = true
Ex1Greeter.class.isInstance(pet) = true
```

The three ways of getting a `Class` return one shared object. `forName` needs the fully-qualified name, and `getSuperclass()` ends with `null` above `Object`.

### 2. Fields, methods, constructors and modifiers: [`Ex2InspectMembers.java`](../../code/part-1-core-java/20-reflection/Ex2InspectMembers.java)

```text
getFields() - public, including inherited:
  PI_ISH from Ex2Circle
  color from Ex2Shape
  radius from Ex2Circle
getDeclaredFields() - every field declared in Ex2Circle itself:
  double  PI_ISH  mods="public static final" public? true  static? true
  int     id      mods=""                   public? false static? false
  String  label   mods="private"            public? false static? false
  double  radius  mods="public"             public? true  static? false
getDeclaredMethods():
  public double area params=[] count=0
  private String describe params=[class java.lang.String, int] count=2
  public void scale params=[double] count=1
  static Ex2Circle unit params=[] count=0
getMethods() count (public, incl. Object's): 11
getDeclaredConstructors():
  public Ex2Circle()
  private Ex2Circle(double,java.lang.String)
toString: public double Ex2Circle.area()
```

`getFields` brings in the inherited public `color` but hides the private `label`; `getDeclaredFields` shows every field of `Ex2Circle` and nothing inherited. Package-private shows up as an empty modifier string.

### 3. `newInstance`, `invoke` and their exceptions: [`Ex3CreateAndInvoke.java`](../../code/part-1-core-java/20-reflection/Ex3CreateAndInvoke.java)

```text
  (Ex3Calculator constructor runs)
created: Ex3Calculator
total() returned 42 (a Integer)
version() = 1.0
getMethod("subtract") -> java.lang.NoSuchMethodException: Ex3Calculator.subtract(int)
forName(typo) -> java.lang.ClassNotFoundException: Ex3Calcualtor
invoke with a String -> java.lang.IllegalArgumentException: argument type mismatch
divideTotalBy(6) = 7
caught:   java.lang.reflect.InvocationTargetException
getCause: java.lang.ArithmeticException: / by zero
the ReflectiveOperationException family:
  ClassNotFoundException extends ReflectiveOperationException
  NoSuchMethodException extends ReflectiveOperationException
  NoSuchFieldException extends ReflectiveOperationException
  IllegalAccessException extends ReflectiveOperationException
  InstantiationException extends ReflectiveOperationException
  InvocationTargetException extends ReflectiveOperationException
```

The object is built and driven entirely from strings. Lookup mistakes are checked `ReflectiveOperationException`s, a bad argument type is an unchecked `IllegalArgumentException`, and the `ArithmeticException` from inside the method arrives wrapped.

### 4. Private fields and strong encapsulation: [`Ex4FieldAccess.java`](../../code/part-1-core-java/20-reflection/Ex4FieldAccess.java)

```text
owner.get(acc) = Ada
after set: Grace has 100
balance.get -> class Ex4FieldAccess cannot access a member of class Ex4Account with modifiers "private"
balance.getLong(acc) = 100
after setLong: Grace has 1000000
secret() = PIN 1234
found: private final byte[] java.lang.String.value
trySetAccessible() = false
setAccessible(true) -> java.lang.reflect.InaccessibleObjectException: Unable to make field private final byte[] java.lang.String.value accessible: module java.base does not "opens java.lang" to unnamed module @70dea4e
```

`setAccessible(true)` unlocks private members of the program's own classes, but not of `java.base`, which doesn't open `java.lang`. The `@70dea4e` may differ between runs. With `--add-opens java.base/java.lang=ALL-UNNAMED` on the `java` command, the last two lines become `trySetAccessible() = true` and `setAccessible(true) worked`.

### 5. Reading annotations: [`Ex5ReadingAnnotations.java`](../../code/part-1-core-java/20-reflection/Ex5ReadingAnnotations.java)

```text
customers: city=London email=ada@example.org customer_id=7
annotations on city: [@Ex5Column(name="")]
@Ex5BuildOnly visible? false
annotation object: @Ex5Column(name="customer_id")
its type: Ex5Column, name() = customer_id
Thread.stop deprecated? true
annotations on Ex5Customer.toString: 0 (@Override has SOURCE retention)
```

The mapper is driven only by annotations: table name, column names, a skipped field. An annotation's `toString` shows default values too (`name=""`), and `CLASS`- or `SOURCE`-retention annotations don't exist as far as reflection is concerned.

### 6. Records and parameter names: [`Ex6RecordsAndParameters.java`](../../code/part-1-core-java/20-reflection/Ex6RecordsAndParameters.java)

Compiled with plain `javac -d out *.java`:

```text
isRecord() = true, superclass = java.lang.Record
  int x = 3
  int y = 4
  String label = A
copy: Ex6Point[x=30, y=40, label=B]
isRecord of String: false, components: null
greet param: String arg0  (name in class file? false)
greet param: int arg1  (name in class file? false)
x y label <- record constructor params
```

Compiled with `javac -parameters -d out *.java`, everything is the same except the two `greet` lines:

```text
greet param: String name  (name in class file? true)
greet param: int times  (name in class file? true)
```

Record components come back in order with working accessors. An ordinary method's parameter names exist at run time only with `-parameters`; the record's canonical constructor keeps them either way.

### 7. Costs and `MethodHandles`: [`Ex7CostsAndAlternatives.java`](../../code/part-1-core-java/20-reflection/Ex7CostsAndAlternatives.java)

```text
direct:     REFLECTION
reflective: java.lang.NoSuchMethodException: java.lang.String.toUppercase()
reflective: REFLECTION
charAt.invoke(s, "0") -> argument type mismatch
handle:     REFLECTION  type (String)String
handle typo -> no such method: java.lang.String.toUppercase()String/invokeVirtual
```

The typo that javac rejects in a direct call (the real error is kept in a comment in the file) only fails at run time through reflection. A `MethodHandle` is still looked up by name, but it carries its exact type, `(String)String`, and `invokeExact` calls it with that type and no argument array.

## Recap

- Reflection lets code inspect and use classes at run time. It is how JUnit, Spring, Jackson and Hibernate work with classes they've never seen; C# has the same idea in attributes plus `System.Reflection`.
- Every type has one `Class` object: `Foo.class`, `obj.getClass()` (the runtime class) or `Class.forName("fully.qualified.Name")`. It gives `getName`, `getSimpleName`, `getSuperclass` and `getInterfaces`.
- `getFields`/`getMethods` return public members including inherited ones; `getDeclaredFields`/`getDeclaredMethods` return everything declared in that class only. Their order is unspecified, so sort when order matters. `Modifier` decodes `getModifiers()`.
- `getDeclaredConstructor(...).newInstance(...)` creates objects; `getMethod(name, types).invoke(target, args)` calls methods (target `null` for static). Failures are checked `ReflectiveOperationException`s, and an exception thrown by the called method arrives wrapped in `InvocationTargetException`, unwrapped with `getCause()`.
- `Field.get`/`set` read and write values. `setAccessible(true)` opens private members of your own classes, but JDK internals throw `InaccessibleObjectException`: strongly encapsulated by default since JDK 16, with no global switch since JDK 17, only `--add-opens`.
- `getAnnotation`, `isAnnotationPresent` and `getAnnotations` read `RUNTIME`-retention annotations, and their elements are read like methods.
- Records expose `getRecordComponents()` in declaration order. Method parameter names are `arg0`, `arg1`... unless compiled with `-parameters`, which Spring relies on.
- Reflection gives up compile-time checking, speed and encapsulation, so application code rarely uses it. `MethodHandles` and compile-time code generation are the alternatives frameworks reach for.

---

<!-- nav -->
[← 19 — Annotations (built-in, custom, retention)](19-annotations.md) · [📋 Roadmap](../ROADMAP.md) · [21 — Nested, inner & anonymous classes →](21-nested-inner-and-anonymous-classes.md)
<!-- /nav -->
