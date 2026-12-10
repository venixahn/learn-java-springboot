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
| **1. Core Java** | types, OOP, collections, generics, lambdas, streams, annotations, reflection, I/O, concurrency | ✅ 24 / 24 |
| **2. Ecosystem** | JVM, jar, Maven, JUnit, logging, Gradle | ⏳ 1 / 7 |
| **3. Spring Boot** | DI, REST, config, JPA, validation, testing | ⏳ 0 / 9 |

👉 **Full lesson list: [ROADMAP](lectures/ROADMAP.md)**

Every lesson has short notes with diagrams, a runnable example, and exercises. All the output shown comes from real runs.

## 🚀 Quick start

Run the very first program, Hello World:

```bash
cd code/01-how-hello-world-runs
javac -d out Main.java     # compile: Main.java -> out/Main.class
java -cp out Main          # run: Hello, Java!
```

Lessons 18 and later use packages. Each of those lessons shows its exact commands.

## 🗂️ Layout

```
lectures/   📖 notes   →  NN-topic.md
code/       ☕ code    →  NN-topic/
```

Notes and code share the same lesson name.

---

<p align="center"><sub>Requires JDK 25+</sub></p>
