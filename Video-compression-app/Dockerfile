# ---- Build stage ----
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy only the POM first, so dependency resolution is cached
# separately from source changes — editing a .java file won't
# force Maven to re-download every dependency on the next build.
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# ---- Runtime stage ----
FROM eclipse-temurin:21-jre-jammy

# FFmpeg and FFprobe — required at runtime, not present in a bare JRE image.
RUN apt-get update && \
    apt-get install -y --no-install-recommends ffmpeg && \
    rm -rf /var/lib/apt/lists/*

# Run as a non-root user rather than the container's default root.
RUN useradd --create-home --shell /bin/bash appuser
USER appuser

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

# Documents the port this app listens on by default. Render overrides
# this at runtime via the PORT environment variable regardless —
# see application.properties' server.port=${PORT:5050}.
EXPOSE 5050

ENTRYPOINT ["java", "-XX:TieredStopAtLevel=1", "-XX:+UseSerialGC", "-Xss512k", "-jar", "app.jar"]