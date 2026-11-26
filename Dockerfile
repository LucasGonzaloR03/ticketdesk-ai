# Etapa 1: compilar con JDK 21 y Maven.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml ./
COPY src ./src

RUN mvn -B -ntp -DskipTests clean package

# Etapa 2: sólo el JRE y el jar ejecutable.
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S app && adduser -S -G app app

WORKDIR /app
COPY --from=build /workspace/target/ticketdesk-ai-0.1.0-SNAPSHOT.jar app.jar
RUN chown app:app app.jar

USER app

EXPOSE 8080
ENV SERVER_PORT=8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD wget -qO- http://localhost:8080/health >/dev/null || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
