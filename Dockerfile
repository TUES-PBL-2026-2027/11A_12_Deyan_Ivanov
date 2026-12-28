# Етап 1: компилиране с Maven
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -q package -DskipTests

# Етап 2: малък образ само с Java 17
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/guitar-school-1.0.0.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
