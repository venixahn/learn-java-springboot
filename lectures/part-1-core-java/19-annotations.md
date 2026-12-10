# 19 — Annotations

<!-- nav -->
[← 18 — Packages, imports & access modifiers](18-packages-imports-and-access-modifiers.md) · [📋 Roadmap](../ROADMAP.md) · [20 — Reflection (how frameworks read your code) →](20-reflection.md)
<!-- /nav -->

> **Goal:** Read and write annotations: use the built-in ones the compiler checks, declare your own with `@interface`, choose a retention and target, and understand that an annotation does nothing until the compiler, a tool or a framework reads it.

## What an annotation is

An **annotation** is a piece of metadata attached to a declaration: a label with optional values. You have already written one: `@Override` in lesson 09.

```java
@Override
public String toString() { return "Point"; }
```

`@Override` doesn't change what `toString` does; the compiled method is the same with or without it. It is a note to the compiler: "this method is meant to override something; tell me if it doesn't."

That is the rule for every annotation: **an annotation is passive data**. Something else has to read it and decide what to do. There are three kinds of reader:

- the **compiler** itself (`@Override`, `@FunctionalInterface`, `@Deprecated`);
- **annotation processors**, plug-ins that run inside `javac` and can generate code;
- **frameworks** at run time, which look at your classes and react to what they find (Spring, JUnit, Jackson, Hibernate).

### "In TypeScript we call them decorators, right?"

They look alike (`@Something` above a class or method) but they work differently:

| | TypeScript decorator | Java annotation | C# attribute |
|---|---|---|---|
| What it is | a **function** | a **data record** | a data record (a class) |
| When it does something | runs when the class is defined | never by itself | never by itself |
| Can it change the target? | yes: it can wrap or replace the method or class it decorates | no; it is only read | no; it is only read |
| Who acts on it | the decorator function itself | the compiler, an annotation processor, or code using reflection | the compiler, source generators, or code using reflection |

A TS decorator such as `@log` *is* code: TypeScript calls the `log` function with the method, and whatever function `log` returns becomes the method. A Java annotation such as `@Log` is closer to a sticky note: it is stored with the method, and if nothing ever looks for it, nothing happens. **C# attributes** are the closest equivalent of Java annotations: both are passive metadata, read through reflection.

The line blurs in practice: NestJS and Angular often use decorators mainly to *record* metadata for the framework to read later, which is the Java model.

```mermaid
flowchart LR
    subgraph TS["TypeScript"]
        T1["@log on a method"] --> T2["log() runs when<br/>the class is defined"]
        T2 --> T3["the method is replaced<br/>by a wrapped version"]
    end
    subgraph JV["Java"]
        J1["@Log on a method"] --> J2["stored as data<br/>with the method"]
        J2 --> J3{"does anything<br/>look for it?"}
        J3 -- "no" --> J4["nothing happens"]
        J3 -- "yes: compiler, processor,<br/>or framework" --> J5["the READER<br/>decides what to do"]
    end
```

---

## Syntax and placement

An annotation is `@` plus the name of an annotation interface, optionally followed by values in parentheses. It goes in front of a declaration, usually on its own line, and several may be stacked:

```java
@Deprecated
@SuppressWarnings("unused")
public static void helper() {}
```

Annotations count as **modifiers**, so `public @Note("x") static void helper()` is legal, though unusual. Most kinds of declaration can be annotated ([Exercise 1](../../code/part-1-core-java/19-annotations/Ex1Placement.java)):

```java
@Note("on a class")
public class Ex1Placement {
    @Note("on a field")       private int count;
    @Note("on a constructor") Ex1Placement() {}

    @Note("on a method")
    void greet(@Note("on a parameter") String name) {
        @Note("on a local variable")
        String message = "Hello, " + name;
    }
}
```

Records, enums, enum constants, interfaces, packages (in a `package-info.java` file) and modules can be annotated as well.

**Type-use annotations** (Java 8+) are a separate, less common kind. They annotate a *use* of a type rather than a declaration, so they can appear inside generics, casts and `throws` clauses: `List<@NonEmpty String>`. Checker tools use them (the `@Nullable` from lesson 17 is often one); you will rarely write your own.

---

## Built-in annotations the compiler reads

`java.lang` has five annotations, all available without an import.

| Annotation | Put it on | What `javac` does with it |
|---|---|---|
| `@Override` | a method | error if the method doesn't override or implement anything |
| `@FunctionalInterface` | an interface | error if it doesn't have exactly one abstract method |
| `@Deprecated` | almost anything | warns code that **uses** the element |
| `@SuppressWarnings("...")` | a declaration | hides the named kinds of warning inside it |
| `@SafeVarargs` | a varargs method or constructor | hides "heap pollution" warnings about a generic varargs parameter |

### `@Override`

The classic mistake: writing `equals` with your own type as the parameter. That is an **overload**, not an override, and `List.contains`, `HashSet` and friends call `equals(Object)`, so they never see it ([Exercise 2](../../code/part-1-core-java/19-annotations/Ex2CompilerChecks.java)):

```java
public boolean equals(Ex2BadPoint other) { ... }   // compiles, silently unused

bad.contains(new Ex2BadPoint(1, 2))   // false, although an equal point is in the list
```

With `@Override` on it, the same mistake can't compile:

```text
Ex2CompilerChecks.java:30: error: method does not override or implement a method from a supertype
    @Override
    ^
```

With an `Object` parameter, `good.contains(...)` is `true`. `@Override` is never required, but it turns a silent bug into a compile error.

### `@FunctionalInterface`

Lesson 15 defined a functional interface as one with exactly one abstract method; default and static methods don't count. Any such interface works with lambdas, annotated or not. The annotation only asks the compiler to **enforce** the rule, so nobody adds a second abstract method later by accident:

```text
Ex2CompilerChecks.java:54: error: Unexpected @FunctionalInterface annotation
@FunctionalInterface
^
  Ex2Discount is not a functional interface
    multiple non-overriding abstract methods found in interface Ex2Discount
```

The error points at the interface itself, so it fires even before any lambda uses it.

### `@Deprecated`

`@Deprecated` marks an API that callers should stop using. Since Java 9 it has two optional elements: `since` (a version string) and `forRemoval` (`true` means "this will be deleted"). The Javadoc tag `@deprecated` (lower case, inside `/** */`) is a separate thing that explains *why* and what to use instead; good code has both ([Exercise 3](../../code/part-1-core-java/19-annotations/Ex3Deprecation.java)):

```java
/** @deprecated since 2.0; use {@link #total(int...)} instead. */
@Deprecated(since = "2.0")
static int sum(int a, int b) { ... }

/** @deprecated will be removed; use {@link #total(int...)} instead. */
@Deprecated(since = "2.0", forRemoval = true)
static int add(int a, int b) { ... }
```

The two levels get different treatment. A call to a `forRemoval` element warns in full by default; a plain deprecated call only produces a summary note:

```text
Ex3Deprecation.java:49: warning: [removal] add(int,int) in Ex3OldApi has been deprecated and marked for removal
        int b = Ex3OldApi.add(1, 2);
                         ^
Note: Ex3Deprecation.java uses or overrides a deprecated API.
Note: Recompile with -Xlint:deprecation for details.
Note: Ex3Deprecation.java uses unchecked or unsafe operations.
Note: Recompile with -Xlint:unchecked for details.
1 warning
```

Compiling with `-Xlint:deprecation` turns the note into a full warning:

```text
Ex3Deprecation.java:48: warning: [deprecation] sum(int,int) in Ex3OldApi has been deprecated
        int a = Ex3OldApi.sum(1, 2);
                         ^
```

Warnings aren't errors: the class files are still written. They appear where the element is **used**, except inside its own top-level class, so the exercise keeps the old API in a separate class.

### `@SuppressWarnings`

`@SuppressWarnings` takes one or more warning names and hides those warnings inside the annotated declaration. The names are the `-Xlint` keys, such as `"deprecation"`, `"removal"`, `"unchecked"` and `"rawtypes"`; `javac --help-lint` lists them all. `javac` ignores names it doesn't know, such as `"unused"`, which is meant for IDEs.

```java
@SuppressWarnings({"deprecation", "removal"})   // an array: several names
static void callOldApi() { ... }

@SuppressWarnings("unchecked")                  // on one local variable
List<String> names = (List<String>) fromSomewhere;
```

Put it on the **smallest** declaration that works (a local variable rather than a method, a method rather than a class), and only once you have checked that the warning really is harmless. Without it, `-Xlint:unchecked` reports that cast as `warning: [unchecked] unchecked cast`.

### `@SafeVarargs`, briefly

Java can't fully check an array of a generic type, so a generic varargs method gets `Possible heap pollution from parameterized vararg type List<? extends T>` at its declaration and `unchecked generic array creation ...` at every call. `@SafeVarargs` promises the method only reads the array, and silences both. It is allowed only on constructors and on methods that can't be overridden (`static`, `final`, `private`); `List.of(E...)` carries it.

---

## Declaring your own annotation

An annotation interface is declared with `@interface`. Its "methods" are **elements**: each one has a type and a name, takes no parameters, and may have a `default`:

```java
@interface Ex4Info {
    String author();                                  // required
    int version() default 1;
    Ex4Level level() default Ex4Level.NORMAL;         // an enum
    Class<?> handler() default Object.class;
    Ex4Contact contact() default @Ex4Contact(name = "nobody");  // another annotation
    String[] tags() default {};
}
```

Using it, you give values as `name = value` pairs, in any order, and may leave out any element that has a default ([Exercise 4](../../code/part-1-core-java/19-annotations/Ex4CustomAnnotation.java)):

```java
@Ex4Info(author = "Ada")
void defaultsOnly() {}

@Ex4Info(author = "Linus", version = 3, level = Ex4Level.HIGH,
         handler = String.class,
         contact = @Ex4Contact(name = "Linus", email = "linus@kernel.example"),
         tags = {"core", "fast"})
void everything() {}
```

An annotation interface is a special interface (`Ex4Info.class.isInterface()` is `true`); read at run time, an annotation is an object whose element methods return the values. Printed, with defaults filled in:

```text
defaultsOnly: @Ex4Info(handler=java.lang.Object.class, version=1, level=NORMAL, tags={}, contact=@Ex4Contact(email="", name="nobody"), author="Ada")
```

The order of the elements in this `toString` isn't the declaration order and isn't specified, so don't rely on it.

### Shorthands

| Written | Means | Rule |
|---|---|---|
| `@Ex4Marker` | `@Ex4Marker()` | a **marker** annotation has no elements, or all have defaults |
| `@Ex4Label("shorthand")` | `@Ex4Label(value = "shorthand")` | only for an element named exactly `value`, and only when it is the only one given |
| `@Ex4Info(author = "Grace", tags = "single")` | `tags = {"single"}` | a one-element array needs no braces |

With two elements, `value =` is needed again: `@Ex4Label(value = "v2", visible = false)`. That's why so many annotations call their main element `value`: `@SuppressWarnings("unchecked")`, `@Retention(RUNTIME)`, Spring's `@GetMapping("/books")`.

### Allowed element types, and constant values

Element values are baked into the class file by the compiler, so both the types and the values are restricted:

- **types:** primitives, `String`, `Class` (optionally `Class<?>` or `Class<? extends X>`), enums, other annotations, and one-dimensional arrays of any of these;
- **values:** constant expressions (literals, `static final` primitive or `String` constants), class literals like `X.class`, enum constants, nested annotations, or `{...}` arrays of these, and **never `null`**. That's why "no value" defaults are things like `""`, `{}` or `Object.class`.

Anything else, such as `Object`, `Integer` or `List<String>`, is rejected once per bad element:

```text
Ex4Bad.java:1: error: invalid type for annotation interface element
@interface Ex4Bad { Object data(); Integer count(); java.util.List<String> names(); }
                    ^
```

The other common mistakes, all from Exercise 4's comments:

| Written | javac says |
|---|---|
| `@Ex4Label(null)` | `error: element value must be a constant expression` |
| `@Ex4Label(someField)`, a non-`final` field | `error: element value must be a constant expression` |
| `@Ex4Info` | `error: annotation @Ex4Info is missing a default value for the element 'author'` |
| `@Ex4Info(author = "Ada", colour = "red")` | `error: cannot find symbol`, `symbol: method colour()` |

---

## Meta-annotations

Annotations placed on an annotation interface are **meta-annotations**. They live in `java.lang.annotation` and need an import.

| Meta-annotation | Controls | Without it |
|---|---|---|
| `@Retention` | how long it is kept: `SOURCE`, `CLASS`, `RUNTIME` | `CLASS` |
| `@Target` | which kinds of element it may go on | any declaration (not type uses) |
| `@Documented` | whether Javadoc shows it | not shown |
| `@Inherited` | whether a **class** annotation applies to subclasses | not inherited |
| `@Repeatable` | whether it may appear twice on one element | only once |

### `@Retention`: how long it lives

| Policy | Kept in source | Written to `.class` | Visible to running code | Built-in examples |
|---|---|---|---|---|
| `SOURCE` | yes | no | no | `@Override`, `@SuppressWarnings` |
| `CLASS` (default) | yes | yes | no | (rare in practice) |
| `RUNTIME` | yes | yes | yes | `@Deprecated`, `@FunctionalInterface` |

```mermaid
flowchart LR
    SRC["Foo.java<br/>SOURCE, CLASS<br/>and RUNTIME"] -- "javac drops<br/>SOURCE" --> CF["Foo.class<br/>CLASS<br/>and RUNTIME"]
    CF -- "class loaded" --> JVM["running program<br/>only RUNTIME exposed"]
    SRC -.-> R1["read by the compiler<br/>and annotation processors"]
    CF -.-> R2["read by bytecode tools"]
    JVM -.-> R3["read by frameworks<br/>via reflection"]
```

[Exercise 5](../../code/part-1-core-java/19-annotations/Ex5Retention.java) puts one annotation of each policy on the same class and asks at run time which ones are there:

```text
SOURCE  visible at run time? false
CLASS   visible at run time? false
default visible at run time? false
RUNTIME visible at run time? true
```

`javap -v` (`javap` was lesson 01) shows where the `CLASS` ones went. They are in the class file, in a separate attribute the JVM doesn't expose to running code; the `SOURCE` one is gone:

```text
RuntimeVisibleAnnotations:
  0: #101()
    Ex5Runtime
RuntimeInvisibleAnnotations:
  0: #103()
    Ex5Class
  1: #104()
    Ex5NoRetention
```

**`RUNTIME` is the policy frameworks need.** Spring finds `@Component` classes and JUnit finds `@Test` methods while the program runs. Forget `@Retention(RetentionPolicy.RUNTIME)` on your own annotation and everything compiles, but reflection finds nothing. `SOURCE` suits the compiler and processors; `CLASS` is mostly for bytecode tools.

### `@Target`: where it may go

`@Target` takes one or more `ElementType` constants: `TYPE` (class, interface, enum, record), `FIELD`, `METHOD`, `PARAMETER`, `CONSTRUCTOR`, `LOCAL_VARIABLE`, `ANNOTATION_TYPE`, `PACKAGE`, `RECORD_COMPONENT`, `TYPE_USE` and a few more. Using an annotation anywhere else is an error. [Exercise 6](../../code/part-1-core-java/19-annotations/Ex6MetaAnnotations.java) declares `Ex6Endpoint` with `@Target(ElementType.METHOD)`; putting it on a class gives:

```text
Ex6MetaAnnotations.java:101: error: annotation interface not applicable to this kind of declaration
@Ex6Endpoint("/x")
^
```

### `@Inherited` and `@Documented`

`@Inherited` makes a class-level annotation show up on subclasses too (in Exercise 6, `isAnnotationPresent` finds the parent's `@Ex6Audited` on a subclass with no annotations of its own). It is inherited only from a superclass: an `@Inherited` annotation on a method is ignored, and one on an interface is not picked up by implementing classes. `@Documented` affects only Javadoc: without it, the generated docs of an annotated class don't mention the annotation.

### `@Repeatable`

An annotation can normally appear only once per element. `@Repeatable` lifts that, but it needs a **container** annotation whose `value()` is an array of the repeatable one. The compiler wraps the repeats in the container for you:

```java
@Repeatable(Ex6Tags.class)
@interface Ex6Tag { String value(); }

@interface Ex6Tags { Ex6Tag[] value(); }

@Ex6Tag("fast")
@Ex6Tag("experimental")
class Ex6Tagged {}
```

Without `@Repeatable`, the second use is rejected with `error: Ex6Tag is not a repeatable annotation interface`.

```mermaid
flowchart LR
    W["written:<br/>@Ex6Tag(#quot;fast#quot;)<br/>@Ex6Tag(#quot;experimental#quot;)"] -- "javac wraps them" --> S["stored:<br/>@Ex6Tags with an array<br/>of both Ex6Tag values"]
    S --> G1["getAnnotationsByType(Ex6Tag)<br/>both tags"]
    S --> G2["getAnnotation(Ex6Tag)<br/>null"]
    S --> G3["getAnnotation(Ex6Tags)<br/>the container"]
```

The trap is the middle case: with two tags, `getAnnotation(Ex6Tag.class)` returns `null`, because what is stored is the container. A single `@Ex6Tag("solo")` is stored as itself, with no container. `getAnnotationsByType` handles both cases, so use it for repeatable annotations.

---

## Reading an annotation at run time: a peek

Reading annotations from running code uses **reflection**: the `Class` object of a type (`Foo.class`, which lesson 18's exercises already used) and its `Method`, `Field` and `Constructor` objects. Lesson 20 covers reflection properly; here, three methods are enough:

| Call | Returns |
|---|---|
| `x.isAnnotationPresent(A.class)` | `true` if `x` carries a `RUNTIME` annotation `A` |
| `x.getAnnotation(A.class)` | that annotation (call its elements like methods), or `null` |
| `x.getAnnotationsByType(A.class)` | an array of all `A`s, repeated ones included (may be empty) |

`x` is a `Class`, `Method`, `Field`, `Constructor` or `Parameter`:

```java
Ex4Info info = Ex4CustomAnnotation.class.getDeclaredMethod("everything")
        .getAnnotation(Ex4Info.class);
info.author()        // "Linus"
info.tags().length   // 2
```

Only `RUNTIME` annotations can be found this way, built-ins included: in Exercise 5, `@Override` on `toString()` is not found (`SOURCE`), while `@Deprecated` is (`RUNTIME`).

Declaration annotations (like `@Ex1Note`) on **local variables** are never stored in the class file, whatever their retention, so only the compiler and annotation processors ever see them. Exercise 1 reads its `@Ex1Note` back from the class, field, constructor, method and parameter, but has no way to reach the local variable's.

---

## Who reads annotations

```mermaid
flowchart TB
    A["an annotation<br/>in your code"] --> C["javac itself<br/>Override, FunctionalInterface,<br/>Deprecated, SuppressWarnings"]
    A --> P["annotation processors<br/>during compilation<br/>e.g. Lombok, MapStruct"]
    A --> F["frameworks at run time<br/>via reflection<br/>e.g. JUnit, Spring"]
    C --> C2["errors and warnings"]
    P --> P2["generated source files"]
    F --> F2["run tests, create objects,<br/>route web requests"]
```

- **The compiler** handles the `java.lang` annotations, as above.
- **Annotation processors** are plug-ins that `javac` runs while compiling. They read annotations (often `SOURCE` or `CLASS` ones) and typically generate new source files: **MapStruct** generates object-to-object mapping code from a `@Mapper` interface, and **Lombok** generates getters, constructors and more from `@Getter` and friends. (Lombok goes beyond the standard processor API: it hooks into `javac`'s internals to change the class being compiled.) Build tools set processors up (lessons 27–28).
- **Frameworks** scan your classes while the program runs and act on `RUNTIME` annotations. JUnit runs every method marked `@Test` (lesson 29). Spring creates and connects objects marked `@Component` and `@Autowired` (lesson 33), and sends web requests to methods marked `@GetMapping` (lesson 34). Spring also uses meta-annotations heavily: `@RestController` is itself annotated with `@Controller` and `@ResponseBody`.

Your code doesn't call these frameworks; they find your code by its annotations.

---

## Full example

### [`AnnotationReport.java`](../../code/part-1-core-java/19-annotations/AnnotationReport.java)

A tiny "TODO report" tool: a framework in miniature. It declares `@ReportOwner("team")` for classes (with an optional `contact`), a repeatable `@ReportTodo("text")` for methods (with a `priority` enum defaulting to `NORMAL`) and its container `@ReportTodos`, all `RUNTIME`; plus `@ReportDraft`, a `SOURCE` marker for human readers. Three service classes with empty methods carry them:

```java
@ReportOwner(value = "billing", contact = "billing@example.org")
class ReportInvoiceService {
    @ReportTodo(value = "validate tax ids", priority = ReportPriority.HIGH)
    @ReportTodo(value = "cache exchange rates", priority = ReportPriority.LOW)
    void createInvoice() {}
    ...
}
```

`main` takes the three classes, reads `getAnnotation(ReportOwner.class)` from each (`null` means "flag it"), sorts each class's methods by name (`getDeclaredMethods()` has no fixed order), and collects every `getAnnotationsByType(ReportTodo.class)` into an `EnumMap` of counts:

```mermaid
flowchart LR
    CL["a list of three classes"] --> O{"getAnnotation<br/>ReportOwner"}
    O -- "found" --> OW["print the owner"]
    O -- "null" --> UN["print NO OWNER,<br/>add to the unowned list"]
    OW --> M["each method,<br/>sorted by name"]
    UN --> M
    M --> T["getAnnotationsByType<br/>ReportTodo"]
    T --> P["print one line per TODO,<br/>count it by priority"]
```

```text
== ReportInvoiceService  (owner: billing, billing@example.org)
   createInvoice  [HIGH  ] validate tax ids
   createInvoice  [LOW   ] cache exchange rates
   sendReminder   [NORMAL] use the new mail template
== ReportMailService  (owner: platform)
   send           [HIGH  ] retry on timeout
== ReportLegacyExport  (NO OWNER)
   exportCsv      [NORMAL] delete after the 2027 migration

TODOs: 5 {HIGH=2, NORMAL=2, LOW=1}
classes without an owner: [ReportLegacyExport]
@ReportDraft seen on ReportMailService? false
```

The two `@ReportTodo`s on `createInvoice` come back in source order from their container; `cancelInvoice` has none, so its empty array prints nothing. The `EnumMap` prints in enum order. `@ReportDraft` is in the source of `ReportMailService` but, being `SOURCE`, never reaches the running program. The `printf` only pads strings, so the output doesn't depend on the locale.

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/19-annotations/`](../../code/part-1-core-java/19-annotations/). Compile and run it from there:

```bash
cd code/part-1-core-java/19-annotations
javac -d out *.java
java -cp out AnnotationReport
java -cp out Ex1Placement      # ...and so on for each class
```

### 1. Where annotations go: [`Ex1Placement.java`](../../code/part-1-core-java/19-annotations/Ex1Placement.java)

```text
Hello, Ada
[Ada, Linus]
class:       on a class
field:       on a field
constructor: on a constructor
method:      on a method
parameter:   on a parameter
helper has 2 run-time annotations (@SuppressWarnings is not kept)
```

An annotation with no `@Target` goes on six kinds of declaration and comes back at run time from all but the local variable. `helper()` keeps `@Deprecated` and `@Ex1Note`, not the `SOURCE`-retention `@SuppressWarnings`.

### 2. `@Override` and `@FunctionalInterface`: [`Ex2CompilerChecks.java`](../../code/part-1-core-java/19-annotations/Ex2CompilerChecks.java)

```text
bad.contains(equal point)  = false
good.contains(equal point) = true
10% off 1000 = 900, twice = 810
round 1234 = 1230
```

The `equals(Ex2BadPoint)` overload is silently ignored by `List.contains`; the comments show the error `@Override` gives for it. `Ex2Rounder` works with lambdas without `@FunctionalInterface`.

### 3. Deprecation and warnings: [`Ex3Deprecation.java`](../../code/part-1-core-java/19-annotations/Ex3Deprecation.java)

```text
old sum = 3, old add = 3, new total = 3
names = [Ada, Linus]
merged = [a, b, c]
@java.lang.Deprecated(forRemoval=true, since="2.0")
since = 2.0, forRemoval = true
total() deprecated? false
```

The folder compiles with no warnings because `@SuppressWarnings` and `@SafeVarargs` cover each one; the comments hold the full warnings without them, with and without `-Xlint`. `@Deprecated` is `RUNTIME`, so its `since` and `forRemoval` can be read back while the program runs.

### 4. Custom annotations: [`Ex4CustomAnnotation.java`](../../code/part-1-core-java/19-annotations/Ex4CustomAnnotation.java)

```text
defaultsOnly: @Ex4Info(handler=java.lang.Object.class, version=1, level=NORMAL, tags={}, contact=@Ex4Contact(email="", name="nobody"), author="Ada")
everything: @Ex4Info(handler=java.lang.String.class, version=3, level=HIGH, tags={"core", "fast"}, contact=@Ex4Contact(email="linus@kernel.example", name="Linus"), author="Linus")
oneTag: @Ex4Info(handler=java.lang.Object.class, version=1, level=NORMAL, tags={"single"}, contact=@Ex4Contact(email="", name="nobody"), author="Grace")
shorthand: @Ex4Label(visible=true, value="shorthand")
longhand: @Ex4Label(visible=false, value="v2")
marked: @Ex4Marker()
author = Linus, level = HIGH, tags.length = 2, contact = Linus
annotationType = Ex4Info, is an interface? true
```

Defaults fill in whatever a use leaves out, and `PREFIX + "2"` is accepted because `PREFIX` is a constant. The header lists the errors for bad types, `null`, and missing or misspelt elements.

### 5. Retention: [`Ex5Retention.java`](../../code/part-1-core-java/19-annotations/Ex5Retention.java)

```text
SOURCE  visible at run time? false
CLASS   visible at run time? false
default visible at run time? false
RUNTIME visible at run time? true
all run-time annotations on the class: 1
@Override on toString()?  false
@Deprecated on old()?     true
Override   retention: SOURCE
Deprecated retention: RUNTIME
Ex5Runtime retention: RUNTIME
```

Four annotations sit on one class, and only the `RUNTIME` one is visible to running code; leaving out `@Retention` means `CLASS`. The `@Retention` on `Override` and `Deprecated` can itself be read, because `@Retention` is `RUNTIME`.

### 6. Meta-annotations: [`Ex6MetaAnnotations.java`](../../code/part-1-core-java/19-annotations/Ex6MetaAnnotations.java)

```text
endpoint on status(): /status
child has @Ex6Audited (inherited)? true
child has @Ex6Owned (not inherited)? false
child's own annotations: 0
getAnnotationsByType(Ex6Tag): [@Ex6Tag("fast"), @Ex6Tag("experimental")]
getAnnotation(Ex6Tag):  null
getAnnotation(Ex6Tags): @Ex6Tags({@Ex6Tag("fast"), @Ex6Tag("experimental")})
used once, getAnnotation(Ex6Tag): @Ex6Tag("solo")
@Ex6Audited is @Documented? true
```

The subclass appears to carry the `@Inherited` annotation but not the other one, and has none of its own. Two `@Ex6Tag`s are stored inside an `@Ex6Tags` container, so only `getAnnotationsByType` finds them in both the repeated and the single case. The header has the `@Target` and missing-`@Repeatable` errors.

## Recap

- An annotation is passive metadata on a declaration. It does nothing by itself; the compiler, an annotation processor or a framework has to read it. TS decorators are functions that run and can replace their target; C# attributes are the closest match to Java annotations.
- Annotations go on classes, fields, constructors, methods, parameters, local variables and more; type-use annotations (`List<@NonEmpty String>`) annotate uses of types.
- `@Override` (error if nothing is overridden) and `@FunctionalInterface` (error unless there is exactly one abstract method) turn silent mistakes into compile errors.
- `@Deprecated(since = ..., forRemoval = ...)` warns callers: `forRemoval` warnings show by default, plain deprecation needs `-Xlint:deprecation`. `@SuppressWarnings("name")` hides named warnings on the smallest scope; `@SafeVarargs` covers generic varargs.
- `@interface` declares an annotation. Elements may have defaults; their types are limited to primitives, `String`, `Class`, enums, annotations and arrays of these; values must be constants, never `null`. An element named `value` can be set without its name when it is alone.
- Meta-annotations: `@Retention` (`SOURCE`, `CLASS` by default, `RUNTIME`), `@Target`, `@Documented`, `@Inherited` (class annotations only) and `@Repeatable` (needs a container; read with `getAnnotationsByType`).
- Only `RUNTIME` annotations are visible to running code through `isAnnotationPresent` and `getAnnotation`. That is why framework annotations such as JUnit's `@Test` (lesson 29) and Spring's `@Component`, `@Autowired` and `@GetMapping` (lessons 33–34) are `RUNTIME`. Reflection itself is lesson 20.

---

<!-- nav -->
[← 18 — Packages, imports & access modifiers](18-packages-imports-and-access-modifiers.md) · [📋 Roadmap](../ROADMAP.md) · [20 — Reflection (how frameworks read your code) →](20-reflection.md)
<!-- /nav -->
