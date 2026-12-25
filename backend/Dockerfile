# Build context should be the repository root (see deployment/docker-compose.yml)
# so canonical migrations from database/migrations/ are included cleanly.
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build

COPY backend/pom.xml backend/pom.xml
COPY database/migrations database/migrations
COPY backend/src backend/src

WORKDIR /build/backend
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy AS runtime
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system openhcms && useradd --system --gid openhcms openhcms

WORKDIR /app
COPY --from=builder /build/backend/target/open-hcms-backend-*.jar /app/app.jar
RUN chown -R openhcms:openhcms /app

USER openhcms
EXPOSE 8080

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
