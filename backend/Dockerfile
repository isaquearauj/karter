# Stage 1: build da API com JDK 21 (compatível com linux/amd64 e linux/arm64)
FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /app

# GNU wget garante compatibilidade com a opção --quiet usada pelo Maven Wrapper
RUN apk add --no-cache wget

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw package -DskipTests -B && mv target/*.jar target/app.jar

# Stage 2: runtime enxuto com JRE 21 e usuário sem privilégios
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build --chown=appuser:appgroup /app/target/app.jar /app/app.jar

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=5 \
  CMD sh -c 'wget -q -O /dev/null "http://127.0.0.1:${PORT:-${SERVER_PORT:-8080}}/actuator/health"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java -XX:MaxRAMPercentage=50.0 -Djava.security.egd=file:/dev/./urandom -jar /app/app.jar"]
