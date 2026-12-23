FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Veritabanı (./data) ve yüklenen görseller (./uploads) konteyner silinince kaybolmasın.
# Konteyner yeniden oluşturulduğunda da kalması için adlandırılmış volume ile çalıştırın:
#   docker run -v tgk-data:/app/data -v tgk-uploads:/app/uploads -e ADMIN_PASSWORD=... <imaj>
VOLUME ["/app/data", "/app/uploads"]
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
