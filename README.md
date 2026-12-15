<p align="center">
  <img src="assets/banner.jpg" alt="Java & Spring Boot: a legacy giant, but still useful" width="100%">
</p>

<p align="center">
  Learning <b>Java</b>, its <b>ecosystem</b>, and <b>Spring Boot</b>, one byte-sized lesson at a time.
</p>

---

## 📚 Curriculum

| Part | Topics | Progress |
|---|---|---|
| **1. [Core Java](lectures/part-1-core-java/)** | types, OOP, collections, generics, lambdas, streams, annotations, reflection, I/O, concurrency | ✅ 24 / 24 |
| **2. [Ecosystem](lectures/part-2-ecosystem/)** | JVM, jar, Maven, JUnit, logging, Gradle | ✅ 7 / 7 |
| **3. [Spring Boot](lectures/part-3-spring-boot/)** | HTTP, IoC/DI, MVC, REST, config, JDBC & JPA, validation, testing, Docker | ✅ 15 / 15 |

👉 **Full lesson list: [ROADMAP](lectures/ROADMAP.md)**

Every lesson has short notes with diagrams, a runnable example, and exercises. All the output shown comes from real runs.

## 🚀 Quick start

Run the very first program, Hello World:

```bash
cd code/part-1-core-java/01-how-hello-world-runs
javac -d out Main.java     # compile: Main.java -> out/Main.class
java -cp out Main          # run: Hello, Java!
```

Lessons 18 and later use packages. Each of those lessons shows its exact commands.

## 🗂️ Layout

```
lectures/   📖 notes  →  part-1-core-java/     01–24   NN-topic.md
                         part-2-ecosystem/     25–31
                         part-3-spring-boot/   32–46
code/       ☕ code   →  the same part folders, NN-topic/ per lesson
```

Notes and code share the same part and lesson name: `lectures/part-1-core-java/05-methods.md` goes with `code/part-1-core-java/05-methods/`.

---

<p align="center"><sub>Requires JDK 25+</sub></p>
