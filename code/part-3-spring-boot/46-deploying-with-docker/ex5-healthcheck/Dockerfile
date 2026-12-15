FROM eclipse-temurin:25.0.5.1_2-jre-noble

# The JRE image has no curl; the healthcheck below needs it.
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*

RUN useradd --system --no-create-home app
USER app
WORKDIR /app

COPY target/ex5-healthcheck-1.0.jar app.jar

# Docker runs this command inside the container every 3 s. Exit code 0 = healthy;
# 3 failures in a row = unhealthy. curl -f turns an HTTP 503 into a non-zero exit code.
HEALTHCHECK --interval=3s --timeout=2s --retries=3 --start-period=5s \
  CMD curl -fs http://localhost:8080/health || exit 1

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
