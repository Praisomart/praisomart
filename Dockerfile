FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw

COPY src src
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /app
COPY --from=build /workspace/target/praisomart.backend-0.0.1-SNAPSHOT.jar /app/app.jar

RUN mkdir -p /app/data /app/uploads

EXPOSE 8080
VOLUME ["/app/data", "/app/uploads"]

ENTRYPOINT ["java", "-jar", "app.jar"]
