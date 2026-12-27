# Stage 1: build da API com JDK 21 (compatível com linux/amd64 e linux/arm64)
FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /app

# GNU wget garante compatibilidade com a opção --quiet usada pelo Maven Wrapper
RUN apk add --no-cache wget

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw package -DskipTests -B && mv target/*.jar target/app.jar \
  && java -Djarmode=tools -jar target/app.jar extract --destination target/extraido

# Stage 2: runtime enxuto com JRE 21 e usuário sem privilégios
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build --chown=appuser:appgroup /app/target/extraido /app

# Cache de classes (AppCDS): sobe o contexto uma vez no build, sem banco, e grava as classes já
# carregadas, o que reduz o tempo de início em servidores com pouca CPU.
# Se o arquivo não servir no ambiente final, a JVM o ignora e inicia normalmente.
RUN java -XX:ArchiveClassesAtExit=/app/app.jsa -Xlog:cds=off -Xlog:cds+dynamic=off \
  -Dspring.context.exit=onRefresh \
  -Dspring.profiles.active=prod,demo \
  -DDB_URL=jdbc:postgresql://localhost:1/build -DDB_USER=build -DDB_PASSWORD=build \
  -DSWAGGER_ENABLED=true \
  -Dspring.flyway.enabled=false \
  -Dspring.jpa.hibernate.ddl-auto=none \
  -Dspring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
  -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
  -jar /app/app.jar

# Só o compilador rápido (C1): com 0,1 CPU, como no Render gratuito, o C2 atrasa muito o início.
# Junto com o cache acima, o início medido nesse limite caiu de 312 s para 90 s.
# Em servidor com CPU sobrando, sobrescreva a variável para voltar ao padrão da JVM.
ENV JAVA_TOOL_OPTIONS="-XX:TieredStopAtLevel=1"

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=5 \
  CMD sh -c 'wget -q -O /dev/null "http://127.0.0.1:${PORT:-${SERVER_PORT:-8080}}/actuator/health"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java -XX:SharedArchiveFile=/app/app.jsa -XX:MaxRAMPercentage=50.0 -Djava.security.egd=file:/dev/./urandom -jar /app/app.jar"]
