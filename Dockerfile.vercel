FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S medicare && adduser -S medicare -G medicare
COPY --from=build --chown=medicare:medicare /app/target/medicare-backend-0.0.1-SNAPSHOT.jar /app/app.jar
USER medicare
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
