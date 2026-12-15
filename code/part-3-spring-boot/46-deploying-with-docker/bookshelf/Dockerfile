# ---- Stage 1: build the jar with a full JDK and the Maven wrapper ----
FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /workspace

# The build files first: this layer (and the next) stay cached until pom.xml changes.
COPY mvnw pom.xml ./
COPY .mvn .mvn
# Download Maven and every dependency once; the cache mount keeps ~/.m2 between builds.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q dependency:go-offline

# Now the sources. Tests already ran on the developer's machine / in CI, so skip them here.
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q package -DskipTests

# Split the fat jar into its four layers (lesson 45).
RUN java -Djarmode=tools -jar target/bookshelf-0.0.1-SNAPSHOT.jar extract --layers --launcher --destination extracted

# ---- Stage 2: the image we ship, with only a JRE ----
FROM eclipse-temurin:25.0.5.1_2-jre-noble

# curl is only for the healthcheck in compose.yaml; the JRE image doesn't contain it.
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*

# Don't run as root inside the container.
RUN useradd --system --no-create-home spring
USER spring
WORKDIR /app

# One COPY per layer, from "rarely changes" to "changes on every build".
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
