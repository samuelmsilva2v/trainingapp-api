# Imagem da API. O app Android é a única forma de uso: o front não vai mais na imagem (web#56).
#   docker compose -f compose.prod.yaml up -d --build   (rodar dentro de trainingapp-api/)

FROM maven:3.9-eclipse-temurin-21 AS api
WORKDIR /api
COPY pom.xml ./
COPY src src
# Os testes rodam na esteira, não no servidor.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=api /api/target/*.jar app.jar
ENV JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=70
# Vem da esteira (--build-arg); aparece em GET /api/auth/config e o teste de fumaça confere que é a do deploy.
ARG VERSAO=dev
ENV TRAININGAPP_VERSAO=$VERSAO
USER 1000
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
