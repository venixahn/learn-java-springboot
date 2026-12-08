# learn-java-springboot

Learning the Java language, its ecosystem, and Spring Boot, one byte-sized lesson at a time.

👉 **Start here: [lectures/ROADMAP.md](lectures/ROADMAP.md)**

## Layout

Each lesson is a self-contained folder: notes and code live together.

```
lectures/
├── ROADMAP.md                         # all lessons, checked off as we go
├── 01-how-hello-world-runs/
│   ├── README.md                      # the lesson (explanations + diagrams)
│   └── Main.java                      # code examples
└── 02-variables-and-primitive-types/
    ├── README.md
    ├── Variables.java                 # the lesson's full example
    └── Ex1…Ex6*.java                  # exercises
```

## Running a lesson's code

From inside a lesson folder:

```bash
cd lectures/02-variables-and-primitive-types
javac -d out *.java        # compile everything into ./out (git-ignored)
java -cp out Variables     # run a class by name
```

Requires JDK 25+.
