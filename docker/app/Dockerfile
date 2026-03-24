FROM eclipse-temurin:17-jdk-alpine

WORKDIR /app

COPY target/*.jar app.jar

RUN mkdir -p /config /logs

RUN addgroup -g 1000 appuser && \
    adduser -u 1000 -G appuser -s /bin/sh -D appuser

RUN chown -R appuser:appuser /app /config /logs

USER appuser

EXPOSE 8080

# Важно: порядок загрузки конфигураций
ENTRYPOINT ["java", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-Dspring.config.location=classpath:/,optional:file:/config/", \
    "-jar", "app.jar"]
