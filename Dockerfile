# ---------- Derleme ----------
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
# Bağımlılıklar ayrı katmanda indirilir; yalnızca kaynak değişince yeniden indirilmez
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------- Çalıştırma ----------
FROM eclipse-temurin:21-jre

# HEALTHCHECK için curl (imajda yoksa kurulur)
RUN command -v curl >/dev/null 2>&1 || (apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*)

# Uygulama root olmayan kullanıcıyla çalışır
RUN groupadd --system tgk && useradd --system --gid tgk --home /app tgk
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# Veri dizinleri. Render'da kalıcı disk kullanılıyorsa (ör. /var/data'ya bağlı) ortam değişkenleriyle
# oraya yönlendirin: APP_DATA_DIR=/var/data/db, APP_UPLOAD_DIR=/var/data/uploads
# Yerelde kalıcılık için adlandırılmış volume ile çalıştırın:
#   docker run -p 8080:8080 -v tgk-data:/app/data -v tgk-uploads:/app/uploads -e ADMIN_PASSWORD=... <imaj>
ENV APP_DATA_DIR=/app/data \
    APP_UPLOAD_DIR=/app/uploads \
    PORT=8080 \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError"
RUN mkdir -p /app/data /app/uploads && chown -R tgk:tgk /app
USER tgk

# Render PORT değişkenini kendisi verir; uygulama server.port=${PORT} ile onu dinler
EXPOSE 8080

# Render bu talimatı kullanmaz (Health Check Path ayarı: /actuator/health); docker/compose içindir
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
    CMD curl -fsS "http://localhost:${PORT}/actuator/health" || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
