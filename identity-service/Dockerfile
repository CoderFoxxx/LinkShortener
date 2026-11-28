# syntax=docker/dockerfile:1

FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app

ENV GRADLE_OPTS="-Djdk.tls.client.protocols=TLSv1.2"

COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew

COPY src src
RUN ./gradlew bootJar --no-daemon \
    && cp build/libs/*-SNAPSHOT.jar /app/app.jar

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S app && adduser -S app -G app
USER app:app

COPY --from=build /app/app.jar app.jar

EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
