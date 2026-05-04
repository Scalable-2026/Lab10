FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
COPY api-service/pom.xml          api-service/
COPY auth-service/pom.xml        auth-service/
COPY auth-service/src              auth-service/src
RUN mvn -B -q -pl auth-service -am package -DskipTests

FROM openjdk:25-ea-4-jdk-oraclelinux9
COPY --from=build /src/auth-service/target/*.jar app.jar
CMD ["java", "-jar", "app.jar"]