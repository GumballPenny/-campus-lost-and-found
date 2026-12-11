FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml ./
COPY domain/pom.xml ./domain/
COPY app/pom.xml ./app/
COPY domain/src/main ./domain/src/main
COPY app/src/main ./app/src/main
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN useradd --system --uid 10001 --no-create-home app
COPY --from=build /src/app/target/campus-app-1.0-SNAPSHOT.jar app.jar
COPY scripts/run-container.sh run-container.sh
USER app
EXPOSE 8080
ENTRYPOINT ["sh", "run-container.sh"]
