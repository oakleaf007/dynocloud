
FROM eclipse-temurin:25-jre

RUN apt-get update \
	&& apt-get upgrade -y \
	&& rm -rf /var/lib/apt/lists/*

WORKDIR /app
RUN useradd --system -uid 10001 --create-home appuser


COPY build/libs/DynoCloud.jar /app/app.jar

ENV SPRING_PROFILES_ACTIVE=prod

RUN chown appuser:appuser /app/app.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]