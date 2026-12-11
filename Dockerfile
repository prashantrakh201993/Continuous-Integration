FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY gradlew build.gradle settings.gradle ./
COPY gradle/ gradle/
COPY src/ src/
RUN ./gradlew --no-daemon build

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/calculator-api.jar app.jar
ENV CALCULATOR_BIND_ADDRESS=0.0.0.0
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
