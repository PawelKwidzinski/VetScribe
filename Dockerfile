# ============================================
# Stage 1: Builder (development-ready Maven/Java 25 LTS)
# ============================================
FROM maven:3.9-eclipse-temurin-25 AS builder
WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B -DskipTests package

# ============================================
# Stage 2: Runner (prebuilt production image; no Maven or JDK is needed on clinic hosts)
# ============================================
FROM eclipse-temurin:25-jre-noble AS runner
WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -r app \
    && useradd -r -g app appuser \
    && mkdir -p /app/logs \
    && chown -R appuser:app /app/logs

ENV SERVER_PORT=8443
ENV TLS_KEYSTORE_PATH=file:/app/certs/keystore.p12
ENV VETASSISTANT_PROFILE=rtx-hybrid
ENV VETASSISTANT_TELEMETRY_ENABLED=false
ENV OTEL_SDK_DISABLED=true

COPY --from=builder /app/target/vetassistant.jar /app/app.jar
COPY ["assets/srw-vet-pl.csv", "assets/Baza Terminologii Weterynaryjnej dla ASR.txt", "./assets/"]

USER appuser

EXPOSE 8443 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 \
  CMD curl -k -s https://localhost:8443/api/health || exit 1

CMD ["java", "-Xms256m", "-Xmx1280m", "-jar", "/app/app.jar"]
