FROM eclipse-temurin:25.0.5.1_2-jre-noble

RUN useradd --system --no-create-home app
# The data folder belongs to the app user. A new, empty named volume mounted here
# starts as a copy of this folder, owner included, so the app can write to it.
RUN mkdir /data && chown app /data
USER app
WORKDIR /app

COPY target/ex3-volumes-1.0.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
