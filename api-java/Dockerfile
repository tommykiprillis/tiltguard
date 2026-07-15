# TiltGuard API — multi-stage build (Maven build -> slim JRE runtime).

# --- build stage ---------------------------------------------------------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# Cache dependencies first for faster rebuilds.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

# --- runtime stage -------------------------------------------------------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Run as a non-root user.
RUN addgroup -S tiltguard && adduser -S tiltguard -G tiltguard
COPY --from=build /build/target/tiltguard-api-*.jar app.jar
USER tiltguard

EXPOSE 8080
# Respect the container memory limit (e.g. 512 MB on free tiers) instead of the JVM
# guessing from host RAM. Override JAVA_OPTS to tune further.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70.0"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
