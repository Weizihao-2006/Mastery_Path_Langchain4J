# ---------- build ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# 先只拷 pom，利用 Docker 层缓存下载依赖
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -q -DskipTests package \
    && cp target/*.jar /workspace/app.jar

# ---------- runtime ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --system app \
    && useradd --system --gid app --home /app app \
    && mkdir -p /data \
    && chown -R app:app /app /data

COPY --chown=app:app --from=build /workspace/app.jar /app/app.jar

USER app

ENV SPRING_PROFILES_ACTIVE=docker \
    MASTERYPATH_DATA_DIR=/data \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

EXPOSE 8080
VOLUME ["/data"]

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
