FROM eclipse-temurin:21-jre-jammy
ARG VCS_REF
LABEL org.opencontainers.image.source="https://github.com/gofffro/first-lab-high-level" \
      org.opencontainers.image.revision="${VCS_REF}"
WORKDIR /app
COPY app.jar ./
RUN mkdir data logs \
    && chown -R 10001:10001 data logs
ENV APP_DB_PATH=/app/data/access APP_LOG_FILE=/app/logs/access.log
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
