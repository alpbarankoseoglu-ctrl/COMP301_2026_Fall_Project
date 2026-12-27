FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /code
COPY pom.xml ./
COPY common common
COPY station station
COPY reservation reservation
COPY charging charging
COPY billing billing
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package -DskipTests

FROM build AS verify
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp verify

FROM eclipse-temurin:21-jre
ARG SERVICE
COPY --from=build /code/${SERVICE}/target/${SERVICE}-1.0.0.jar /app.jar
USER 10001
ENTRYPOINT ["java","-XX:MaxRAMPercentage=65","-XX:ActiveProcessorCount=2","-jar","/app.jar"]
