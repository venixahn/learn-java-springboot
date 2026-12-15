# Single stage: the jar is built on the host first (mvn -q package), then copied in.
# Simpler than lesson 46's multi-stage build, but the image now depends on what was in target/.
FROM eclipse-temurin:25.0.5.1_2-jre-noble

RUN useradd --system --no-create-home app
USER app
WORKDIR /app

COPY target/ex1-plain-java-image-1.0.jar app.jar

# Exec form (a JSON list): java runs as process 1 and receives docker stop's SIGTERM itself.
ENTRYPOINT ["java", "-jar", "app.jar"]
