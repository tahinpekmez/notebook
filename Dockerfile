# Jar önceden build edilip katmanlarına ayrılır (make build). Burada bilerek RUN yok:
# hiçbir komut çalışmadığı için amd64 ve arm64 image'ları emülasyon olmadan üretilir.
FROM eclipse-temurin:21-jre-noble

WORKDIR /app

# Az değişenden çok değişene doğru: kod değişince yalnızca son katman yenilenir.
COPY target/extracted/dependencies/ ./
COPY target/extracted/spring-boot-loader/ ./
COPY target/extracted/snapshot-dependencies/ ./
COPY target/extracted/application/ ./

USER 10001
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "notebook.jar"]
