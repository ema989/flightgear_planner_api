# --- FASE 1: Build ---
FROM maven:3.10-eclipse-temurin-25-alpine@sha256:2269dc30d42b130864c97d03a09db6afb2126440eda1338b51b064cf2a717909 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn package -DskipTests -B

# --- FASE 2: Execution ---
FROM eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89
WORKDIR /app

RUN addgroup -S app && adduser -S -G app app

COPY --chown=app:app --from=build /app/target/*.jar app.jar
COPY --chmod=0555 --chown=root:root flight_data ./flight_data
RUN find ./flight_data -type d -exec chmod 0555 {} + && \
    find ./flight_data -type f -exec chmod 0444 {} +

USER app:app
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]