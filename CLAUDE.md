# Lesson standards

This repo is a beginner's path through core Java, the Java ecosystem, and Spring Boot. The plan is in `lectures/ROADMAP.md`. The environment is **JDK 25** (Temurin) on Linux, with Maven 3.10.

## Layout: notes and code are kept separate

- `lectures/<part>/NN-topic.md` holds markdown notes only, in one folder per part: `part-1-core-java/` (01–24), `part-2-ecosystem/` (25–31), `part-3-spring-boot/` (32–46). Link to code with relative links like ``[`Ex1Foo.java`](../../code/<part>/NN-topic/Ex1Foo.java)``. Links to lessons in the same part are just `NN-topic.md`; to another part, `../part-…/NN-topic.md`; the roadmap is `../ROADMAP.md`. In `ROADMAP.md`, lesson links include the part folder.
- `code/<part>/NN-topic/` holds runnable code only, in the same part folders as the notes:
  - one or more full example programs,
  - plus exercises named `Ex1<Name>.java` … `ExN<Name>.java` (usually 5–7).
- Run code from inside its folder: `javac -d out *.java && java -cp out ClassName`. `out/` is git-ignored.
  - Lessons that use packages (18+) may use subfolders; the notes show the exact commands.
- Everything in a code folder must compile together. Class names must be unique, and no file may contain a real compile error.
  - For compile-error demos, keep the broken line and the **real** javac error in a comment, and make the file itself the fixed version.

### Build-tool lessons (27+)

From lesson 27 on, code is built with Maven (or Gradle in lesson 31) instead of bare `javac`:

- Each runnable project is its own folder with its own `pom.xml` and the standard layout (`src/main/java/...`, `src/test/java/...`). A lesson folder holds the main example project plus one small project per exercise: `code/<part>/NN-topic/<example>/`, `.../ex1-<name>/` … `exN-<name>/`.
- Use a package such as `com.example.<topic>`, `groupId` `com.example`, and `<maven.compiler.release>25</maven.compiler.release>`. Pin every plugin and dependency version explicitly.
- Run from inside the project folder (`mvn -q package`, `mvn test`, `java -jar target/....jar`). The notes show the exact commands.
- Captured Maven output is real but may be trimmed to the relevant lines; mark trims with `...` and say so once.
- `target/`, `build/` and `.gradle/` are git-ignored; delete them after running. Commit the Gradle wrapper (`gradlew`, `gradle/wrapper/`) so no Gradle install is needed.

### Spring Boot lessons (32–46)

- **Concept first, then Spring.** Lessons 33–35 and 41 build the idea by hand in plain Java (Maven projects with no dependencies, or only the JDBC driver). The matching Spring lessons (37 ↔ 34, 38 ↔ 35, 42 ↔ 41) point back to that code.
- **One growing app.** Lessons 36–46 (except the plain-JDBC lesson 41) grow one REST API, `bookshelf/` (package `com.example.bookshelf`, Spring Boot parent pinned in lesson 36). Each lesson folder holds a **complete, runnable copy** of the app as it stands after that lesson, copied from the previous lesson's copy and then changed. Exercises stay small separate projects.
- **Servers in captured output.** Start the app, capture the startup log (trimmed with `...`), call it with `curl -s` (add `-i` when status/headers matter), and stop it. Use port 8080 unless a lesson is about changing the port. Show the `curl` command together with its real response.
- **Docker (lesson 46 only).** Capture real `docker` output. Afterwards remove the containers, images, volumes and networks the lesson created.

## Lesson notes format

Follow the existing lessons (e.g. `lectures/part-1-core-java/03-operators-and-strings.md`):

1. Title line `# NN — Title` and a one-line `> **Goal:**`.
2. Byte-sized sections with short code snippets, tables, and **several mermaid diagrams** (usually 4–7; each must earn its place).
   **Target length: about 400–550 lines.** Prefer one sharp example over three similar ones, and let the exercises carry the extra depth.
3. One full example that links to its file, with its real output.
4. `## Exercises`:
   - Start with a short intro and a ```bash block (`cd code/<part>/NN-topic`, `javac -d out *.java`, `java -cp out …`).
   - Then, for each exercise: a `### N. Title: [link]` heading, a ```text block of the **real captured output**, and 1–2 sentences on what it shows.
5. `## Recap` as a bullet list.
6. Prev/next navigation bars at the top and bottom. Don't write them by hand: after ticking the lesson in the ROADMAP, run `python3 tools/update-nav.py`, which refreshes every lesson (so the previous lesson's "next" link updates too).

## Rules

- **The student doesn't do the exercises.** The author writes, compiles, and runs them, and pastes the real output. Notes and code comments *describe and show*. They never instruct the reader ("try…", "change…", "now run…").
- **Every output is real.** That includes inline `// result` comments, output blocks, and compiler and exception messages, all captured by actually running the code. Show the full javac error text (e.g. `error: incompatible types: possible lossy conversion from int to byte`). For uncaught exceptions, say "throws …".
- **Mermaid:**
  - Use quoted plain-text labels. `<br/>` is OK.
  - Don't put `<code>`, `<b>`, or any other HTML in labels.
  - Don't use raw `&&`, `||`, `<`, or `>` in labels (use words), and use `#quot;` for quotes.
  - Don't use bare Java keywords or type names, or `end`, as node IDs (write `I["int"]`, not `int`).
- **No Korean** in examples. Chinese (e.g. `'中'`) is fine where a non-English example helps.
- Keep the scope to the current lesson. Brief forward pointers to later lessons ("more in lesson 13") are fine; teaching later topics in depth is not. Earlier lessons' topics can be used freely.
- Be accurate to Java 25, and don't overclaim. Mention locale-dependent output (`%f`, `printf`) when it appears.
- Use a unique scratch dir like `/tmp/lNN-…` and delete it afterwards. Delete `out/` dirs too.
