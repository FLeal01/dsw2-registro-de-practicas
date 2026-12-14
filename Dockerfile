# ---------- Etapa 1: compilación (Java 21 + Maven) ----------
# También se usa como imagen de pruebas: docker compose --profile pruebas run --rm pruebas
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Primero solo el pom: las dependencias quedan en una capa que Docker reutiliza
# mientras el pom no cambie.
COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
RUN mvn -B -ntp package -DskipTests

# ---------- Etapa 2: ejecución (solo JRE 21) ----------
FROM eclipse-temurin:21-jre@sha256:6685f53f44eb3e4878625c6995e05384066e9d400df2eb18fcc7888740492ec7 AS runtime
RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app
COPY --from=build /workspace/target/practicas-profesionales-1.0.0.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx256m", "-jar", "/app/app.jar"]
