#
#FROM eclipse-temurin:25-jre
#
#WORKDIR /app
#
#COPY build/libs/app.jar app.jar
#
#ENV SPRING_PROFILES_ACTIVE=prod
#
#EXPOSE 8080
#
#ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70.0", "-jar", "app.jar"]