# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY . .
RUN --mount=type=secret,id=packages_user,env=NIRVANA_PACKAGES_USER,required=true \
    --mount=type=secret,id=packages_token,env=NIRVANA_PACKAGES_TOKEN,required=true \
    chmod +x gradlew && ./gradlew bootJar -x test --no-daemon
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "build/libs/app.jar"]
