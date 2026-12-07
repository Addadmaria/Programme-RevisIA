FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY . .
RUN mvn -B -ntp package -DskipTests
ARG MODULE
RUN test -n "$MODULE" && cp "$MODULE/target/$MODULE-1.0.0.jar" /app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
RUN groupadd --system revisia && useradd --system --gid revisia --home /app revisia && mkdir -p /data/courses && chown -R revisia:revisia /app /data
COPY --from=build --chown=revisia:revisia /app.jar /app/app.jar
USER revisia
ENV JAVA_TOOL_OPTIONS="-Xms64m -Xmx384m -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
