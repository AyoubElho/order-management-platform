FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY . .
ARG MAVEN_POM
RUN mvn -B -f "$MAVEN_POM" -DskipTests package

FROM eclipse-temurin:21-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 app \
    && mkdir /data \
    && chown app:app /data
WORKDIR /app
ARG APP_JAR
COPY --from=build /workspace/${APP_JAR} /app/app.jar
USER app
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
