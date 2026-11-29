FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY . .
RUN chmod +x gradlew && ./gradlew bootJar -x test --no-daemon
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "build/libs/app.jar"]
