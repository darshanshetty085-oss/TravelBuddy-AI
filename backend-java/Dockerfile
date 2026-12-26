# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src/ src/
RUN ./mvnw clean package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
COPY --from=builder /app/target/tourist-guide-backend-1.0.0.jar app.jar
RUN mkdir -p /app/data && chown -R appuser:appgroup /app

# Default SQLite location inside the container (writable by appuser)
ENV DB_PATH=/app/data/tourist_guide.db

USER appuser
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=25s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "export SERVER_PORT=${SERVER_PORT:-${PORT:-8080}}; exec java -jar app.jar"]
