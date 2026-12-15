# 41 — Databases: SQL & JDBC

<!-- nav -->
[← 40 — Layered architecture & DTOs](40-layered-architecture-and-dtos.md) · [📋 Roadmap](../ROADMAP.md) · [42 — ORM & Spring Data JPA →](42-orm-and-spring-data-jpa.md)
<!-- /nav -->

> **Goal:** Store books in a real relational database: write the basic SQL statements, then send them from Java with plain JDBC (connections, prepared statements, result sets, transactions), and see how much hand-written mapping code that takes.

## Why a database?

The bookshelf so far keeps its books in a `Map` inside the JVM (the in-memory repository from lesson 40). Stop the program and every book is gone. Two copies of the program can't share them, and nothing stops a book with no title from being stored.

A **relational database** fixes all three. It keeps data in **tables** (rows and columns), outlives any program that uses it, serves many programs at once, and enforces rules you declare (this column may not be empty, this id must be unique). You talk to it in **SQL** (Structured Query Language), the same language for PostgreSQL, MySQL, Oracle, SQL Server and H2, with small dialect differences.

This lesson uses **H2**, a database written in Java that ships as a single jar. In **in-memory** mode it needs no installation and no server: the database lives inside your program's JVM and disappears when the program ends. That makes it ideal for learning and for tests. Lesson 46 runs the bookshelf against PostgreSQL in a container; SQL itself carries over.

```mermaid
flowchart LR
    APP["your Java code"] --> API["JDBC API<br/>java.sql: Connection,<br/>PreparedStatement, ResultSet"]
    API --> DRV["JDBC driver<br/>(here: org.h2.Driver)"]
    DRV --> DB[("database<br/>tables of rows")]
    API -.-> PG["PostgreSQL driver"]
    PG -.-> PGDB[("PostgreSQL")]
```

**JDBC** (Java Database Connectivity) is the JDK's database API in the `java.sql` package. It only defines interfaces; a **driver** jar from the database vendor implements them. Your code is written against the interfaces, so swapping databases mostly means swapping the driver and the connection URL. This is the same "facade + provider" idea as SLF4J and Logback in lesson 30.

---

## SQL in five statements

A table is declared once with `CREATE TABLE`, then rows are added, read, changed and removed with `INSERT`, `SELECT`, `UPDATE` and `DELETE` (together often called **CRUD**: create, read, update, delete).

### `CREATE TABLE`: columns, types, constraints

```sql
CREATE TABLE book (
    id             BIGINT PRIMARY KEY,
    title          VARCHAR(200) NOT NULL,
    author         VARCHAR(100) NOT NULL,
    published_year INT
);
```

| Part | Meaning | Java counterpart |
| --- | --- | --- |
| `BIGINT` | 64-bit integer | `long` / `Long` |
| `INT` | 32-bit integer | `int` / `Integer` |
| `VARCHAR(200)` | text, at most 200 characters | `String` |
| `DECIMAL(6, 2)` | exact decimal, 6 digits, 2 after the point | `BigDecimal` |
| `DATE` | a calendar date | `LocalDate` |
| `PRIMARY KEY` | unique, not null: identifies the row | the `id` field |
| `NOT NULL` | the column must have a value | (a Java `String` field may still hold `null`) |

Every table should have a **primary key**: one column (or a few together) whose value is unique for each row and never `NULL`. Other rows refer to a row through it.

Why `published_year` and not `year`? In H2, `YEAR` is a reserved word, and the database refuses it as a bare column name ([Exercise 1](../../code/part-3-spring-boot/41-sql-and-jdbc/ex1-sql-basics/)):

```text
Syntax error in SQL statement "CREATE TABLE book (id BIGINT PRIMARY KEY, title VARCHAR(200), [*]year INT)"; expected "identifier"
```

The `[*]` marks where parsing failed. Quoting the name (`"YEAR"`) would also work, but then every query must quote it too. A plain different name is simpler; the Java field can still be called `year`, which the mapping code below takes care of.

Unquoted names are not case-sensitive: H2 stores them in upper case, which is why result columns come back as `TITLE` and `AUTHOR`.

### `INSERT`, `SELECT`, `UPDATE`, `DELETE`

```sql
INSERT INTO book (id, title, author, published_year) VALUES
    (1, 'Effective Java', 'Joshua Bloch', 2018),
    (2, 'Clean Code', 'Robert C. Martin', 2008),
    (3, 'Head First Design Patterns', 'Eric Freeman', 2004);

SELECT * FROM book;                                  -- every column, every row
SELECT title, published_year FROM book
WHERE published_year < 2010
ORDER BY published_year;                             -- filter, then sort
SELECT title FROM book WHERE author LIKE '%Martin%'; -- % matches any text

UPDATE book SET published_year = 2009 WHERE id = 2;
DELETE FROM book WHERE published_year < 2005;
SELECT COUNT(*) AS books, MIN(published_year) AS oldest FROM book;
```

Strings use **single** quotes in SQL; `--` starts a comment. `WHERE` picks rows, `ORDER BY` sorts them (`DESC` for descending), and `AS` renames a result column. Without `ORDER BY`, the database may return rows in any order.

`UPDATE` and `DELETE` without a `WHERE` change **every** row. The database replies to `INSERT`, `UPDATE` and `DELETE` with an **update count**, the number of rows affected; Exercise 1 runs the statements above one by one and prints each count. An update count of 0 is not an error: no row matched. The full example relies on that: updating book 99 returns `false`, not an exception. Breaking a constraint, on the other hand, *is* an error: a second row with id 1 fails with `Unique index or primary key violation` and **SQLState** `23505`. The SQLState is a standard five-character code (class `23` = integrity constraint violation), shared by most databases; the message text is each database's own.

### Two tables and a `JOIN`

Real data is split across tables so that nothing is stored twice. Authors get their own table, and each book points to its author through a **foreign key**:

```sql
CREATE TABLE author (id BIGINT PRIMARY KEY, name VARCHAR(100) NOT NULL);
CREATE TABLE book (
    id             BIGINT PRIMARY KEY,
    title          VARCHAR(200) NOT NULL,
    published_year INT NOT NULL,
    author_id      BIGINT NOT NULL REFERENCES author (id)
);
```

```mermaid
flowchart LR
    subgraph AT["table author"]
        A1["id 1, Joshua Bloch"]
        A2["id 2, Robert C. Martin"]
        A4["id 4, Kathy Sierra"]
    end
    subgraph BT["table book"]
        B1["Effective Java<br/>author_id 1"]
        B2["Clean Code<br/>author_id 2"]
        B4["Clean Architecture<br/>author_id 2"]
    end
    B1 -- "foreign key" --> A1
    B2 -- "foreign key" --> A2
    B4 -- "foreign key" --> A2
```

A `JOIN` puts the rows back together for reading. `ON` says which rows belong together; short aliases (`b`, `a`) keep the column names clear:

```sql
SELECT b.title, a.name
FROM book b JOIN author a ON b.author_id = a.id
ORDER BY a.name, b.title;
```

A plain (`INNER`) join keeps only rows with a partner on both sides. A `LEFT JOIN` keeps every row of the left table, even without a match, which is how [Exercise 3](../../code/part-3-spring-boot/41-sql-and-jdbc/ex3-join/) lists Kathy Sierra with 0 books. The foreign key also stops a book from pointing at author 99, and stops author 2 from being deleted while books still refer to it.

---

## JDBC step by step

### The dependency and the URL

Every project in this lesson has exactly one dependency, the H2 jar, which contains both the database engine and its JDBC driver:

```xml
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <version>2.5.252</version>
</dependency>
```

A **JDBC URL** tells `DriverManager` which driver to use and where the database is:

| URL | Meaning |
| --- | --- |
| `jdbc:h2:mem:books` | in-memory database named `books`, gone when its last connection closes |
| `jdbc:h2:mem:books;DB_CLOSE_DELAY=-1` | in-memory, kept until the JVM exits |
| `jdbc:h2:./data/books` | stored in files under `./data/` |
| `jdbc:postgresql://localhost:5432/books` | a PostgreSQL server (needs its driver) |

You never name the driver class in code. The H2 jar contains `META-INF/services/java.sql.Driver` with the line `org.h2.Driver`, and `DriverManager` finds it through `ServiceLoader` (old tutorials call `Class.forName("org.h2.Driver")` first; that hasn't been needed since JDBC 4.0). Run without the jar on the classpath, the full example throws `java.sql.SQLException: No suitable driver found for jdbc:h2:mem:books;DB_CLOSE_DELAY=-1`.

The `DB_CLOSE_DELAY=-1` matters when, as in the full example, each method opens its own connection. Without it, the database vanishes as soon as `createTable()` closes its connection, and the next method fails with `Table "BOOK" not found (this database is empty)`.

### The four objects

```mermaid
sequenceDiagram
    participant C as your code
    participant DM as DriverManager
    participant CON as Connection
    participant PS as PreparedStatement
    participant RS as ResultSet
    C->>DM: getConnection(url)
    DM-->>C: Connection
    C->>CON: prepareStatement(sql with ?)
    CON-->>C: PreparedStatement
    C->>PS: setLong(1, id), executeQuery()
    PS-->>C: ResultSet (cursor before row 1)
    loop while rs.next() is true
        C->>RS: getString, getInt, ... for each column
    end
    Note over C,RS: try-with-resources closes them in reverse order:<br/>ResultSet, PreparedStatement, Connection
```

| Object | What it is | Close it? |
| --- | --- | --- |
| `Connection` | one session with the database | yes |
| `PreparedStatement` | one SQL statement with `?` placeholders, compiled once | yes |
| `ResultSet` | a cursor over the rows a query returned | yes |
| `SQLException` | checked exception thrown by almost every method | (must be caught or declared) |

All three resources hold memory or a network socket on the database side, so each goes into a **try-with-resources** block (lesson 12). Resources declared in one `try (...)` close in reverse order, even when an exception flies:

```java
String sql = "SELECT id, title, author, published_year FROM book WHERE id = ?";
try (Connection con = DriverManager.getConnection(url, "sa", "");
     PreparedStatement ps = con.prepareStatement(sql)) {
    ps.setLong(1, id);                       // parameters count from 1
    try (ResultSet rs = ps.executeQuery()) {
        return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
    }
}
```

The methods to run a statement:

| Method | For | Returns |
| --- | --- | --- |
| `executeQuery()` | `SELECT` | a `ResultSet` |
| `executeUpdate()` | `INSERT`, `UPDATE`, `DELETE` | the update count (`int`) |
| `execute()` | anything, such as `CREATE TABLE` | `true` if the result is a `ResultSet` |

A new `ResultSet` points **before** the first row. Each `rs.next()` moves to the next row and returns `false` when there are none left, so `while (rs.next())` reads them all and `if (rs.next())` reads at most one. Columns are read by name (`rs.getString("title")`) or by position, starting at **1** (`rs.getLong(1)`).

### Why `PreparedStatement`: SQL injection

The tempting way to put a value into SQL is string concatenation:

```java
String sql = "SELECT title FROM book WHERE author = '" + author + "'";   // DON'T
```

The value becomes part of the SQL **text**, so the database can't tell your SQL from the user's input. [Exercise 2](../../code/part-3-spring-boot/41-sql-and-jdbc/ex2-sql-injection/) runs four search inputs both ways:

```text
input: Tim O'Reilly
  concatenated: SQLException: Syntax error in SQL statement "SELECT title FROM book WHERE author = 'Tim O'Reilly[*]'"; SQL statement:
  prepared:     []
input: ' OR '1'='1
  concatenated: [Effective Java, Clean Code, Head First Design Patterns]
  prepared:     []
input: ' UNION SELECT password FROM app_user --
  concatenated: [s3cret!]
  prepared:     []
```

An innocent apostrophe breaks the query; a crafted input returns every row, or a password from a different table. That attack is **SQL injection**, one of the most common security holes in web applications.

```mermaid
flowchart TB
    subgraph CAT["concatenation"]
        I1["user input"] --> S1["glued into the SQL text"]
        S1 --> P1["database parses text plus input:<br/>input can change the query"]
    end
    subgraph PREP["PreparedStatement"]
        S2["fixed SQL text with ?"] --> P2["database parses the SQL alone"]
        I2["user input"] --> V2["sent separately as a value"]
        V2 --> P2
        P2 --> R2["input is only ever data"]
    end
```

With `?` and `setString`, the SQL is parsed without the value; the value can never become SQL, quotes and all. The rule is simple: **any value that comes from outside goes through a `?` parameter.** (Table and column names can't be parameters; never build those from user input.)

### Mapping rows to objects, by hand

`Book` is a record with `id`, `title`, `author` and `year`. JDBC knows nothing about it, so every query copies the columns over one by one:

```java
private static Book mapRow(ResultSet rs) throws SQLException {
    return new Book(
            rs.getLong("id"),
            rs.getString("title"),
            rs.getString("author"),
            rs.getInt("published_year"));      // column name differs from the field name
}
```

```mermaid
flowchart LR
    subgraph ROW["one ResultSet row"]
        C1["ID 1"]
        C2["TITLE Effective Java"]
        C3["AUTHOR Joshua Bloch"]
        C4["PUBLISHED_YEAR 2018"]
    end
    subgraph OBJ["new Book(...)"]
        F1["id"]
        F2["title"]
        F3["author"]
        F4["year"]
    end
    C1 -- "getLong" --> F1
    C2 -- "getString" --> F2
    C3 -- "getString" --> F3
    C4 -- "getInt" --> F4
```

Writing goes the other way: one `setXxx` per column, in the order of the `?` marks. Two traps hide here:

- **NULL.** `getInt`, `getLong` and friends return `0` for SQL `NULL`; only `rs.wasNull()` afterwards tells the two apart. `rs.getObject("published_year", Integer.class)` returns a real `null` instead ([Exercise 5](../../code/part-3-spring-boot/41-sql-and-jdbc/ex5-nulls-and-types/)).
- **Generated ids.** With `id BIGINT GENERATED BY DEFAULT AS IDENTITY`, the database picks the id. Pass `Statement.RETURN_GENERATED_KEYS` to `prepareStatement` and read it back from `ps.getGeneratedKeys()`.

### Transactions: all or nothing

By default a connection is in **auto-commit** mode: every statement is saved permanently ("committed") the moment it succeeds. That's wrong when several statements form one change. Borrowing a library book means adding a loan row *and* taking one copy off the shelf; if the second step fails, the first must not stay.

```java
con.setAutoCommit(false);          // from now on, changes wait for commit()
try {
    borrow(con, 3, "ann");         // INSERT loan, then UPDATE copies
    con.commit();                  // make both permanent
} catch (SQLException e) {
    con.rollback();                // undo everything since the last commit
}
```

```mermaid
flowchart LR
    OFF["setAutoCommit(false)"] --> S1["statement 1"]
    S1 --> S2["statement 2"]
    S2 --> OK{"all succeeded?"}
    OK -- "yes" --> CM["commit()<br/>both changes saved,<br/>others can now see them"]
    OK -- "no, SQLException" --> RB["rollback()<br/>both changes undone"]
```

[Exercise 4](../../code/part-3-spring-boot/41-sql-and-jdbc/ex4-transactions/) runs the borrow both ways for a book with 0 copies, where a `CHECK (copies >= 0)` constraint makes the second step fail: in auto-commit mode a loan row is left behind for a book nobody got; in a transaction, the rollback removes it. Until `commit()`, other connections don't see the changes either. Spring later wraps exactly this commit/rollback pattern in one annotation, `@Transactional` (lesson 42).

---

## Full example: a book DAO

[`jdbc-books/`](../../code/part-3-spring-boot/41-sql-and-jdbc/jdbc-books/) stores the bookshelf's seed books in H2. [`Book`](../../code/part-3-spring-boot/41-sql-and-jdbc/jdbc-books/src/main/java/com/example/jdbc/Book.java) is the record; [`BookDao`](../../code/part-3-spring-boot/41-sql-and-jdbc/jdbc-books/src/main/java/com/example/jdbc/BookDao.java) is a **DAO** (data access object), the class that hides all SQL behind plain Java methods; [`JdbcBooksApp`](../../code/part-3-spring-boot/41-sql-and-jdbc/jdbc-books/src/main/java/com/example/jdbc/JdbcBooksApp.java) calls it.

| `BookDao` method | SQL | Returns |
| --- | --- | --- |
| `createTable()` | `CREATE TABLE book (...)` with an identity id | nothing |
| `insert(book)` | `INSERT ...` + generated key | the book with its new id |
| `insertAll(books)` | many `INSERT`s in one transaction | nothing, or throws after rolling back |
| `findAll()` | `SELECT ... ORDER BY id` | `List<Book>` |
| `findById(id)` | `SELECT ... WHERE id = ?` | `Optional<Book>` |
| `findPublishedSince(year)` | `SELECT ... WHERE published_year >= ? ORDER BY ...` | `List<Book>` |
| `update(book)` | `UPDATE ... WHERE id = ?` | `true` if a row changed |
| `deleteById(id)` | `DELETE ... WHERE id = ?` | `true` if a row was deleted |
| `count()` | `SELECT COUNT(*)` | `int` |

Each method opens its own connection and closes it, which is why the URL carries `DB_CLOSE_DELAY=-1`. The projects run with `mvn -q compile exec:java`; the `exec-maven-plugin` (3.8.0) names the main class in each `pom.xml`, as in lesson 30.

```bash
cd code/part-3-spring-boot/41-sql-and-jdbc/jdbc-books
mvn -q compile exec:java
```

```text
-- insert the seed books
inserted Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
inserted Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
inserted Book[id=3, title=Head First Design Patterns, author=Eric Freeman, year=2004]
-- findAll
Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
Book[id=3, title=Head First Design Patterns, author=Eric Freeman, year=2004]
-- findById
2  -> Optional[Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]]
99 -> Optional.empty
-- published since 2005, newest first
Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
-- update and delete
inserted Book[id=4, title=Refactoring, author=Martin Fowler, year=1999]
update id 4: true
update id 99: false
delete id 3: true
delete id 3 again: false
Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
Book[id=4, title=Refactoring (2nd ed.), author=Martin Fowler, year=2018]
-- insertAll in one transaction, the 2nd book has no author
failed: NULL not allowed for column "AUTHOR"; SQL statement:
INSERT INTO book (title, author, published_year) VALUES (?, ?, ?) [23502-252]
rows after rollback: 3
```

The ids 1–4 come from the identity column, not from the code. In the last step the first book of `insertAll` was inserted, the second hit `NOT NULL`, and the rollback took the first one back out, so the count stays at 3. (`[23502-252]` at the end of H2's messages is H2's error code and its build number.)

### What the ORM will remove

`BookDao` is about 150 lines for one table with four columns. Most of them are the same few moves repeated in every method:

```mermaid
flowchart TB
    subgraph REP["repeated in every DAO method"]
        R1["open Connection"] --> R2["prepare SQL"]
        R2 --> R3["setXxx for each parameter"]
        R3 --> R4["execute"]
        R4 --> R5["loop over ResultSet,<br/>getXxx for each column"]
        R5 --> R6["close everything,<br/>handle SQLException"]
    end
    subgraph OWN["actually specific to the method"]
        U1["the SQL"]
        U2["the parameter values"]
        U3["column-to-field mapping"]
    end
```

Add a column and you edit the `CREATE TABLE`, every `SELECT` list, every `INSERT` and `UPDATE`, every `setXxx` index, and `mapRow`; miss one and the compiler won't notice. [Exercise 6](../../code/part-3-spring-boot/41-sql-and-jdbc/ex6-row-mapper/) writes the repeated part once, as Spring's `JdbcTemplate` does. An **ORM** (object-relational mapper) goes further and generates the SQL and the mapping from the class itself; that's lesson 42, where Spring Data JPA replaces the bookshelf's in-memory repository.

---

## Exercises

Each exercise is its own small Maven project in [`code/part-3-spring-boot/41-sql-and-jdbc/`](../../code/part-3-spring-boot/41-sql-and-jdbc/), with H2 as the only dependency and an in-memory database that lives only while the program runs. Run each from inside its folder:

```bash
cd code/part-3-spring-boot/41-sql-and-jdbc/ex1-sql-basics
mvn -q compile exec:java
# ...and the same in ex2-sql-injection, ex3-join, ex4-transactions, ex5-nulls-and-types, ex6-row-mapper
```

Several exercises print only the first line of H2's error messages; the rest repeats the SQL statement.

### 1. SQL basics: [`ex1-sql-basics/`](../../code/part-3-spring-boot/41-sql-and-jdbc/ex1-sql-basics/)

```text
> CREATE TABLE book (id BIGINT PRIMARY KEY, title VARCHAR(200), year INT)
  SQLException (SQLState 42001): Syntax error in SQL statement "CREATE TABLE book (id BIGINT PRIMARY KEY, title VARCHAR(200), [*]year INT)"; expected "identifier"; SQL statement:
> CREATE TABLE book ( ...
  update count: 0
> INSERT INTO book (id, title, author, published_year) VALUES ...
  update count: 3
> SELECT * FROM book
  ID | TITLE | AUTHOR | PUBLISHED_YEAR
  1 | Effective Java | Joshua Bloch | 2018
  2 | Clean Code | Robert C. Martin | 2008
  3 | Head First Design Patterns | Eric Freeman | 2004
> SELECT title, published_year FROM book WHERE published_year < 2010 ORDER BY published_year
  TITLE | PUBLISHED_YEAR
  Head First Design Patterns | 2004
  Clean Code | 2008
> SELECT title FROM book WHERE author LIKE '%Martin%'
  TITLE
  Clean Code
> INSERT INTO book (id, title, author) VALUES (1, 'Duplicate', 'Someone')
  SQLException (SQLState 23505): Unique index or primary key violation: "PUBLIC.CONSTRAINT_1 PRIMARY KEY ON PUBLIC.BOOK(ID) ( /* key:1 */ CAST(1 AS BIGINT), 'Effective Java', 'Joshua Bloch', 2018)"; SQL statement:
> UPDATE book SET published_year = 2009 WHERE id = 2
  update count: 1
> UPDATE book SET published_year = 2000 WHERE author = 'Nobody'
  update count: 0
> DELETE FROM book WHERE published_year < 2005
  update count: 1
> SELECT COUNT(*) AS books, MIN(published_year) AS oldest FROM book
  BOOKS | OLDEST
  2 | 2009
```

Every statement goes through `Statement.execute()`, which says whether a `ResultSet` came back; `ResultSetMetaData` supplies the column names, so one print method handles any query. The first line is the reserved-word `YEAR` error from above.

### 2. SQL injection: [`ex2-sql-injection/`](../../code/part-3-spring-boot/41-sql-and-jdbc/ex2-sql-injection/)

```text
input: Joshua Bloch
  concatenated: [Effective Java]
  prepared:     [Effective Java]
input: Tim O'Reilly
  concatenated: SQLException: Syntax error in SQL statement "SELECT title FROM book WHERE author = 'Tim O'Reilly[*]'"; SQL statement:
  prepared:     []
input: ' OR '1'='1
  concatenated: [Effective Java, Clean Code, Head First Design Patterns]
  prepared:     []
input: ' UNION SELECT password FROM app_user --
  concatenated: [s3cret!]
  prepared:     []
```

For normal input both versions agree. For the other three, the concatenated query breaks or leaks data, while the prepared one just searches for an author with that odd name and finds none.

### 3. Two tables and JOINs: [`ex3-join/`](../../code/part-3-spring-boot/41-sql-and-jdbc/ex3-join/)

```text
-- INNER JOIN: every book with its author's name
Head First Design Patterns | Eric Freeman
Effective Java | Joshua Bloch
Clean Architecture | Robert C. Martin
Clean Code | Robert C. Martin
-- LEFT JOIN + GROUP BY: books per author, authors with none included
Robert C. Martin | 2
Eric Freeman | 1
Joshua Bloch | 1
Kathy Sierra | 0
-- JOIN with a parameter: books by one author
Clean Code
Clean Architecture
-- the foreign key protects the link
Referential integrity constraint violation: "CONSTRAINT_1F: PUBLIC.BOOK FOREIGN KEY(AUTHOR_ID) REFERENCES PUBLIC.AUTHOR(ID) (CAST(99 AS BIGINT))"; SQL statement:
Referential integrity constraint violation: "CONSTRAINT_1F: PUBLIC.BOOK FOREIGN KEY(AUTHOR_ID) REFERENCES PUBLIC.AUTHOR(ID) (CAST(2 AS BIGINT))"; SQL statement:
```

The inner join drops Kathy Sierra, who has no books; the `LEFT JOIN` keeps her, and `COUNT(b.id)` counts 0 because her book columns are `NULL`. The last two lines are the foreign key refusing a book for author 99 and the deletion of an author who still has books.

### 4. Transactions: [`ex4-transactions/`](../../code/part-3-spring-boot/41-sql-and-jdbc/ex4-transactions/)

```text
start:      loans=0 copies=[2,1,0]
-- 1. auto-commit (the default): each statement commits on its own
auto-commit is true
failed: Check constraint violation: "COPIES_NOT_NEGATIVE: "; SQL statement:
after:      loans=1 copies=[2,1,0]  <- a loan for a book nobody got
-- 2. the same in a transaction, rolled back on failure
failed, rolled back: Check constraint violation: "COPIES_NOT_NEGATIVE: "; SQL statement:
after:      loans=0 copies=[2,1,0]
-- 3. a successful transaction, seen from a second connection
before commit, this connection:  loans=1 copies=[2,0,0]
before commit, other connection: loans=0 copies=[2,1,0]
after commit,  other connection: loans=1 copies=[2,0,0]
```

In auto-commit mode the loan insert is already permanent when the copy update fails, leaving the data inconsistent. In a transaction, `rollback()` removes it. Part 3 shows that the connection making the change sees it at once, while a second connection sees it only after `commit()`.

### 5. NULL, types and generated keys: [`ex5-nulls-and-types/`](../../code/part-3-spring-boot/41-sql-and-jdbc/ex5-nulls-and-types/)

```text
generated id: 1
generated id: 2
-- Effective Java
getInt:              2018  wasNull=false
getObject Integer:   2018
getBigDecimal:       45.99
getObject LocalDate: 2026-12-01
-- Untitled Draft
getInt:              0  wasNull=true
getObject Integer:   null
getBigDecimal:       null
getObject LocalDate: null
```

For the draft, whose year is `NULL`, `getInt` returns `0`, which looks like a real year; only `wasNull()` or `getObject(..., Integer.class)` reveal the missing value. Object-typed getters such as `getBigDecimal` return `null` directly.

### 6. A tiny query helper: [`ex6-row-mapper/`](../../code/part-3-spring-boot/41-sql-and-jdbc/ex6-row-mapper/)

```text
inserted: 3
Book[id=1, title=Effective Java, author=Joshua Bloch, year=2018]
Book[id=2, title=Clean Code, author=Robert C. Martin, year=2008]
Book[id=3, title=Head First Design Patterns, author=Eric Freeman, year=2004]
before 2010: [Clean Code, Head First Design Patterns]
by a Martin: [TitleAndYear[title=Clean Code, year=2008]]
count: 3
query failed: SELECT * FROM books
  cause: Table "BOOKS" not found; SQL statement:
```

[`MiniJdbc`](../../code/part-3-spring-boot/41-sql-and-jdbc/ex6-row-mapper/src/main/java/com/example/jdbc/MiniJdbc.java) holds the connection, parameter and loop code once; each query passes only SQL, values and a `RowMapper` lambda. It also wraps the checked `SQLException` in an unchecked exception, which is what Spring's `JdbcTemplate` does with its own `RowMapper` interface.

## Recap

- A relational database stores rows in tables, outlives the program, and enforces constraints: `PRIMARY KEY`, `NOT NULL`, `CHECK`, and foreign keys (`REFERENCES`).
- SQL CRUD: `CREATE TABLE`, `INSERT`, `SELECT ... WHERE ... ORDER BY`, `UPDATE ... WHERE`, `DELETE ... WHERE`. Forgetting `WHERE` affects every row. `JOIN ... ON` combines tables; `LEFT JOIN` keeps unmatched rows.
- JDBC is an API of interfaces in `java.sql`; a driver jar (H2 here) implements them and is found automatically. A URL such as `jdbc:h2:mem:books;DB_CLOSE_DELAY=-1` picks the driver and the database.
- `Connection` → `PreparedStatement` → `ResultSet`, all closed with try-with-resources. `executeQuery` returns rows, `executeUpdate` an update count. Parameters and columns count from 1.
- Always pass outside values through `?` parameters. String concatenation allows SQL injection.
- Mapping is manual: one `getXxx` per column into a `new Book(...)`, one `setXxx` per `?`. Watch `getInt` returning 0 for `NULL`; read generated ids with `RETURN_GENERATED_KEYS`.
- Auto-commit saves each statement at once. For changes that belong together, `setAutoCommit(false)`, then `commit()` or `rollback()`.
- The repeated JDBC boilerplate is what `JdbcTemplate` and ORMs remove; lesson 42 replaces it with Spring Data JPA.

---

<!-- nav -->
[← 40 — Layered architecture & DTOs](40-layered-architecture-and-dtos.md) · [📋 Roadmap](../ROADMAP.md) · [42 — ORM & Spring Data JPA →](42-orm-and-spring-data-jpa.md)
<!-- /nav -->
