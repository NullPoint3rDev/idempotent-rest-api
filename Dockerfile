# Stage 1: build
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY gradlew .
COPY gradle gradle
COPY build.gradle.kts settings.gradle.kts gradle.properties ./
COPY src src
RUN chmod +x gradlew && ./gradlew bootJar -x test --no-daemon

# Stage 2: run
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN adduser -D appuser && chown -R appuser /app
USER appuser
COPY --from=build /app/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
