FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/target/ms-inventario-1.0.0.jar /app/app.jar
RUN mkdir -p /data
ENV SPRING_PROFILES_ACTIVE=cloud
EXPOSE 8081
ENTRYPOINT ["java","-jar","/app/app.jar"]
