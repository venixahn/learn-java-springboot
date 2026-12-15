FROM eclipse-temurin:25.0.5.1_2-jre-noble

RUN useradd --system --no-create-home app
USER app
WORKDIR /app

COPY target/ex2-env-config-0.0.1-SNAPSHOT.jar app.jar

# A default baked into the image: beats application.properties, loses to "docker run -e".
ENV GREETER_NAME="the Dockerfile"

# Arguments after the image name in "docker run" are appended to this list.
ENTRYPOINT ["java", "-jar", "app.jar"]
