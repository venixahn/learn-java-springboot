# 42 — ORM and Spring Data JPA

<!-- nav -->
[← 41 — Databases: SQL & JDBC](41-sql-and-jdbc.md) · [📋 Roadmap](../ROADMAP.md) · [43 — Validation & error handling →](43-validation-and-error-handling.md)
<!-- /nav -->

> **Goal:** Let an ORM write the SQL and the row mapping from lesson 41: map `Book` to a table with JPA annotations, replace the bookshelf's in-memory repository with a Spring Data JPA interface on H2, read the SQL Hibernate generates, and wrap changes in `@Transactional`.

## Where we are

[Lesson 41](41-sql-and-jdbc.md) stored books in H2 with plain JDBC. It worked, but `BookDao` was about 150 lines for one table, and most of them were the same moves in every method: open a connection, prepare SQL, call `setXxx` per parameter, loop over the `ResultSet`, call `getXxx` per column, close everything. [Lesson 40](40-layered-architecture-and-dtos.md) hid storage behind a `BookRepository` interface, implemented by a map. This lesson keeps the interface and deletes the implementation: Spring Data JPA writes it at startup, and Hibernate writes the SQL.

## The ORM idea

An **ORM** (object-relational mapper) knows how a class corresponds to a table. You describe the mapping once, on the class, and the ORM generates the `INSERT`, `SELECT`, `UPDATE` and `DELETE` statements and copies values between rows and objects.

```mermaid
flowchart LR
    subgraph JAVA["Java: class Book"]
        F1["Long id"]
        F2["String title"]
        F3["String author"]
        F4["int year"]
    end
    subgraph SQL["table book"]
        C1["id BIGINT, identity"]
        C2["title VARCHAR(200)"]
        C3["author VARCHAR(100)"]
        C4["published_year INT"]
    end
    F1 <--> C1
    F2 <--> C2
    F3 <--> C3
    F4 <--> C4
```

Objects have references, tables have foreign keys; Java names are camelCase, SQL names are not. The ORM bridges that gap, but it still sends SQL underneath, so lesson 41 remains the foundation.

### JPA, Hibernate, Spring Data: three different things

| Name | What it is | Package / artifact |
| --- | --- | --- |
| **JPA** (Jakarta Persistence) | a *specification*: annotations (`@Entity`, `@Id`, ...) and interfaces (`EntityManager`), no implementation | `jakarta.persistence`, `jakarta.persistence-api` 3.2.0 |
| **Hibernate ORM** | the most widely used JPA *implementation*: generates SQL, maps rows, tracks changes | `org.hibernate.orm:hibernate-core` 7.4.15.Final |
| **Spring Data JPA** | a Spring layer on top: you declare a repository *interface*, it generates the class | `org.springframework.data:spring-data-jpa` 4.2.0 |

```mermaid
flowchart TB
    SVC["BookService"] --> REPO["BookRepository<br/>(our interface)"]
    REPO --> SD["Spring Data JPA<br/>generated implementation"]
    SD --> EM["JPA EntityManager API"]
    EM --> HIB["Hibernate ORM<br/>writes SQL, maps rows"]
    HIB --> POOL["HikariCP connection pool"]
    POOL --> JDBC["JDBC + H2 driver<br/>(lesson 41)"]
    JDBC --> DB[("H2 in-memory database")]
```

It's the same facade-and-provider split as JDBC and its drivers (lesson 41) or SLF4J and Logback (lesson 30): code written against JPA could switch to another implementation such as EclipseLink. In practice, Spring Boot uses Hibernate.

---

## The dependencies

The bookshelf's `pom.xml` gains two dependencies. Both versions come from the Spring Boot 4.2.0 parent:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>
```

`runtime` scope: our code never imports an H2 class, it only needs the driver when it runs. According to `mvn dependency:tree`, the starter brings `spring-boot-starter-jdbc` with HikariCP 7.1.0, Spring Data JPA 4.2.0, Hibernate ORM 7.4.15.Final with the Jakarta Persistence 3.2.0 API, and Boot 4's auto-configuration modules for them (`spring-boot-jdbc`, `spring-boot-jpa`, `spring-boot-hibernate`, `spring-boot-data-jpa`).

**HikariCP** is a **connection pool**: it keeps a few connections open and lends them out, instead of a new `DriverManager.getConnection` per method as in lesson 41. With H2 on the classpath and no `spring.datasource.url` set, Boot creates an **embedded** in-memory database with a random name. No URL, user or password to configure.

## `Book` becomes an entity

[`Book`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/src/main/java/com/example/bookshelf/domain/Book.java) was a record. A JPA entity can't be one: JPA requires a non-final class with a `public` or `protected` no-argument constructor, because Hibernate creates an empty object and then sets its fields. A record is final, has no such constructor, and its fields are final. So `Book` becomes a class:

```java
@Entity
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 100)
    private String author;

    @Column(name = "published_year", nullable = false)
    private int year;

    protected Book() { }                       // for JPA only

    public Book(Long id, String title, String author, int year) { ... }

    public Long id() { return id; }            // record-style accessor names, kept on purpose
    public String title() { return title; }
    // author(), year(), change(title, author, year), toString()
}
```

| Annotation | Meaning | Lesson 41 equivalent |
| --- | --- | --- |
| `@Entity` | this class is mapped to a table (named `book` by default) | `CREATE TABLE book` |
| `@Id` | this field is the primary key | `PRIMARY KEY` |
| `@GeneratedValue(strategy = IDENTITY)` | the database picks the id | `GENERATED BY DEFAULT AS IDENTITY` + `RETURN_GENERATED_KEYS` |
| `@Column(nullable = false, length = 200)` | column details | `VARCHAR(200) NOT NULL` |
| `@Column(name = "published_year")` | a different column name | `rs.getInt("published_year")` in `mapRow` |

The accessors keep the record's names (`id()`, `title()`, ...) and the four-argument constructor stays, so `BookService`, `BookSeeder` and `BookResponse.from` compile unchanged at those call sites. `getTitle()`-style getters are the more common convention for entities. Hibernate doesn't care either way: because `@Id` sits on a field, it reads and writes the fields directly.

### Why `published_year`, again

Without `@Column(name = ...)`, Hibernate names the column after the field, `year`, and H2 rejects it exactly as in lesson 41, because `YEAR` is a reserved word. A run without that annotation, trimmed:

```text
Hibernate: create table book (year integer not null, id bigint generated by default as identity, author varchar(100) not null, title varchar(200) not null, primary key (id))
... WARN ... o.h.t.s.i.ExceptionHandlerLoggedImpl     : GenerationTarget encountered exception accepting command : Error executing DDL "create table book (year integer not null, ...)" via JDBC [Syntax error in SQL statement "create table book ([*]year integer not null, ...)"; expected "identifier";]
...
... ERROR ... o.s.boot.SpringApplication               : Application run failed
org.springframework.dao.InvalidDataAccessResourceUsageException: Could not prepare statement [Table "BOOK" not found (this database is empty); SQL statement:
```

Hibernate only logs a warning when `CREATE TABLE` fails; the error surfaces at the first `INSERT`, when the seeder runs. The Java field stays `year`; only the column name changes.

### Where the table comes from

With an embedded database, Spring Boot sets Hibernate's schema mode (`spring.jpa.hibernate.ddl-auto`) to `create-drop`: at startup Hibernate drops and creates the tables from the entities, at shutdown it drops them. That's convenient for learning and tests. For a real database you set it to `validate` or `none` and manage the schema with SQL scripts or a migration tool such as Flyway; lesson 46 returns to that with PostgreSQL. [Exercise 1](#1-what-each-field-becomes-ex1-entity-mapping) shows the columns Hibernate creates for dates, decimals, enums and nullable fields.

## The repository: an interface and nothing else

`InMemoryBookRepository` is deleted. [`BookRepository`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/src/main/java/com/example/bookshelf/repository/BookRepository.java) now extends Spring Data's `JpaRepository`:

```java
public interface BookRepository extends JpaRepository<Book, Long> {   // entity type, id type

    List<Book> findByAuthorContainingIgnoreCaseOrderById(String author);

    @Query("select b from Book b where lower(b.title) like lower(concat('%', :word, '%')) order by b.title")
    List<Book> searchByTitle(@Param("word") String word);
}
```

`JpaRepository<Book, Long>` already declares `findAll`, `findAll(Sort)`, `findById`, `save`, `saveAll`, `existsById`, `delete`, `deleteById`, `count` and more: the methods lesson 40's interface copied by name. At startup Spring Data finds every interface that extends a repository type, and creates an object implementing it (a proxy). That object is the `bookRepository` bean the service receives; a call such as `findById(2)` goes through it to Hibernate's `EntityManager`, which runs the `SELECT` and builds the `Book`. The generated repositories also translate database exceptions into Spring's `DataAccessException` family, the same job `@Repository` did for the in-memory class.

### Derived queries: the method name is the query

`findByAuthorContainingIgnoreCaseOrderById` is a **derived query**. Spring Data splits the name at startup and builds a query from the parts. Property names are the Java field names (`year`), not the column names (`published_year`).

```mermaid
flowchart LR
    N["findByAuthorContainingIgnoreCaseOrderById"] --> P1["find...By<br/>a SELECT"]
    N --> P2["Author<br/>the field author"]
    N --> P3["Containing<br/>LIKE with % on both sides"]
    N --> P4["IgnoreCase<br/>upper() on both sides"]
    N --> P5["OrderById<br/>ORDER BY id"]
    P1 & P2 & P3 & P4 & P5 --> Q["select ... from book<br/>where upper(author) like upper(?)<br/>order by id"]
```

| Keyword | Example | SQL condition |
| --- | --- | --- |
| (none) | `findByAuthor(a)` | `author = ?` |
| `And`, `Or` | `findByAuthorAndYearGreaterThan(a, y)` | `author = ? and published_year > ?` |
| `LessThan`, `GreaterThanEqual`, `Between` | `findByYearBetween(from, to)` | `published_year between ? and ?` |
| `Containing`, `StartingWith` | `findByTitleContaining(s)` | `title like ?` with `%` added |
| `OrderBy...Desc` | `findByAuthorOrderByYearDesc(a)` | `order by published_year desc` |
| `First`, `Top3` | `findFirstByOrderByYearDesc()` | `fetch first ? rows only` |
| `countBy`, `existsBy` | `countByAuthor(a)` | `select count(...)` |

A misspelled property is not a compile error (the compiler sees only an interface method), but the application refuses to start, with `No property 'publisher' found for type 'Book'`. [Exercise 2](#2-derived-queries-and-their-sql-ex2-derived-queries) runs nine derived queries and prints each SQL statement.

### `@Query`: writing the query yourself

When a name would get too long, or the query needs something names can't express, `@Query` takes the query text. It is written in **JPQL** (Jakarta Persistence Query Language; Hibernate calls its superset HQL), which looks like SQL but talks about **entities and fields**: `Book b` and `b.title`, not the table `book`. Hibernate translates it to the database's SQL dialect. `:word` is a named parameter, bound like a `?` in a `PreparedStatement`, so it's safe from SQL injection (lesson 41). `@Query(value = "...", nativeQuery = true)` sends plain SQL instead, for database-specific features.

The bookshelf uses it for a new endpoint, `GET /books/search?title=...`, in [`BookController`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/src/main/java/com/example/bookshelf/web/BookController.java).

## Seeing the SQL

An ORM that writes SQL for you is only safe if you can see it. [`application.properties`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/src/main/resources/application.properties) gains:

```properties
spring.jpa.show-sql=true
spring.jpa.open-in-view=false
```

`show-sql` prints each statement to standard output as `Hibernate: ...`. It shows `?` for parameters. To see the values too, the `dev` profile turns on a Hibernate logger in [`application-dev.properties`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/src/main/resources/application-dev.properties):

```properties
logging.level.org.hibernate.orm.jdbc.bind=TRACE
```

The `dev` log for `GET /books?author=martin`, trimmed (`...` replaces timestamp, PID and thread):

```text
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where upper(b1_0.author) like upper(?) escape '\' order by b1_0.id
... TRACE ... org.hibernate.orm.jdbc.bind              : binding parameter (1:VARCHAR) <- [%martin%]
```

`b1_0` is a table alias Hibernate makes up. The `%` signs were added for `Containing`, and the value went in as a parameter, never into the SQL text.

`open-in-view=false` turns off a Spring Boot default that keeps the database session open for the whole web request, until the JSON is written. Left unset, it is on, and Boot logs a startup warning (`spring.jpa.open-in-view is enabled by default...`) asking you to decide explicitly. Off is the stricter choice: all database work happens in the service, and lazy loading outside it fails loudly ([exercise 5](#5-relationships-ex5-relationships)).

---

## `@Transactional`

Lesson 41 grouped statements with `setAutoCommit(false)`, `commit()` and `rollback()`. Spring does the same with one annotation:

```java
@Transactional
public Optional<Book> update(long id, String title, String author, int year) {
    Optional<Book> book = repository.findById(id);
    book.ifPresent(b -> {
        b.change(title, author, year);       // no save() call
        notifier.send("updated #" + id + " " + title);
    });
    return book;
}
```

The bean Spring injects is a **proxy** (a generated subclass, `BookService$$SpringCGLIB$$0`), which wraps every `@Transactional` method:

```mermaid
sequenceDiagram
    participant C as BookController
    participant P as proxy of BookService
    participant S as BookService.update
    participant TM as transaction manager
    C->>P: update(4, ...)
    P->>TM: begin (setAutoCommit false)
    P->>S: call the real method
    S-->>P: returns normally
    P->>TM: flush changes, then commit
    Note over P,TM: if it throws an unchecked exception:<br/>rollback instead
    P-->>C: the result
```

Rules worth knowing ([exercise 3](#3-commit-and-rollback-ex3-transactional) shows the first one):

- It rolls back on unchecked exceptions (`RuntimeException`, `Error`). A **checked** exception commits, unless you add `rollbackFor = Exception.class`.
- The proxy only sees calls coming from outside the bean. A `@Transactional` method called from another method of the same class runs without the proxy.
- Repository methods are transactional on their own: each `save` is its own short transaction, and reads such as `findById` run in a `readOnly` one (a hint that lets Hibernate skip dirty checking). `@Transactional` on the service makes several calls one unit.

### Managed entities and dirty checking

Inside a transaction, Hibernate keeps a **persistence context**: every entity it loaded or saved, keyed by id. Those entities are **managed**. When the transaction commits (more precisely, at the **flush** just before), Hibernate compares each managed entity with the state it loaded, and writes an `UPDATE` for any that changed. That's **dirty checking**, and it's why `update` has no `save()`.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> New: new Book(...)
    New --> Managed: save() / persist
    Managed --> Managed: findById again,<br/>same object returned
    Managed --> Detached: transaction ends
    Detached --> Managed: save() merges its state<br/>into a managed copy
    Managed --> Removed: delete()
    Removed --> [*]: DELETE at commit
```

The bookshelf's log shows it: the notifier runs inside the method, and the `UPDATE` follows at commit. [Exercise 4](#4-the-persistence-context-ex4-persistence-context) also shows two `findById` calls in one transaction returning the same object with one `SELECT`, and a change made outside a transaction being silently lost.

## What lesson 41 did by hand

| Lesson 41 (`BookDao`, JDBC) | Lesson 42 (Spring Data JPA) |
| --- | --- |
| `DriverManager.getConnection(url, ...)` in every method | HikariCP pool, configured by Spring Boot |
| `INSERT`, `SELECT`, `UPDATE`, `DELETE` strings | generated by Hibernate; derived from method names; `@Query` when needed |
| `setString(1, ...)`, `setInt(3, ...)` | parameter binding by Hibernate |
| `mapRow(rs)`: `getLong`, `getString`, `getInt` | Hibernate fills the entity's fields |
| `setAutoCommit(false)`, `commit()`, `rollback()` | `@Transactional` |
| checked `SQLException` everywhere | unchecked `DataAccessException` subclasses |

What did *not* go away: the database, the SQL (now generated, and worth reading in the log), primary keys, constraints and transactions. When a query is slow or wrong, lesson 41's knowledge is how you find out why.

---

## Full example: the bookshelf on JPA

[`bookshelf/`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/) starts as a copy of lesson 40's project. The HTTP API is unchanged, plus one search endpoint. Besides the `pom.xml` and properties changes above, `InMemoryBookRepository` is deleted, and `BookSeeder`, `BookRequest`, `BookResponse`, `StartupReport` and the notifiers are unchanged. `BookSeeder` still calls `repository.save(new Book(null, ...))` three times, now producing three `INSERT`s; with the `prod` profile (seed-data false) it logs `bookshelf.seed-data=false, starting empty`, and `GET /books` returns `[]`.

| File | Change |
| --- | --- |
| [`Book`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/src/main/java/com/example/bookshelf/domain/Book.java) | record → `@Entity` class with the same constructor and accessor names, plus `change(...)` |
| [`BookRepository`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/src/main/java/com/example/bookshelf/repository/BookRepository.java) | extends `JpaRepository<Book, Long>`; one derived query, one `@Query` |
| [`BookService`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/src/main/java/com/example/bookshelf/service/BookService.java) | `list` calls `findAll(Sort.by("id"))` and the renamed derived query (a JPA `findAll` has no guaranteed order); `@Transactional` on `add`, `update`, `delete`; `update` changes the loaded entity instead of saving a new one; `delete` calls `repository.delete(book)`; new `searchByTitle` |
| [`BookController`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf/src/main/java/com/example/bookshelf/web/BookController.java) | new `GET /books/search?title=...` |

### Running it

```bash
cd code/part-3-spring-boot/42-orm-and-spring-data-jpa/bookshelf
mvn -q package
java -jar target/bookshelf-0.0.1-SNAPSHOT.jar
```

The startup, trimmed (`...` replaces timestamps, PIDs and the logger padding, and some lines):

```text
... .s.d.r.c.RepositoryConfigurationDelegate : Bootstrapping Spring Data JPA repositories in DEFAULT mode.
... .s.d.r.c.RepositoryConfigurationDelegate : Finished Spring Data repository scanning in 51 ms. Found 1 JPA repository interface.
...
... com.zaxxer.hikari.pool.HikariPool        : HikariPool-1 - Added connection conn0: url=jdbc:h2:mem:fcc3938b-5cc1-4a51-90a1-fb612d4d5a33 user=SA
... org.hibernate.orm.core                   : HHH000001: Hibernate ORM core version 7.4.15.Final
...
Hibernate: drop table if exists book cascade 
Hibernate: create table book (published_year integer not null, id bigint generated by default as identity, author varchar(100) not null, title varchar(200) not null, primary key (id))
...
... c.e.bookshelf.BookshelfApplication       : Started BookshelfApplication in 5.421 seconds (process running for 6.006)
Hibernate: insert into book (author,title,published_year,id) values (?,?,?,default)
Hibernate: insert into book (author,title,published_year,id) values (?,?,?,default)
Hibernate: insert into book (author,title,published_year,id) values (?,?,?,default)
Hibernate: select count(*) from book b1_0
... com.example.bookshelf.BookSeeder         : seeded 3 books
...
  repository: bookRepository
...
```

The random database name in the URL is Boot's embedded default. The bean list (from `StartupReport`) now shows `bookRepository`, the generated one, where lesson 40 had `inMemoryBookRepository`. The same requests as lesson 40, reads then writes, each followed by the SQL the server printed for it:

```text
$ curl -s localhost:8080/books
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008},{"id":3,"title":"Head First Design Patterns","author":"Eric Freeman","year":2004}]
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 order by b1_0.id

$ curl -s 'localhost:8080/books?author=martin'
[{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008}]
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where upper(b1_0.author) like upper(?) escape '\' order by b1_0.id

$ curl -s 'localhost:8080/books/search?title=java'
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}]
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where lower(b1_0.title) like lower(('%'||?||'%')) escape '' order by b1_0.title

$ curl -i -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Refactoring","author":"Martin Fowler","year":2018}'
HTTP/1.1 201 
Location: /books/4
Content-Type: application/json
Transfer-Encoding: chunked
Date: Tue, 15 Dec 2026 01:49:37 GMT

{"id":4,"title":"Refactoring","author":"Martin Fowler","year":2018}
Hibernate: insert into book (author,title,published_year,id) values (?,?,?,default)
[notify] added #4 Refactoring

$ curl -s -X PUT localhost:8080/books/4 -H 'Content-Type: application/json' -d '{"title":"Refactoring (2nd ed.)","author":"Martin Fowler","year":2018}'
{"id":4,"title":"Refactoring (2nd ed.)","author":"Martin Fowler","year":2018}
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where b1_0.id=?
[notify] updated #4 Refactoring (2nd ed.)
Hibernate: update book set author=?,title=?,published_year=? where id=?

$ curl -s -X PUT localhost:8080/books/99 -H 'Content-Type: application/json' -d '{"title":"X","author":"Y","year":2000}' -o /dev/null -w '%{http_code}\n'
404
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where b1_0.id=?

$ curl -s -X DELETE localhost:8080/books/4 -o /dev/null -w '%{http_code}\n'
204
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where b1_0.id=?
[notify] removed #4 Refactoring (2nd ed.)
Hibernate: delete from book where id=?
```

Reading it:

- **The id 4 came from the identity column.** `INSERT ... values (?,?,?,default)` lets H2 choose it, and Hibernate reads it back, just like `RETURN_GENERATED_KEYS` in lesson 41.
- **The `UPDATE` comes after the notification.** The service only changed the managed entity; Hibernate wrote the change when the transaction committed, after the method returned. The same holds for `DELETE`.
- **A missing id is one `SELECT` that finds nothing**, and the controller turns the empty `Optional` into a 404 as before.
- **The JSON is identical to lesson 40's.** Clients can't tell that the storage changed. At shutdown, `create-drop` prints `drop table if exists book cascade`, and the data is gone: the database is still in memory.

H2 also ships a small web console for looking into the database. In Boot 4 it needs the separate `spring-boot-h2console` module and `spring.h2.console.enabled=true`, then serves it at `/h2-console`; the bookshelf doesn't add it.

---

## Exercises

Each exercise is its own small Spring Boot 4.2.0 project in [`code/part-3-spring-boot/42-orm-and-spring-data-jpa/`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/) with `spring-boot-starter-data-jpa` and `h2`, no web server. Each sets `spring.jpa.show-sql=true`, turns the banner and framework log lines below `WARN` off, and runs a `CommandLineRunner`, so the output is the program's own lines between the SQL Hibernate prints. The `drop table` and `create table` lines come from `create-drop`; the blocks below leave them out (and the final `drop` at shutdown) except in exercise 1.

```bash
cd code/part-3-spring-boot/42-orm-and-spring-data-jpa/ex1-entity-mapping
mvn -q package
java -jar target/ex1-entity-mapping-0.0.1-SNAPSHOT.jar
# ...the same in ex2-derived-queries, ex3-transactional, ex4-persistence-context, ex5-relationships
```

### 1. What each field becomes: [`ex1-entity-mapping/`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/ex1-entity-mapping/)

```text
Hibernate: drop table if exists editions cascade 
Hibernate: create table editions (in_print boolean not null, pages integer, price numeric(6,2), published_on date, id bigint generated by default as identity, isbn varchar(13) unique, title varchar(200) not null, genre enum ('FICTION','HISTORY','PROGRAMMING'), primary key (id))
-- save two editions
Hibernate: insert into editions (genre,in_print,isbn,pages,price,published_on,title,id) values (?,?,?,?,?,?,?,default)
Hibernate: insert into editions (genre,in_print,isbn,pages,price,published_on,title,id) values (?,?,?,?,?,?,?,default)
-- read them back with findById
Hibernate: select e1_0.id,e1_0.genre,e1_0.in_print,e1_0.isbn,e1_0.pages,e1_0.price,e1_0.published_on,e1_0.title from editions e1_0 where e1_0.id=?
Edition[id=1, title=Effective Java, isbn=9780134685991, publishedOn=2018-01-06, price=45.99, pages=412, inPrint=true, genre=PROGRAMMING, label=null]
Hibernate: select e1_0.id,e1_0.genre,e1_0.in_print,e1_0.isbn,e1_0.pages,e1_0.price,e1_0.published_on,e1_0.title from editions e1_0 where e1_0.id=?
Edition[id=2, title=Untitled Draft, isbn=null, publishedOn=null, price=null, pages=null, inPrint=false, genre=FICTION, label=null]
-- the raw rows, read with plain SQL
{IN_PRINT=true, PAGES=412, PRICE=45.99, PUBLISHED_ON=2018-01-06, ID=1, ISBN=9780134685991, TITLE=Effective Java, GENRE=PROGRAMMING}
{IN_PRINT=false, PAGES=null, PRICE=null, PUBLISHED_ON=null, ID=2, ISBN=null, TITLE=Untitled Draft, GENRE=FICTION}
```

`@Table(name = "editions")` renames the table; camelCase fields become snake_case columns (`publishedOn` → `published_on`). The primitive `boolean` gets `not null`, the wrapper `Integer` may be `NULL` and comes back as a real `null` (no `wasNull()` trap as in lesson 41). `@Enumerated(STRING)` stores the enum's name. The `@Transient` `label` has no column, so it's `null` after loading.

### 2. Derived queries and their SQL: [`ex2-derived-queries/`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/ex2-derived-queries/)

The output after the five `INSERT`s, with two of the nine queries cut (`...`):

```text
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where b1_0.author=?
   findByAuthor("Joshua Bloch") -> [Effective Java (2018), Java Puzzlers (2005)]
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where b1_0.published_year<? order by b1_0.published_year
   findByYearLessThanOrderByYear(2008) -> [Head First Design Patterns (2004), Java Puzzlers (2005)]
...
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where upper(b1_0.title) like upper(?) escape '\'
   findByTitleContainingIgnoreCase("CLEAN") -> [Clean Code (2008), Clean Architecture (2017)]
...
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 where b1_0.author like ? escape '\' or b1_0.published_year>=?
   findByAuthorStartingWithOrYearGreaterThanEqual("Eric", 2017) -> [Effective Java (2018), Clean Architecture (2017), Head First Design Patterns (2004)]
Hibernate: select b1_0.id,b1_0.author,b1_0.title,b1_0.published_year from book b1_0 order by b1_0.published_year desc fetch first ? rows only
   findFirstByOrderByYearDesc() -> Optional[Effective Java (2018)]
Hibernate: select count(b1_0.id) from book b1_0 where b1_0.author=?
   countByAuthor("Joshua Bloch") -> 2
Hibernate: select b1_0.id from book b1_0 where b1_0.title=? fetch first ? rows only
   existsByTitle("Refactoring") -> false
```

Each method name maps visibly onto its `WHERE` and `ORDER BY`; `year` in the name became `published_year` in the SQL. The return type matters too: `Optional` for `First`, `long` for `countBy`, `boolean` for `existsBy`. The repository's comment holds the real startup error for a method named after a field that doesn't exist.

### 3. Commit and rollback: [`ex3-transactional/`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/ex3-transactional/)

```text
Hibernate: delete from book b1_0
-- 1. without @Transactional
Hibernate: insert into book (author,title,id) values (?,?,default)
failed: DataIntegrityViolationException: not-null property references a null or transient value for entity com.example.tx.Book.author
Hibernate: select b1_0.id,b1_0.author,b1_0.title from book b1_0
books stored afterwards: [Refactoring]
Hibernate: delete from book b1_0
-- 2. with @Transactional
Hibernate: insert into book (author,title,id) values (?,?,default)
failed: DataIntegrityViolationException: not-null property references a null or transient value for entity com.example.tx.Book.author
Hibernate: select b1_0.id,b1_0.author,b1_0.title from book b1_0
books stored afterwards: []
Hibernate: delete from book b1_0
-- 3. @Transactional, checked exception
Hibernate: insert into book (author,title,id) values (?,?,default)
failed: Exception: checked: the shelf is full
Hibernate: select b1_0.id,b1_0.author,b1_0.title from book b1_0
books stored afterwards: [Refactoring]
Hibernate: delete from book b1_0
-- 4. @Transactional(rollbackFor = Exception.class)
Hibernate: insert into book (author,title,id) values (?,?,default)
failed: Exception: checked: the shelf is full
Hibernate: select b1_0.id,b1_0.author,b1_0.title from book b1_0
books stored afterwards: []
-- is the service a proxy?
com.example.tx.ShelfService$$SpringCGLIB$$0
```

Cases 1 and 2 repeat the idea of lesson 41's exercise 4 (there a loan row, here a book): without a transaction the first book stays; with `@Transactional` it's rolled back. Hibernate caught the `null` author itself (there's no second `INSERT`), and Spring translated the error into a `DataIntegrityViolationException`. Cases 3 and 4 show the default rule: a checked exception commits unless `rollbackFor` says otherwise.

### 4. The persistence context: [`ex4-persistence-context/`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/ex4-persistence-context/)

```text
-- 1. two findById calls without a transaction
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
same object: false
-- 2. two findById calls in one transaction
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
same object: true
-- 3. change a loaded book in a transaction, no save()
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
setTitle done, method returns, commit follows
Hibernate: update book set title=? where id=?
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
title now: Clean Code (2nd ed.)
-- 4. change a loaded book outside a transaction, no save()
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
title now: Clean Code (2nd ed.)
-- 5. ...and with save(): it is merged back
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
Hibernate: update book set title=? where id=?
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
title now: Clean Code (detached edit)
-- 6. set the same value in a transaction
Hibernate: select b1_0.id,b1_0.title from book b1_0 where b1_0.id=?
setTitle with the same value done
```

In one transaction the second `findById` needs no `SELECT` and returns the very same object. A change to a managed entity becomes an `UPDATE` at commit (case 3); a change to a detached one is lost unless `save()` merges it, which costs a `SELECT` first (cases 4 and 5). Setting a field to the value it already has produces no `UPDATE` at all (case 6).

### 5. Relationships: [`ex5-relationships/`](../../code/part-3-spring-boot/42-orm-and-spring-data-jpa/ex5-relationships/)

Lesson 41's `author` and `book` tables as two entities: `Book` has `@ManyToOne(fetch = FetchType.LAZY) Author author` with `@JoinColumn(name = "author_id")`, and `Author` has `@OneToMany(mappedBy = "author") List<Book> books`. A `@ManyToOne` is loaded eagerly by default; `LAZY` makes it a proxy that loads on first use. The output, with the eight `INSERT`s cut:

```text
Hibernate: create table author (id bigint generated by default as identity, name varchar(255), primary key (id))
Hibernate: create table book (author_id bigint not null, id bigint generated by default as identity, title varchar(255), primary key (id))
Hibernate: alter table if exists book add constraint FKklnrv3weler2ftkweewlky958 foreign key (author_id) references author
...
-- derived query across the relationship: findByAuthorNameOrderByTitle
Hibernate: select b1_0.id,b1_0.author_id,b1_0.title from book b1_0 join author a1_0 on a1_0.id=b1_0.author_id where a1_0.name=? order by b1_0.title
Hibernate: select a1_0.id,a1_0.name from author a1_0 where a1_0.id=?
Clean Architecture | Robert C. Martin
Clean Code | Robert C. Martin
-- books per author, lazy loading: 1 + N queries
Hibernate: select a1_0.id,a1_0.name from author a1_0 order by a1_0.name
Hibernate: select b1_0.author_id,b1_0.id,b1_0.title from book b1_0 where b1_0.author_id=?
Eric Freeman | 1
Hibernate: select b1_0.author_id,b1_0.id,b1_0.title from book b1_0 where b1_0.author_id=?
Joshua Bloch | 1
Hibernate: select b1_0.author_id,b1_0.id,b1_0.title from book b1_0 where b1_0.author_id=?
Kathy Sierra | 0
Hibernate: select b1_0.author_id,b1_0.id,b1_0.title from book b1_0 where b1_0.author_id=?
Robert C. Martin | 2
-- books per author with join fetch: 1 query
Hibernate: select distinct a1_0.id,b1_0.author_id,b1_0.id,b1_0.title,a1_0.name from author a1_0 left join book b1_0 on a1_0.id=b1_0.author_id order by a1_0.name
Eric Freeman | 1
Joshua Bloch | 1
Kathy Sierra | 0
Robert C. Martin | 2
-- lazy author used after the transaction ended
Hibernate: select b1_0.id,b1_0.author_id,b1_0.title from book b1_0
LazyInitializationException: Could not initialize proxy [com.example.relations.Author#1] - no session
```

The foreign key and the `JOIN` are the ones lesson 41 wrote by hand. Only `Book` has a column for the link; `mappedBy` tells Hibernate that the author's list is the same relationship seen from the other side. Collections are lazy by default, so the loop runs one `SELECT` per author when it first touches `getBooks()`. That's the **N+1 query problem**, fixed with `left join fetch` in a `@Query`. The lazy author is why the derived query is followed by one `SELECT` from `author` (both books share it), and touching it after the transaction has ended fails with `LazyInitializationException`.

## Recap

- An ORM maps classes to tables and generates SQL and row mapping. JPA is the specification (`jakarta.persistence`), Hibernate the implementation, Spring Data JPA the layer that generates repositories.
- `spring-boot-starter-data-jpa` plus the `h2` driver give Hibernate, HikariCP and an embedded in-memory database with no configuration; with an embedded database `ddl-auto` is `create-drop`.
- `@Entity`, `@Id`, `@GeneratedValue(strategy = IDENTITY)` and `@Column` describe the mapping. Entities need a no-argument constructor, so they're classes, not records. `@Column(name = "published_year")` avoids H2's reserved `YEAR`.
- `interface BookRepository extends JpaRepository<Book, Long>` is the whole repository: CRUD is inherited, derived queries come from method names, and `@Query` takes JPQL, which talks about entities and fields.
- `spring.jpa.show-sql=true` prints the SQL; `logging.level.org.hibernate.orm.jdbc.bind=TRACE` adds the parameter values. Read them.
- `@Transactional` replaces `setAutoCommit(false)`/`commit()`/`rollback()` through a proxy. It rolls back on unchecked exceptions only, unless `rollbackFor` says otherwise, and only for calls from outside the bean.
- Inside a transaction, loaded entities are managed: one object per row, and changes are written at commit (dirty checking), with no `save()` needed.
- `@ManyToOne` / `@OneToMany(mappedBy = ...)` map foreign keys. Lazy collections can cause N+1 queries; `join fetch` loads them in one query.
- The bookshelf's API is unchanged apart from the new search endpoint; only the repository layer, the `Book` class and a few service lines changed, as lesson 40's layering promised.

---

<!-- nav -->
[← 41 — Databases: SQL & JDBC](41-sql-and-jdbc.md) · [📋 Roadmap](../ROADMAP.md) · [43 — Validation & error handling →](43-validation-and-error-handling.md)
<!-- /nav -->
