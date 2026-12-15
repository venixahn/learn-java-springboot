# 46 — Deploying with Docker

<!-- nav -->
[← 45 — Getting ready for production (Actuator, executable jar, prod config)](45-getting-ready-for-production.md) · [📋 Roadmap](../ROADMAP.md) · The end 🎉
<!-- /nav -->

> **Goal:** Package the bookshelf as a container image with a multi-stage Dockerfile, run and configure it with `docker run` and environment variables, start it together with PostgreSQL using Docker Compose (healthchecks, a volume for the data), and know where to go after this course.

## Where we are

[Lesson 45](45-getting-ready-for-production.md) ended with a 56 MB executable jar, a `prod` profile, health endpoints and graceful shutdown. To run that jar, a server still needs the right JDK (25, not 21), the right settings, and a database. "It works on my machine" is the classic failure: the machine you tested on and the one you deploy to are not the same.

A **container image** puts the jar *and* the Java runtime *and* a minimal operating system into one package, which runs the same way on a laptop, a CI server or in the cloud. **Docker** is the most common tool to build and run such images. This lesson teaches Docker only as far as deploying the bookshelf needs it.

The runs in this lesson used Docker 29.10.2 and Docker Compose v5.8.1 on Linux. Output is real; long Docker and log output is trimmed with `...`.

## Containers vs virtual machines

A **virtual machine** (VM) emulates a whole computer: each VM boots its own operating system kernel on top of a hypervisor. A **container** is just a normal process on the host, isolated by the host's Linux kernel: it sees its own file system, its own process list, its own network and hostname, and can be limited in CPU and memory. No second kernel boots, so a container starts in milliseconds and costs little more than the program inside it.

```mermaid
flowchart TB
    subgraph VMS["virtual machines"]
        direction TB
        VA["bookshelf.jar + JDK"] --> GA["guest OS kernel"]
        VB["other app"] --> GB["guest OS kernel"]
        GA --> HV["hypervisor"]
        GB --> HV
        HV --> H1["host hardware"]
    end
    subgraph CTS["containers"]
        direction TB
        CA["bookshelf.jar + JRE<br/>+ Ubuntu files"] --> K["one shared host kernel<br/>(isolates the processes)"]
        CB["postgres<br/>+ Alpine files"] --> K
        K --> H2["host hardware"]
    end
```

A VM is the stronger wall (a separate kernel) and weighs gigabytes; a container weighs megabytes to a few hundred megabytes and adds almost no start time beyond the JVM's own. On macOS and Windows, Docker runs a small Linux VM in the background and the containers run inside it; Linux containers always need a Linux kernel.

## Images and containers

Two words are easy to mix up:

- An **image** is a read-only template: a stack of file-system **layers** plus metadata (which command to start, which user, which port). It is built once and identified by a name and **tag**, like `postgres:18.7-alpine`.
- A **container** is a running (or stopped) instance of an image, with a thin writable layer on top. One image can run as many containers. Deleting a container deletes its writable layer, and everything written there.

The relation is like a class and its objects ([lesson 07](../part-1-core-java/07-classes-and-objects.md)): the image is the class, `docker run` is `new`.

```mermaid
flowchart LR
    DF["Dockerfile<br/>(build recipe)"] -- "docker build" --> IMG["image<br/>bookshelf:0.0.1"]
    REG["registry<br/>(Docker Hub, ...)"] -- "docker pull" --> IMG
    IMG -- "docker push" --> REG
    IMG -- "docker run" --> C1["container 1"]
    IMG -- "docker run" --> C2["container 2"]
```

Base images come from a **registry**; Docker Hub is the default. This lesson uses three, all pinned to an exact version: `eclipse-temurin:25.0.5.1_2-jdk-noble` (Temurin JDK 25.0.5.1 on Ubuntu 24.04 "noble", 561 MB on disk), `eclipse-temurin:25.0.5.1_2-jre-noble` (only the runtime, 442 MB) and `postgres:18.7-alpine` (PostgreSQL 18.7 on Alpine Linux, 449 MB).

A tag such as `25-jre-noble` or `latest` moves when a new release comes out; on the day of these runs `25-jre-noble` and `25.0.5.1_2-jre-noble` had the same digest, but only the second will still mean the same thing next year. **Pin tags**, just as the poms pin plugin versions.

## A Dockerfile for the bookshelf

A **Dockerfile** lists the steps that build an image. Each instruction (`FROM`, `COPY`, `RUN`, ...) adds a layer or a piece of metadata. The bookshelf's [`Dockerfile`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/Dockerfile) has two **stages**:

```dockerfile
# ---- Stage 1: build the jar with a full JDK and the Maven wrapper ----
FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /workspace

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q dependency:go-offline

COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q package -DskipTests

RUN java -Djarmode=tools -jar target/bookshelf-0.0.1-SNAPSHOT.jar extract --layers --launcher --destination extracted

# ---- Stage 2: the image we ship, with only a JRE ----
FROM eclipse-temurin:25.0.5.1_2-jre-noble

RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*

RUN useradd --system --no-create-home spring
USER spring
WORKDIR /app

COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
```

`FROM` starts a stage from a base image; `WORKDIR` sets (and creates) the current directory; `COPY` copies files from the **build context** (the project folder) or, with `--from=build`, from an earlier stage; `RUN` runs a command at build time and stores its file changes as a layer; `USER` switches away from root; `EXPOSE` only *documents* the port (publishing is `docker run -p`); `ENTRYPOINT` is the command the container starts.

```mermaid
flowchart LR
    CTX["build context<br/>pom.xml, mvnw, src/"] --> B["stage build<br/>JDK 25 + Maven"]
    B -- "mvnw package" --> JAR["fat jar"]
    JAR -- "jarmode tools extract" --> EX["4 layer folders"]
    EX -- "COPY --from=build" --> R["final stage<br/>JRE 25 + curl + 4 layers"]
    B -. "thrown away" .-> X["JDK, Maven, ~/.m2,<br/>sources, target/"]
```

Why two stages?

- **Build where the tools are.** The first stage has a JDK and downloads Maven itself through the wrapper (lesson 36's `mvnw`), so the machine running `docker build` needs nothing but Docker. Tests are skipped here because they already ran before (`mvn package` on the laptop, or in CI); `-DskipTests` keeps the image build fast.
- **Ship only what runs.** Only the final stage becomes the image. The JDK, Maven, the local repository and the sources stay behind; the JRE image is about 120 MB smaller than the JDK one, and has no compiler for an attacker to use.
- **Layers from lesson 45.** `extract --layers --launcher` splits the jar into `dependencies/`, `spring-boot-loader/`, `snapshot-dependencies/` and `application/`, and each gets its own `COPY`, so its own image layer. The folders together are the jar's content, unpacked, so the entry point is Boot's `JarLauncher` itself, not `java -jar`.

Three smaller details. `RUN --mount=type=cache,target=/root/.m2` gives the Maven steps a cache folder that Docker keeps between builds but doesn't put into any image. `curl` is installed only for the healthcheck in Compose (below); the JRE image doesn't contain it. And `ENTRYPOINT` uses the **exec form** (a JSON list): `java` itself becomes process 1 in the container and receives `docker stop`'s SIGTERM, so lesson 45's graceful shutdown works. (The shell form, `ENTRYPOINT java ...`, would start `/bin/sh` first, which doesn't pass the signal on.)

### `.dockerignore`

`docker build .` sends the folder (the **build context**) to the Docker engine. [`.dockerignore`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/.dockerignore) keeps things out, like `.gitignore`: here `target/`, `.git/`, IDE folders, the `Dockerfile` and `compose.yaml`. `target/` matters most: a 56 MB jar built on the host would be sent for nothing, and an old build could sneak into the image. The `Dockerfile` and `compose.yaml` aren't needed in the context either (Docker reads the `Dockerfile` anyway).

### Building, and the layer cache

```bash
cd code/part-3-spring-boot/46-deploying-with-docker/bookshelf
docker build -t bookshelf:0.0.1 .
```

`-t` gives the image a name and tag. The first build took several minutes (4 to 9 in different runs, depending on the network), nearly all of it in `dependency:go-offline`, which downloads Maven and every library. Docker caches each step: it reuses a layer as long as the step and everything it depends on is unchanged. After changing one string in `HelloController`, `docker build --progress=plain` showed (each step's lines joined into one, sorted by step, digests removed):

```text
#10 [build 2/8] WORKDIR /workspace	#10 CACHED
#8 [build 3/8] COPY mvnw pom.xml ./	#8 CACHED
#9 [build 4/8] COPY .mvn .mvn	#9 CACHED
#11 [build 5/8] RUN --mount=type=cache,target=/root/.m2 ./mvnw -q dependency:go-offline	#11 CACHED
#12 [build 6/8] COPY src src	#12 DONE 0.0s
#13 [build 7/8] RUN --mount=type=cache,target=/root/.m2 ./mvnw -q package -DskipTests	#13 DONE 6.8s
#14 [build 8/8] RUN java -Djarmode=tools -jar target/bookshelf-0.0.1-SNAPSHOT.jar extract --layers --launcher --destination extracted	#14 DONE 1.0s
...
#17 [stage-1 5/8] COPY --from=build /workspace/extracted/dependencies/ ./	#17 CACHED
#18 [stage-1 6/8] COPY --from=build /workspace/extracted/spring-boot-loader/ ./	#18 CACHED
#20 [stage-1 7/8] COPY --from=build /workspace/extracted/snapshot-dependencies/ ./	#20 CACHED
#21 [stage-1 8/8] COPY --from=build /workspace/extracted/application/ ./	#21 DONE 0.0s
```

That is why `pom.xml` is copied before `src`: the slow download step only reruns when the pom changes. And in the final image only the `application` layer is new. `docker history bookshelf:0.0.1` lists the layer sizes: 201 MB for the JRE itself, 5.67 MB for `curl`, 58.1 MB of `dependencies`, 721 kB `spring-boot-loader`, 4.1 kB (empty) `snapshot-dependencies`, and 197 kB `application`. A new version of the bookshelf is a new 197 kB layer; a server that already has the previous version downloads only that.

## Running a container

```bash
docker run -d --name bookshelf -p 8080:8080 bookshelf:0.0.1
```

`-d` runs it in the background (detached) and prints the container id; `--name` gives it a name; `-p 8080:8080` **publishes** the container's port 8080 on the host's port 8080 (host first, container second). Without `-p`, the app listens only inside the container.

```text
$ docker ps
CONTAINER ID   IMAGE             COMMAND                  CREATED         STATUS         PORTS                                         NAMES
31fd574f7140   bookshelf:0.0.1   "java org.springfram…"   7 seconds ago   Up 7 seconds   0.0.0.0:8080->8080/tcp, [::]:8080->8080/tcp   bookshelf
$ curl -s localhost:8080/books/1
{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}
$ docker exec bookshelf id
uid=999(spring) gid=999(spring) groups=999(spring)
$ docker exec bookshelf ls /app
BOOT-INF
META-INF
org
```

`docker exec` runs another command in the running container: the app runs as `spring`, and `/app` holds the unpacked jar. `/actuator/info` reported the image's runtime, `"vendor":{"name":"Eclipse Adoptium","version":"Temurin-25.0.5.1+2"}`. The app's console output is the container's log; `docker logs bookshelf` began with `Starting BookshelfApplication v0.0.1-SNAPSHOT using Java 25.0.5.1 with PID 1 (/app/BOOT-INF/classes started by spring in /app)` and `No active profile set, falling back to 1 default profile: "default"`.

Inside the container the JVM is process 1. The container's clock is UTC, and the `default` profile means the embedded H2 database, as on the laptop. `docker stop` sends SIGTERM (then SIGKILL after 10 s):

```text
$ docker stop bookshelf
bookshelf
$ docker ps -a --filter name=bookshelf
CONTAINER ID   IMAGE             COMMAND                  CREATED         STATUS                                PORTS     NAMES
31fd574f7140   bookshelf:0.0.1   "java org.springfram…"   8 seconds ago   Exited (143) Less than a second ago             bookshelf
```

The stop took 0.4 s, and the log ended with lesson 45's `Commencing graceful shutdown` and `Graceful shutdown complete`. Exit code 143 is 128 + 15, "ended by signal 15 (SIGTERM)". A stopped container still exists (`docker ps -a` lists it, `docker start` would restart it) until `docker rm bookshelf`; `docker run --rm` removes it automatically when it ends.

## Configuration comes from the environment

The image is built once; every environment configures it from outside. `docker run -e NAME=value` sets an environment variable in the container, and Spring Boot's relaxed binding ([lesson 39](39-configuration-and-profiles.md)) turns it into a property:

```bash
docker run -d --rm --name bookshelf -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e BOOKSHELF_WELCOMEMESSAGE="Hello from docker run -e!" bookshelf:0.0.1
```

```text
$ curl -s localhost:8080/hello
Hello from docker run -e! 0 books on the shelf.
$ curl -s localhost:8080/actuator/health/db -o /dev/null -w '%{http_code}\n'
404
```

The `prod` profile is active (no seed data, no health details, JSON log lines in `docker logs`), and the variable overrode its greeting. [Exercise 2](#2-configuring-from-outside-ex2-env-config) compares every way to pass settings: `ENV` in the Dockerfile, `-e`, `--env-file`, and arguments after the image name.

```mermaid
flowchart LR
    IMG["the same image<br/>bookshelf:0.0.1"] --> L["laptop<br/>no variables:<br/>default profile, H2"]
    IMG --> P["server<br/>SPRING_PROFILES_ACTIVE=prod<br/>SPRING_DATASOURCE_URL=...postgresql..."]
    P --> DB[("PostgreSQL")]
```

### PostgreSQL instead of H2

Lesson 45 left the `prod` profile on embedded H2, which forgets everything at every restart. Three small changes prepare the bookshelf for a real database:

1. The PostgreSQL JDBC driver, `org.postgresql:postgresql` with `runtime` scope, in [`pom.xml`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/pom.xml) (version 42.7.14, managed by the Boot parent). With both drivers on the classpath, Boot only starts embedded H2 when **no** URL is configured. So the tests and the laptop stay on H2, unchanged (`Tests run: 15, Failures: 0`), and `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` switch to PostgreSQL.

2. Table creation in [`application-prod.properties`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/src/main/resources/application-prod.properties). Boot lets Hibernate create the tables by itself only for embedded databases (lesson 42's `create-drop`); for PostgreSQL the default is `none`:

   ```properties
   spring.jpa.hibernate.ddl-auto=update
   ```

   `update` creates missing tables and columns at startup and never drops tables or columns. It is a shortcut for this course; real projects version their schema with a migration tool such as Flyway or Liquibase.

3. [`BookSeeder`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/src/main/java/com/example/bookshelf/BookSeeder.java) now seeds only an empty shelf (if `repository.count() > 0` it logs `N books already on the shelf, not seeding`). With a database that survives restarts, seeding every start would add the three books again each time.

The jar and the image contain no database address and no password; they come from wherever the container is started. Next: from Compose.

## Docker Compose: the app and its database

Starting PostgreSQL and the app by hand means several long `docker run` commands, a network for them to talk over, and the right order. **Docker Compose** describes all of that in one file, [`compose.yaml`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/compose.yaml):

```yaml
services:   # trimmed: comments and some healthcheck timings (timeout, retries, start_period) left out

  db:
    image: postgres:18.7-alpine
    environment:
      POSTGRES_DB: bookshelf
      POSTGRES_USER: bookshelf
      POSTGRES_PASSWORD: change-me     # fine on a laptop; use a secret store on a real server
    volumes:
      - db-data:/var/lib/postgresql    # postgres 18 images keep their data below this folder
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U bookshelf -d bookshelf"]
      interval: 2s
      ...

  app:
    build: .
    image: bookshelf:0.0.1
    environment:
      SPRING_PROFILES_ACTIVE: prod
      BOOKSHELF_SEEDDATA: "true"
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/bookshelf
      SPRING_DATASOURCE_USERNAME: bookshelf
      SPRING_DATASOURCE_PASSWORD: change-me
    ports:
      - "8080:8080"
    depends_on:
      db:
        condition: service_healthy
    healthcheck:
      test: ["CMD", "curl", "-fs", "http://localhost:8080/actuator/health/readiness"]
      interval: 5s
      ...
    restart: unless-stopped

volumes:
  db-data:
```

The pieces:

- **Services.** Each one becomes a container. `db` uses the official image, which reads `POSTGRES_*` variables to create a database and user on its first start. `app` is built from the `Dockerfile` next to the file (`build: .`) and tagged `bookshelf:0.0.1`.
- **Network.** Compose creates one network per project (`bookshelf_default`) and a DNS name per service, so the app reaches the database at the host name `db`: `jdbc:postgresql://db:5432/bookshelf`. The database has no `ports:` entry, so it isn't reachable from the host or anywhere else ([exercise 4](#4-containers-talking-to-each-other-ex4-compose-networking) shows the name lookup).
- **Healthchecks.** Docker runs the `test` command inside the container every `interval`. For PostgreSQL that is its own `pg_isready`; for the bookshelf it is **Actuator's readiness group** from lesson 45. `curl -f` exits non-zero on a 503, and readiness only becomes `UP` after the seeder and the other runners are done.
- **`depends_on` with `condition: service_healthy`.** Plain `depends_on` only waits until the `db` *container* has started, not until PostgreSQL accepts connections. With the condition, Compose starts `app` only when `db` reports healthy.
- **A named volume.** `db-data` is storage managed by Docker that lives outside any container. PostgreSQL's files go there, so they survive when the containers are removed. Mind the path: from version 18 on, the official image keeps its data in `/var/lib/postgresql/18/docker` and expects the volume at `/var/lib/postgresql`.
- **`restart: unless-stopped`.** If the JVM crashes, Docker restarts the container. (Docker does *not* restart a container that is only *unhealthy*; that is a job for an orchestrator such as Kubernetes.)

```mermaid
flowchart LR
    U["curl on the host"] -- "localhost:8080" --> APP
    subgraph NET["network bookshelf_default"]
        APP["app: bookshelf:0.0.1<br/>health: /actuator/health/readiness"] -- "jdbc:postgresql://db:5432" --> DB["db: postgres:18.7-alpine<br/>health: pg_isready"]
    end
    DB --> VOL[("volume<br/>bookshelf_db-data")]
```

### Up, down, and data that survives

`docker compose up -d --wait` starts everything in the background and returns once all services are healthy:

```text
$ docker compose up -d --wait
 ...
 Volume bookshelf_db-data Created
 Network bookshelf_default Created
 ...
 Container bookshelf-db-1 Started
 Container bookshelf-db-1 Waiting
 Container bookshelf-db-1 Healthy
 Container bookshelf-app-1 Starting
 ...
 Container bookshelf-app-1 Healthy
$ docker compose ps
NAME              IMAGE                  COMMAND                  SERVICE   CREATED          STATUS                    PORTS
bookshelf-app-1   bookshelf:0.0.1        "java org.springfram…"   app       14 seconds ago   Up 10 seconds (healthy)   0.0.0.0:8080->8080/tcp, [::]:8080->8080/tcp
bookshelf-db-1    postgres:18.7-alpine   "docker-entrypoint.s…"   db        14 seconds ago   Up 13 seconds (healthy)   5432/tcp
```

The app was started only after `db` was `Healthy`, as `depends_on` demands; the whole command took 13.7 s. Then:

```text
$ curl -s localhost:8080/books
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008},{"id":3,"title":"Head First Design Patterns","author":"Eric Freeman","year":2004}]
$ curl -s -X POST localhost:8080/books -H 'Content-Type: application/json' -d '{"title":"Refactoring","author":"Martin Fowler","year":2018}'
{"id":4,"title":"Refactoring","author":"Martin Fowler","year":2018}
```

`docker compose logs app` shows the JSON log of the `prod` profile; reduced with `jq -r .message`, Hibernate's database lines said `Database JDBC URL [jdbc:postgresql://db:5432/bookshelf]`, `Database dialect: PostgreSQLDialect` and `Database version: 18.7`, followed later by `seeded 3 books`.

Now `docker compose down` stops and **removes** both containers and the network, but keeps the volume. Then up again:

```text
$ docker compose down
 ...
 Container bookshelf-db-1 Removed
 Network bookshelf_default Removed
$ docker compose up -d --wait
...
 Container bookshelf-app-1 Healthy
$ curl -s localhost:8080/books
[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018},{"id":2,"title":"Clean Code","author":"Robert C. Martin","year":2008},{"id":3,"title":"Head First Design Patterns","author":"Eric Freeman","year":2004},{"id":4,"title":"Refactoring","author":"Martin Fowler","year":2018}]
```

Brand-new containers, and "Refactoring" is still there; the seeder logged `4 books already on the shelf, not seeding`. The rows are in the volume, which `psql` inside the database container can show:

```text
$ docker compose exec db psql -U bookshelf -d bookshelf -c 'select * from book'
 id |      author      |           title            | published_year
----+------------------+----------------------------+----------------
  1 | Joshua Bloch     | Effective Java             |           2018
  2 | Robert C. Martin | Clean Code                 |           2008
  3 | Eric Freeman     | Head First Design Patterns |           2004
  4 | Martin Fowler    | Refactoring                |           2018
(4 rows)
```

`docker compose down -v` also deletes the volume (`Volume bookshelf_db-data Removed`): the clean slate, and the end of the data.

## Without a Dockerfile: `spring-boot:build-image`

The Boot Maven plugin can also build an image with no Dockerfile at all, using **Cloud Native Buildpacks** (the Paketo project). A large "builder" image inspects the project, picks a JRE, adds a memory calculator that sizes the heap from the container limit, splits the jar into layers, and assembles a non-root image named after the project, here `bookshelf:0.0.1-SNAPSHOT`:

```text
$ mvn spring-boot:build-image
...
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO] Building image 'docker.io/library/bookshelf:0.0.1-SNAPSHOT'
[INFO]  > Pulling builder image 'docker.io/paketobuildpacks/ubuntu-resolute-builder:latest' 100%
...
[INFO]     [creator]     6 of 26 buildpacks participating
...
[INFO]     [creator]     paketo-buildpacks/spring-boot       5.42.1
...
[INFO]     [creator]         Using Java version 25 extracted from MANIFEST.MF
[INFO]     [creator]       BellSoft Liberica JRE 25.0.5+1.5: Reusing cached layer
...
[INFO] Successfully built image 'docker.io/library/bookshelf:0.0.1-SNAPSHOT'
[INFO] BUILD SUCCESS
```

This was a second run (36 s); the first one also had to download the builder image, 4.6 GB on disk, and the JRE. The builder read Java 25 from the jar's manifest and chose a BellSoft Liberica JRE by itself. The image runs as a non-root user (`1002:1001`), and its start script sizes the JVM from the container's memory limit, the job the Dockerfile left to the JVM's defaults:

```text
$ docker run -m 1g -p 8080:8080 bookshelf:0.0.1-SNAPSHOT
Calculated JVM Memory Configuration: -XX:MaxDirectMemorySize=10M -Xmx416538K -XX:MaxMetaspaceSize=120037K -XX:ReservedCodeCacheSize=240M -Xss1M (Total Memory: 1G, Thread Count: 250, ...
$ docker run -m 512m bookshelf:0.0.1-SNAPSHOT
unable to calculate memory configuration
fixed memory regions require 632037K which is greater than 512M available for allocation: ...
```

With 512 MB the calculator refuses to start at all (exit code 82): code cache, metaspace and 250 thread stacks already need 632 MB before any heap. The trade-off: buildpacks give good defaults with no file to maintain but a large builder; a Dockerfile gives full control and needs only the small base images. The rest of this lesson uses the Dockerfile.

## Full example: the bookshelf in containers

[`bookshelf/`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/) starts as a copy of lesson 45's project.

New: [`Dockerfile`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/Dockerfile), [`.dockerignore`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/.dockerignore) and [`compose.yaml`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/compose.yaml). Changed: [`pom.xml`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/pom.xml) (PostgreSQL driver), [`application-prod.properties`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/src/main/resources/application-prod.properties) (`ddl-auto=update`) and [`BookSeeder`](../../code/part-3-spring-boot/46-deploying-with-docker/bookshelf/src/main/java/com/example/bookshelf/BookSeeder.java) (seeds only an empty shelf).

```bash
cd code/part-3-spring-boot/46-deploying-with-docker/bookshelf
mvn -q package                          # tests on the laptop (H2): 15 tests
docker build -t bookshelf:0.0.1 .       # or let compose build it
docker compose up -d --wait             # app + PostgreSQL on localhost:8080
docker compose down                     # keeps the data; "down -v" deletes it
```

The captures are the ones above.

## Exercises

Each exercise is its own small project in [`code/part-3-spring-boot/46-deploying-with-docker/`](../../code/part-3-spring-boot/46-deploying-with-docker/), package `com.example.docker`. Exercise 2 is a Spring Boot app, the others are plain Java with no dependencies. Unlike the bookshelf, their Dockerfiles have a single stage: the jar is built on the host first, and the image only copies it in. That is simpler, but the image then depends on what was in `target/`; the multi-stage build doesn't. None of them publishes a port.

```bash
cd code/part-3-spring-boot/46-deploying-with-docker/ex1-plain-java-image
mvn -q package
docker build -t ex1-where-am-i .
docker run --rm ex1-where-am-i
# ...the same in ex2-env-config, ex3-volumes, ex5-healthcheck; ex4 uses docker compose
```

### 1. A plain Java program in a container: [`ex1-plain-java-image/`](../../code/part-3-spring-boot/46-deploying-with-docker/ex1-plain-java-image/)

`WhereAmI` prints what the JVM sees of its machine. Its `.dockerignore` is an allow-list (`*`, then `!target/ex1-plain-java-image-1.0.jar`). On the host it printed `user: venix`, the project folder, `cpus: 16` and `max heap: 3984 MB`. In a container, and in containers with limits:

```text
$ docker run --rm ex1-where-am-i
...
hostname:   9acdf023285d
user:       app
directory:  /app
cpus:       16
max heap:   3984 MB
$ docker run --rm --memory=512m --cpus=1 ex1-where-am-i
...
hostname:   65b5ba66d981
...
cpus:       1
max heap:   123 MB
$ docker run --rm --memory=512m -e JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75 ex1-where-am-i
Picked up JAVA_TOOL_OPTIONS: -XX:MaxRAMPercentage=75
...
cpus:       16
max heap:   371 MB
```

The hostname is the container id, the user and directory come from the Dockerfile. Without limits the container sees the whole host (16 CPUs, a default heap of a quarter of the ~16 GB). The JVM is **container-aware**: under `--memory=512m` it took about a quarter of 512 MB (`maxMemory()` reports a little less than the configured maximum), and under `--cpus=1` it reported one CPU. For a server, 25% is often too little; `-XX:MaxRAMPercentage=75` raised the heap to 371 MB, passed through the standard `JAVA_TOOL_OPTIONS` variable without rebuilding the image.

### 2. Configuring from outside: [`ex2-env-config/`](../../code/part-3-spring-boot/46-deploying-with-docker/ex2-env-config/)

A non-web Spring Boot app that prints a `@ConfigurationProperties` record `greeter.*` (`name`, `greeting`, `times`) and exits. `application.properties` sets `greeter.name=application.properties`, the profile `loud` sets `HELLO` and 3 times, the Dockerfile sets `ENV GREETER_NAME="the Dockerfile"`, and [`prod.env`](../../code/part-3-spring-boot/46-deploying-with-docker/ex2-env-config/prod.env) holds `SPRING_PROFILES_ACTIVE=loud` and `GREETER_NAME=an env file`:

```text
$ java -jar target/ex2-env-config-0.0.1-SNAPSHOT.jar
profiles:
Hello, application.properties!
$ docker run --rm ex2-env-config
profiles:
Hello, the Dockerfile!
$ docker run --rm -e GREETER_NAME=Duke ex2-env-config
profiles:
Hello, Duke!
$ docker run --rm --env-file prod.env ex2-env-config
profiles: loud
HELLO, an env file!
HELLO, an env file!
HELLO, an env file!
$ docker run --rm --env-file prod.env ex2-env-config --greeter.name=an-argument --greeter.times=1
profiles: loud
HELLO, an-argument!
```

Lesson 39's precedence, in container form: the image's `ENV` beats the file in the jar, `-e` and `--env-file` replace the image's `ENV`, and words after the image name are appended to the `ENTRYPOINT`, so they arrive as command-line arguments and beat everything.

### 3. Where files go: [`ex3-volumes/`](../../code/part-3-spring-boot/46-deploying-with-docker/ex3-volumes/)

`VisitLog` appends a line to `/data/visits.log` and prints how many lines there are. The Dockerfile creates `/data` owned by the non-root user, so a fresh named volume mounted there (it starts as a copy of the image's folder) is writable:

```text
$ docker run --rm ex3-volumes
visit #1 (/data/visits.log)
$ docker run --rm ex3-volumes
visit #1 (/data/visits.log)
$ docker run --rm -v visits:/data ex3-volumes
visit #1 (/data/visits.log)
$ docker run --rm -v visits:/data ex3-volumes
visit #2 (/data/visits.log)
$ docker run --rm -v visits:/data ex3-volumes
visit #3 (/data/visits.log)
$ docker run --rm -v visits:/data --entrypoint cat ex3-volumes /data/visits.log
visit by container 64018ae37041
visit by container cf388a1ab681
visit by container 9994def301df
```

Without a volume, each container wrote into its own writable layer, which `--rm` threw away: always visit #1. With `-v visits:/data` (created on first use), three different containers added to one file. `--entrypoint cat` replaced the program for one run to read the file. `docker volume rm visits` deletes it and its history, as `docker compose down -v` did for the bookshelf's database (a run after that started at visit #1 again).

### 4. Containers talking to each other: [`ex4-compose-networking/`](../../code/part-3-spring-boot/46-deploying-with-docker/ex4-compose-networking/)

One image with two programs: `PingServer` (lesson 33's `HttpServer`, port 8000) and `PingClient` (`HttpClient`, calls `http://server:8000/`). The Dockerfile has `ENTRYPOINT ["java", "-cp", "app.jar"]` and `CMD ["com.example.docker.PingServer"]`; in [`compose.yaml`](../../code/part-3-spring-boot/46-deploying-with-docker/ex4-compose-networking/compose.yaml) the `client` service replaces only the `CMD`, and its `profiles: ["tools"]` keeps `up` from starting it:

```text
$ docker compose up -d
 ...
 Container ex4-compose-networking-server-1 Started
$ docker compose run --rm client
 ...
client a794d4922a57: server resolves to 172.18.0.2
200 pong from fc8a3822b9fe
$ curl -s localhost:8000; echo "curl exit $?"
curl exit 7
$ docker run --rm ex4-ping com.example.docker.PingClient
Exception in thread "main" java.net.UnknownHostException: server: Name or service not known
...
$ docker compose down
```

Inside the project network, Docker's DNS turned the service name `server` into the container's address, and each `run` starts a new client container (a second run printed another client id, same server). From the host, nothing listened on port 8000 (curl's exit code 7, "couldn't connect"): no `ports:`, no access. A container started outside Compose sits on the default network, where the name `server` means nothing.

### 5. A healthcheck by hand: [`ex5-healthcheck/`](../../code/part-3-spring-boot/46-deploying-with-docker/ex5-healthcheck/)

`HealthApp` answers `GET /health` with `200 UP` until `POST /break` switches it to `503 DOWN`, the same contract as Actuator's health endpoint. The Dockerfile installs `curl` and declares `HEALTHCHECK --interval=3s --timeout=2s --retries=3 --start-period=5s CMD curl -fs http://localhost:8080/health || exit 1`:

```text
$ docker run -d --name ex5 ex5-healthcheck > /dev/null
$ docker ps --filter name=ex5 --format '{{.Names}}  {{.Status}}'
ex5  Up Less than a second (health: starting)
$ docker ps --filter name=ex5 --format '{{.Names}}  {{.Status}}'     (5 s later)
ex5  Up 5 seconds (healthy)
$ docker exec ex5 curl -s -X POST localhost:8080/break
broken
$ docker exec ex5 curl -s -i localhost:8080/health | head -1
HTTP/1.1 503 Service Unavailable
$ docker ps --filter name=ex5 --format '{{.Names}}  {{.Status}}'     (11 s later)
ex5  Up 16 seconds (unhealthy)
```

`health: starting` until the first successful check, then `healthy`; after three failed checks in a row, `unhealthy`. The process was still `Up`: Docker reports the state, and it is up to whoever reads it (Compose's `depends_on`, a load balancer, an orchestrator) to act on it. Compose's `healthcheck:` key in the bookshelf is the same mechanism, written in YAML.

## Where to go next

This course stops here; these are the natural next topics, each a course of its own:

- **Spring Security**: logins, passwords, JSON Web Tokens and OAuth2, so that `POST /books` (and Actuator) need permission.
- **Database migrations**: Flyway or Liquibase instead of `ddl-auto=update`.
- **Testcontainers**: tests that start a real PostgreSQL in Docker, instead of H2 standing in for it.
- **Deploying to the cloud**: pushing images to a registry and running them on a cloud service or on **Kubernetes**, which restarts unhealthy containers and routes traffic using exactly the liveness and readiness probes from lesson 45.
- **Observability**: Micrometer's metrics into Prometheus and Grafana, logs into a collector, and tracing of requests across services (Micrometer Tracing, OpenTelemetry).

## Recap

- A **container** is an isolated process on the host's kernel, much lighter than a **virtual machine**. An **image** is a read-only stack of layers; a **container** is a running instance of it with a writable layer that disappears with the container.
- A **Dockerfile** builds an image: `FROM`, `WORKDIR`, `COPY`, `RUN`, `USER`, `EXPOSE`, `ENTRYPOINT` (exec form, so `java` is PID 1 and gets SIGTERM). **Pin base image tags**, like `eclipse-temurin:25.0.5.1_2-jre-noble`.
- A **multi-stage** build compiles with the JDK and Maven wrapper and ships only a JRE plus the app. Copying `pom.xml` before `src` and the four **jar layers** separately lets Docker's cache rebuild only what changed. `.dockerignore` keeps `target/` out of the build context.
- `docker build -t`, `docker run -d --name -p host:container`, `docker ps [-a]`, `docker logs`, `docker exec`, `docker stop` (SIGTERM, exit code 143), `docker rm`, `--rm`.
- **Configuration** enters as environment variables (`-e`, `--env-file`, Compose `environment:`) and Spring's relaxed binding; `SPRING_DATASOURCE_*` switch the bookshelf from H2 to PostgreSQL without touching the image. The JVM respects `--memory` and `--cpus`.
- **Docker Compose** runs several services on one network where service names are host names; `healthcheck` (Actuator readiness, `pg_isready`), `depends_on: condition: service_healthy`, and a **named volume** keep the startup order right and the data safe across `down`/`up`. `down -v` deletes the volume.

From `System.out.println("Hello")` in lesson 1 to a tested, configurable, observable REST service with a database, running in containers: that is the whole path of this course. Thanks for following it to the end.

<!-- nav -->
[← 45 — Getting ready for production (Actuator, executable jar, prod config)](45-getting-ready-for-production.md) · [📋 Roadmap](../ROADMAP.md) · The end 🎉
<!-- /nav -->
