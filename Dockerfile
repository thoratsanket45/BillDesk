FROM maven:3.9.9-eclipse-temurin-17-alpine AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S billdesk && adduser -S billdesk -G billdesk
COPY --from=build /app/target/billdesk-*.jar app.jar
USER billdesk
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
