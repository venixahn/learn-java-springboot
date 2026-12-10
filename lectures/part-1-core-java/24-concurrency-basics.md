# 24 — Concurrency basics (threads, executors, virtual threads)

<!-- nav -->
[← 23 — File I/O (`java.nio.file`) & console input](23-file-io-and-console-input.md) · [📋 Roadmap](../ROADMAP.md) · [25 — JDK, JVM & classpath in depth (memory, garbage collection) →](../part-2-ecosystem/25-jvm-and-classpath-in-depth.md)
<!-- /nav -->

> **Goal:** Start threads and wait for them, see why shared counters lose updates and fix them, hand work to an `ExecutorService` and collect results through `Future`s, and use virtual threads for many blocking tasks at once.

## Why concurrency?

Every program so far did one thing at a time, on one **thread**: a single path of execution that runs statement after statement. Concurrency means having several threads make progress during the same period. There are two different reasons to want that:

- **Waiting.** Most real work waits: for a database, a file, another web service. While one task waits for an answer, another one can run. This is the common case in server code.
- **Computing.** A machine has several CPU cores (this one reports 16). Splitting a big calculation over several threads can use more of them at once.

A web server is the classic example. Fifty users send requests at the same moment; each request spends most of its time waiting for the database. Handling them one by one would make the fiftieth user wait for the other forty-nine. Spring Boot (lesson 32 onwards) handles each request on its own thread, so your controller code runs concurrently with itself, even if you never write the word `Thread`.

```mermaid
flowchart LR
    subgraph One["one thread"]
        R1["request 1<br/>(mostly waiting)"] --> R2["request 2<br/>(mostly waiting)"] --> R3["request 3<br/>(mostly waiting)"]
    end
    subgraph Many["one thread per request"]
        T1["request 1"]
        T2["request 2"]
        T3["request 3"]
    end
    One -- "total time: the sum" --> S["slow for the last user"]
    Many -- "total time: about the slowest" --> F["every user served at once"]
```

Concurrency has a cost: when threads share data, the order of their steps is no longer fixed, and code that is correct on one thread can give wrong answers. Most of this lesson is about that.

---

## Threads: `Thread`, `Runnable`, `start`, `join`

A thread needs a job to do. The job is a `Runnable`, a functional interface (lesson 15) with one method, `void run()`, so a lambda works ([Exercise 1](../../code/part-1-core-java/24-concurrency-basics/Ex1ThreadBasics.java)):

```java
Runnable task = () ->
        System.out.println("  task runs on: " + Thread.currentThread().getName());

Thread worker = new Thread(task, "worker-1");   // a name helps in logs and stack traces
worker.start();                                 // a new thread begins and calls task.run()
worker.join();                                  // the current thread waits until worker ends
```

`Thread.currentThread()` returns the thread running the current line. Every Java program starts on a thread called `main`, the one that calls your `main` method. A thread you create without a name gets one like `Thread-0`.

### `start()` vs `run()`

`start()` is the method that creates the new thread. `run()` is just the method holding the job: calling it directly is an ordinary method call, on the current thread:

```text
main runs on: main
before start: state NEW
worker.run():
  task runs on: main
worker.start() + join():
  task runs on: worker-1
after join: state TERMINATED
second start() -> java.lang.IllegalThreadStateException
```

`worker.run()` printed `main`: no thread was started. Only `start()` ran the task on `worker-1`. A thread object can be started once; a second `start()` throws `IllegalThreadStateException`, even after the thread has ended.

```mermaid
sequenceDiagram
    participant M as main thread
    participant W as worker-1
    M->>M: worker.run() runs the lambda here
    M->>W: worker.start()
    Note over M,W: both threads now run at the same time
    W->>W: task.run()
    M->>M: worker.join() blocks
    W-->>M: task finished, join() returns
    M->>M: continue: state is TERMINATED
```

### `join()` makes results safe to read

`join()` does two things: it waits, and it guarantees that everything the finished thread wrote is visible to the thread that joined. So this pattern is safe and deterministic, with each thread writing only its own array slot:

```java
for (int i = 0; i < 3; i++) {
    int n = i + 1;                                  // effectively final copy
    threads[i] = new Thread(() -> squares[n - 1] = n * n, "sq-" + n);
    threads[i].start();
}
for (Thread t : threads) t.join();
// squares after join: [1, 4, 9]
```

The lambda can't capture the loop variable `i` directly, because it changes (lesson 15), so it captures the copy `n`. Since Java 21 there is also a builder: `Thread.ofPlatform().name("builder-made").unstarted(task)` creates the same kind of thread, and `.start(task)` creates and starts it in one step.

The methods `join()` and `Thread.sleep(...)` both declare `throws InterruptedException` (a checked exception, lesson 12): another thread can ask a waiting thread to stop waiting by calling `interrupt()`. In these small programs `main` simply declares `throws InterruptedException`.

### Order between threads is not fixed

Two threads that each print four lines ([Exercise 2](../../code/part-1-core-java/24-concurrency-basics/Ex2Interleaving.java)) can produce their lines in any mix. Each thread sleeps 1 ms between lines, only so the mixing is easy to see. Two real runs of the same program:

```text
B 1          A 1
A 1          B 1
B 2          A 2
A 2          B 2
B 3          A 3
A 3          B 3
B 4          A 4
A 4          B 4
both done    both done
```

Other runs gave other orders, such as `B 1, A 1, A 2, B 2, ...`. The operating system's scheduler decides which thread runs when. Inside one thread the order is fixed (`A 1` always comes before `A 2`), and `both done` is always last because `main` joined both threads before printing it. That is the rule to design by: **don't depend on the order between threads; wait for them, then use their results**.

---

## Shared mutable state: the lost update

Two threads each add 1 to the same `static int` 100,000 times ([Exercise 3](../../code/part-1-core-java/24-concurrency-basics/Ex3LostUpdates.java)):

```java
static int unsafeCount = 0;

// on two threads at once:
for (int i = 0; i < 100_000; i++) {
    unsafeCount++;
}
```

The answer should be 200000. One real run:

```text
expected            200000
unsafe count++      133234
```

The number **changes on every run**: other runs gave 121192, 125056, 120151 and 135571. Updates are lost.

### Why: `count++` is three steps

`count++` looks like one operation, but it is a **read-modify-write**: read the current value, add 1, write the new value back. If two threads interleave those steps, one write overwrites the other:

```mermaid
sequenceDiagram
    participant A as thread A
    participant C as count in memory
    participant B as thread B
    A->>C: read count (5)
    B->>C: read count (5)
    A->>A: 5 + 1 = 6
    B->>B: 5 + 1 = 6
    A->>C: write 6
    B->>C: write 6
    Note over A,B: two increments, but count went from 5 to 6: one update is lost
```

This is a **race condition**: the result depends on the timing of the threads. It is hard to catch because it often works in a small test and fails under load.

### Fix 1: `synchronized`

Every Java object has a built-in **lock** (also called a monitor). A `synchronized` block takes the lock of the given object; only one thread can hold it at a time, so the block's three steps can no longer interleave with another thread's:

```java
static final Object LOCK = new Object();

synchronized (LOCK) {          // other threads wait here until the lock is free
    blockCount++;
}
```

A `synchronized` method does the same with an implicit lock: `this` for an instance method, the class object (`Ex3LostUpdates.class`) for a `static` one:

```java
static synchronized void incrementMethod() {
    methodCount++;
}
```

Every thread that touches the counter must use the **same** lock; a lock that only one side takes protects nothing. Leaving a `synchronized` block also makes the writes made inside it visible to the next thread that takes the same lock.

### Fix 2: `AtomicInteger`

For a single counter, `java.util.concurrent.atomic.AtomicInteger` is simpler. Its `incrementAndGet()` is one atomic read-modify-write, done with a special CPU instruction rather than a lock:

```java
static final AtomicInteger atomicCount = new AtomicInteger();
atomicCount.incrementAndGet();
```

All three fixed versions print the exact answer on every run:

```text
synchronized method 200000
synchronized block  200000
AtomicInteger       200000
```

`AtomicLong`, `AtomicBoolean` and `AtomicReference` exist too. For anything bigger than one variable, such as two fields that must change together, use `synchronized`.

### Visibility and `volatile`, in two sentences

Besides interleaving, there is a second problem: without synchronization, one thread is not guaranteed to *ever see* a value written by another thread, because each core and the JIT compiler may keep a stale copy. Marking a field `volatile` guarantees that every read sees the latest write (handy for a simple "stop" flag), but it does **not** make `count++` atomic; `synchronized`, the atomic classes, `join()` and `Future.get()` all give the visibility guarantee as well. The full rules (the Java Memory Model) are beyond this course.

The safest shared state is no shared state: give each thread its own data and combine results after `join` or `get`, as the rest of this lesson does.

---

## `ExecutorService`: thread pools

Creating a `Thread` by hand for every task has problems. A platform thread is an operating-system thread: it costs a large stack (usually reserving around 1 MB) and takes time to create, so a server that started a new one per request could run out of memory under load. And `Runnable` can't return a value or throw a checked exception.

An **executor** separates *what to run* (tasks) from *how to run it* (threads). A **thread pool** keeps a fixed set of threads alive and feeds them tasks from a queue:

```mermaid
flowchart LR
    C["your code<br/>submit(task)"] --> Q["task queue"]
    Q --> P1["pool thread 1"]
    Q --> P2["pool thread 2"]
    Q --> P3["pool thread 3"]
    P1 --> F["Future: holds the result<br/>or the exception"]
    P2 --> F
    P3 --> F
    F -- "get() waits if needed" --> C
```

### `submit`, `Callable` and `Future`

`Executors.newFixedThreadPool(3)` creates a pool of three threads. You give it a `Callable<V>`, the value-returning cousin of `Runnable` (its method is `V call() throws Exception`), and get back a `Future<V>`, a placeholder for the result ([Exercise 4](../../code/part-1-core-java/24-concurrency-basics/Ex4ExecutorBasics.java)):

```java
try (ExecutorService pool = Executors.newFixedThreadPool(3)) {
    Future<Long> future = pool.submit(() -> sumTo(1_000));
    Long result = future.get();                 // blocks until the task is done
    // get() = 500500, isDone = true
}
```

`submit` returns immediately; the task runs on a pool thread. `get()` waits until the result is there. To run several tasks concurrently, submit them all first, keep the `Future`s in a list, and only then call `get()` on each, in list order:

```java
List<Future<Long>> futures = new ArrayList<>();
for (int n : new int[] {10, 100, 1_000_000}) {
    futures.add(pool.submit(() -> sumTo(n)));
}
for (Future<Long> f : futures) {
    System.out.println("future -> " + f.get());
}
```

```text
future -> 55
future -> 5050
future -> 500000500000
```

The tasks may *finish* in any order, but reading the futures in submission order makes the output the same every time. Calling `get()` right after each `submit` would work too, but then each task finishes before the next one starts, which is no concurrency at all.

`invokeAll(listOfCallables)` does the submit-and-wait in one call: it returns once **every** task is done, with the `Future`s in the same order as the list:

```java
List<Future<String>> done = pool.invokeAll(List.of(
        () -> "alpha".toUpperCase(),
        () -> "beta".toUpperCase(),
        () -> "gamma".toUpperCase()));
// invokeAll -> [ALPHA, BETA, GAMMA]
```

### Exceptions come back wrapped

An exception thrown inside a task doesn't reach your code when it happens; the pool thread catches it and stores it in the `Future`. `get()` then throws a checked `ExecutionException` with the original as its **cause**, returned by `e.getCause()`. Exercise 5 submits `Integer.parseInt(in)` for the inputs `"12"`, `"x"` and `"30"` ([Exercise 5](../../code/part-1-core-java/24-concurrency-basics/Ex5ExecutorErrors.java)):

```text
x -> java.util.concurrent.ExecutionException: java.lang.NumberFormatException: For input string: "x"
     cause: java.lang.NumberFormatException: For input string: "x"
```

The flip side: if nobody calls `get()`, the exception is never printed anywhere. Exercise 5 submits a failing task and never asks for its result; the only trace is the future's state, `FAILED` (the `Future.state()` method was added in Java 19).

### Closing a pool: try-with-resources

Pool threads keep running until the pool is shut down, and a program whose pool is still alive doesn't exit. Since Java 19, `ExecutorService` is `AutoCloseable` (lesson 12), and `close()` does the right thing: it stops accepting new tasks and **waits for the submitted ones to finish**. So a try-with-resources block, as in the snippets above, ends only when all its tasks are done.

Before Java 19, and in a lot of existing code, the same is written by hand:

```java
ExecutorService pool = Executors.newFixedThreadPool(2);
try {
    // submit tasks...
} finally {
    pool.shutdown();                                   // no new tasks
    pool.awaitTermination(5, TimeUnit.SECONDS);        // wait, up to a limit
}
```

`awaitTermination` returns `true` if everything finished in time. After `shutdown`, `submit` throws `RejectedExecutionException`. There is also `shutdownNow()`, which also drops the queued tasks that haven't started (returning them as a list) and interrupts the running ones.

---

## Virtual threads

Pools exist because platform threads are expensive, but a pool also caps how many tasks can *wait* at once: with 200 threads, the 201st request queues even if all 200 are just waiting on a database. **Virtual threads**, final since Java 21, remove that cap.

A virtual thread is a `Thread` managed by the JVM rather than the operating system. It is cheap: it starts with a small stack on the heap, so a program can have hundreds of thousands of them. The JVM runs them on a small pool of ordinary platform threads, the **carrier threads** (by default, as many as there are CPU cores). When a virtual thread blocks (on `sleep`, a socket read, or a JDBC call with most drivers), the JVM **unmounts** it: its stack is saved, and the carrier is free to run another virtual thread. When the blocking call completes, the virtual thread is mounted again, on whichever carrier is free.

```mermaid
flowchart TB
    subgraph Virtual["10,000 virtual threads"]
        V1["v1: running"]
        V2["v2: running"]
        V3["v3 to v10000:<br/>parked, waiting for I/O"]
    end
    subgraph Carriers["a few carrier threads (platform threads)"]
        C1["carrier 1"]
        C2["carrier 2"]
    end
    V1 -- "mounted on" --> C1
    V2 -- "mounted on" --> C2
    V3 -. "mounted again when<br/>their wait is over" .-> Carriers
```

### Creating them

The code looks just like platform threads ([Exercise 6](../../code/part-1-core-java/24-concurrency-basics/Ex6VirtualThreads.java)):

```java
Thread v1 = Thread.ofVirtual().name("virtual-1").start(task);   // builder
Thread v2 = Thread.startVirtualThread(task);                    // shortcut

try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
    executor.submit(callable);                                  // one new virtual thread per task
}
```

Virtual threads have no name unless you give one (`getName()` returns `""`), and `isVirtual()` tells them apart. Printed while it is running, it shows its carrier, like `VirtualThread[#35]/runnable@ForkJoinPool-1-worker-1`; both the number and the carrier vary. `newVirtualThreadPerTaskExecutor()` doesn't pool anything: virtual threads are so cheap that each task simply gets a fresh one. It is still an `ExecutorService`, so `submit`, `Future`, `invokeAll` and try-with-resources all work as above.

### 10,000 blocking tasks

Exercise 6 submits 10,000 tasks that each sleep for 100 ms, standing in for a slow network call:

```java
try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (int i = 0; i < 10_000; i++) {
        int id = i;
        futures.add(executor.submit(() -> {
            Thread.sleep(Duration.ofMillis(100));
            return id % 2;
        }));
    }
}
```

```text
tasks finished: 10000, odd ids: 5000
elapsed: about 172 ms (varies)
```

The counts are the same on every run; the time varies by machine and run (other runs gave 162 and 168 ms). One after another, the sleeps alone would take 1,000 seconds; a fixed pool of 100 platform threads would need at least 100 rounds of 100 ms, so 10 seconds. With virtual threads all 10,000 wait at the same time.

### What they are good for, and what not

Virtual threads make **waiting** cheap. They don't make **computing** faster: a CPU-bound task (summing numbers, resizing images) still needs a core, and there are only as many carriers as cores. For CPU-heavy work a fixed pool sized to the core count is the usual choice.

```mermaid
flowchart TB
    Q{"What do the tasks<br/>spend their time on?"} -- "waiting: network,<br/>database calls" --> V["virtual threads<br/>newVirtualThreadPerTaskExecutor()"]
    Q -- "computing on the CPU" --> P["fixed pool of platform threads<br/>about one per core"]
    V --> R["read results with Future.get()<br/>after the tasks are submitted"]
    P --> R
```

Don't pool virtual threads; create one per task. Spring Boot can serve every web request on a virtual thread with one configuration property, `spring.threads.virtual.enabled=true` (configuration is lesson 35). **Structured concurrency** (`StructuredTaskScope`), which treats a group of related subtasks as one unit, is still a **preview** API in JDK 25 and not covered here.

---

## Thread-safe collections

The collections from lesson 13 (`ArrayList`, `HashMap`, ...) are **not** thread-safe. Changing one from several threads at once can lose updates or corrupt its internal structure. Exercise 7 counts words from 4 pool threads with `map.merge(word, 1, Integer::sum)` ([Exercise 7](../../code/part-1-core-java/24-concurrency-basics/Ex7ConcurrentMap.java)):

```text
HashMap:           {blue=98044, green=100472, red=163224}
ConcurrentHashMap: {blue=200000, green=200000, red=400000}
expected:          {blue=200000, green=200000, red=400000}
```

The `HashMap` counts are wrong and **change on every run** (another run gave `{blue=107920, green=106925, red=180629}`). `java.util.concurrent.ConcurrentHashMap` is built for concurrent use, and its `merge`, `compute` and `putIfAbsent` are **atomic**: each one runs as a single step for that key. That matters: a separate `get` followed by `put` would still be a read-modify-write race, even on a `ConcurrentHashMap`.

The same package has `CopyOnWriteArrayList` (for lists read often and changed rarely) and queues such as `LinkedBlockingQueue` (for handing work between threads).
`ConcurrentHashMap` does not allow `null` keys or values. Its iteration order is not sorted, so Exercise 7 copies both maps into a `TreeMap` before printing them.

---

## Full example

### [`PriceFetcher.java`](../../code/part-1-core-java/24-concurrency-basics/PriceFetcher.java)

A price-comparison service asks five shops for the price of a book. Each "network call" is simulated by `fetch(shop)`, which sleeps for that shop's delay and then returns a `Quote` record, or throws `IllegalStateException` for a shop that is offline:

```java
List<Callable<Quote>> calls = new ArrayList<>();
for (Shop shop : SHOPS) {
    calls.add(() -> fetch(shop));
}

List<Future<Quote>> futures;
try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
    futures = executor.invokeAll(calls);        // one virtual thread per shop
}
```

Then the futures are read in the order of the shop list. A failed call shows up as an `ExecutionException`, and `e.getCause().getMessage()` gives the shop's own message:

```text
BookBarn  ok      19.99
PageHub   ok      18.49
ReadMore  failed  ReadMore is offline
InkWell   ok      21.25
Novelty   ok      18.49
answers: 4 of 5
cheapest: Novelty at 18.49
simulated waits: 900 ms one after another, 300 ms (the slowest) in parallel
```

The shops answer in a different order from the list: InkWell (50 ms) is first, BookBarn (300 ms) is last. The output is the same on every run anyway, because the program waits for all of them and reads the results in list order. The cheapest quote uses a stream `min` with a tie-break on the shop name (lesson 16), so the 18.49 tie always resolves to Novelty. The last line is computed from the configured delays, not measured, so it doesn't vary either; it shows why the calls are made concurrently. (`String.format` with `%d` is locale-dependent; this output is from the default C/English locale.)

---

## Exercises

All code for this lesson is in [`code/part-1-core-java/24-concurrency-basics/`](../../code/part-1-core-java/24-concurrency-basics/). Compile and run it from there:

```bash
cd code/part-1-core-java/24-concurrency-basics
javac -d out *.java
java -cp out PriceFetcher
java -cp out Ex1ThreadBasics      # ...and so on for each class
```

Exercises 2, 3 and 7 show races on purpose: their marked numbers or line order **differ between runs**. Exercise 6 prints a time that varies. Everything else is deterministic.

### 1. Threads, `start` vs `run`, `join`: [`Ex1ThreadBasics.java`](../../code/part-1-core-java/24-concurrency-basics/Ex1ThreadBasics.java)

```text
main runs on: main
before start: state NEW
worker.run():
  task runs on: main
worker.start() + join():
  task runs on: worker-1
after join: state TERMINATED
second start() -> java.lang.IllegalThreadStateException
  task runs on: builder-made
squares after join: [1, 4, 9]
```

Calling `run()` executes the task on `main`; only `start()` creates a thread. After `join()`, each thread's writes to its own array slot are complete and visible.

### 2. Interleaving: [`Ex2Interleaving.java`](../../code/part-1-core-java/24-concurrency-basics/Ex2Interleaving.java)

One real run (the order varies between runs):

```text
B 1
A 1
B 2
A 2
B 3
A 3
B 4
A 4
both done
```

The two threads' lines mix in an order the scheduler decides; a different run started with `A 1`. Each thread's own lines stay in order, and `both done` is always last because of the two `join()` calls.

### 3. Lost updates and three fixes: [`Ex3LostUpdates.java`](../../code/part-1-core-java/24-concurrency-basics/Ex3LostUpdates.java)

One real run (the `unsafe` number varies between runs):

```text
expected            200000
unsafe count++      133234
synchronized method 200000
synchronized block  200000
AtomicInteger       200000
```

Unsynchronized `count++` from two threads lost about a third of the updates in this run. A `synchronized` method, a `synchronized` block and an `AtomicInteger` each give the exact total every time.

### 4. A fixed pool, `Future` and `invokeAll`: [`Ex4ExecutorBasics.java`](../../code/part-1-core-java/24-concurrency-basics/Ex4ExecutorBasics.java)

```text
get() = 500500, isDone = true
future -> 55
future -> 5050
future -> 500000500000
invokeAll -> [ALPHA, BETA, GAMMA]
pool closed
```

Results are read in submission order, so the output never changes. `pool closed` prints after the try-with-resources block, whose `close()` waited for all tasks.

### 5. `ExecutionException` and the old shutdown: [`Ex5ExecutorErrors.java`](../../code/part-1-core-java/24-concurrency-basics/Ex5ExecutorErrors.java)

```text
12 -> 12
x -> java.util.concurrent.ExecutionException: java.lang.NumberFormatException: For input string: "x"
     cause: java.lang.NumberFormatException: For input string: "x"
30 -> 30
terminated: true
ignored future: state FAILED, java.lang.NumberFormatException: For input string: "oops"
submit after shutdown -> RejectedExecutionException
```

The task's `NumberFormatException` reaches the caller only through `get()`, wrapped. A failure nobody asks about stays silently inside its `Future` (here read with `state()` and `exceptionNow()`, both Java 19+). `shutdown()` plus `awaitTermination` is the pre-Java-19 way to close a pool.

### 6. Virtual threads: [`Ex6VirtualThreads.java`](../../code/part-1-core-java/24-concurrency-basics/Ex6VirtualThreads.java)

One real run (the elapsed time varies):

```text
hello from virtual-1
v2 name is empty: true, isVirtual: true
main isVirtual: false
tasks finished: 10000, odd ids: 5000
elapsed: about 172 ms (varies)
```

Ten thousand tasks that each block for 100 ms finish in well under a second, because every blocked virtual thread releases its carrier. `main` itself is a platform thread.

### 7. `HashMap` vs `ConcurrentHashMap`: [`Ex7ConcurrentMap.java`](../../code/part-1-core-java/24-concurrency-basics/Ex7ConcurrentMap.java)

One real run (the `HashMap` numbers vary between runs):

```text
HashMap:           {blue=98044, green=100472, red=163224}
ConcurrentHashMap: {blue=200000, green=200000, red=400000}
expected:          {blue=200000, green=200000, red=400000}
```

Concurrent `merge` calls on a plain `HashMap` lose counts. On a `ConcurrentHashMap` each `merge` is atomic, so the totals are exact.

## Recap

- A thread is one path of execution; every program starts on `main`. Concurrency helps most when tasks spend time **waiting**, as web requests do in Spring Boot.
- `new Thread(runnable, name).start()` runs the task on a new thread; calling `run()` directly just runs it on the current thread. A thread starts once. `join()` waits for it and makes its writes visible.
- The order between threads is not fixed. Don't depend on it: wait with `join`/`get`, then combine results in a fixed order.
- `count++` is read-modify-write, so concurrent increments get lost (a race condition). Fix it with `synchronized` (block or method, always on the same lock) or `AtomicInteger`. `volatile` gives visibility, not atomicity.
- An `ExecutorService` runs tasks on pooled threads. `submit(Callable)` returns a `Future`; `get()` waits for the result and wraps task exceptions in `ExecutionException`. `invokeAll` runs a list and returns futures in list order.
- Since Java 19 an `ExecutorService` is `AutoCloseable`: try-with-resources waits for its tasks. The older way is `shutdown()` plus `awaitTermination()`.
- Virtual threads (Java 21) are cheap threads that the JVM runs on a few carrier threads, unmounting them while they block. Use `Thread.ofVirtual()`, `Thread.startVirtualThread` or `Executors.newVirtualThreadPerTaskExecutor()`. They help with blocking I/O, not CPU-bound work. Spring Boot enables them with `spring.threads.virtual.enabled=true`.
- Plain collections aren't thread-safe. Use `ConcurrentHashMap` and its atomic `merge`/`compute` for shared maps.

---

<!-- nav -->
[← 23 — File I/O (`java.nio.file`) & console input](23-file-io-and-console-input.md) · [📋 Roadmap](../ROADMAP.md) · [25 — JDK, JVM & classpath in depth (memory, garbage collection) →](../part-2-ecosystem/25-jvm-and-classpath-in-depth.md)
<!-- /nav -->
