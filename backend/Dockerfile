FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system gitmind && useradd --system --gid gitmind gitmind
COPY --from=build /app/target/backend-1.0.0.jar app.jar
USER gitmind
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
