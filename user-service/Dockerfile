# Stage 1: Build common-security and user-service
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY common-security ./common-security
RUN mvn clean install -f common-security/pom.xml -DskipTests
COPY user-service ./user-service
RUN mvn clean package -f user-service/pom.xml -DskipTests

# Stage 2: Create runtime container
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /app/user-service/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
