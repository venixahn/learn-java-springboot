# One image with both programs; compose.yaml picks the main class per service.
FROM eclipse-temurin:25.0.5.1_2-jre-noble

RUN useradd --system --no-create-home app
USER app
WORKDIR /app

COPY target/ex4-compose-networking-1.0.jar app.jar
ENTRYPOINT ["java", "-cp", "app.jar"]
CMD ["com.example.docker.PingServer"]
