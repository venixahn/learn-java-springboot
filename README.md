# learn-java-springboot

Learning the Java language, its ecosystem, and Spring Boot, one byte-sized lesson at a time.

👉 **Start here: [lectures/ROADMAP.md](lectures/ROADMAP.md)**

## Layout

Notes and code are kept separate, matched by the same lesson name:

```
lectures/                                  # 📖 markdown notes only
├── ROADMAP.md                             # all lessons, checked off as we go
├── 01-how-hello-world-runs.md
├── 02-variables-and-primitive-types.md
└── ...
code/                                      # ☕ runnable code only
├── 01-how-hello-world-runs/
│   └── Main.java
├── 02-variables-and-primitive-types/
│   ├── Variables.java                     # the lesson's full example
│   └── Ex1…Ex6*.java                      # exercises
└── ...
```

## Running a lesson's code

From inside a lesson's code folder:

```bash
cd code/02-variables-and-primitive-types
javac -d out *.java        # compile everything into ./out (git-ignored)
java -cp out Variables     # run a class by name
```

From lesson 18 on, code uses **packages** in a `src/` tree. Those lessons show their exact commands, e.g.:

```bash
cd code/18-packages-imports-and-access-modifiers
javac -d out $(find src -name "*.java")
java -cp out com.example.shop.Main     # run by fully qualified class name
```

Requires JDK 25+.
