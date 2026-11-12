# --- FASE 1: Build ---
FROM maven:3.10-eclipse-temurin-25-alpine AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
COPY flight_data ./flight_data
RUN mvn package -DskipTests

# --- FASE 2: Esecuzione ---
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

# Copia il JAR e la cartella dei dati direttamente nell'immagine finale
COPY --from=build /app/target/*.jar app.jar
COPY --from=build /app/flight_data ./flight_data

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]