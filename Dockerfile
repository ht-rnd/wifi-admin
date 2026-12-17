# 1) build: Maven iz slike (ne mvnw, da Windows CRLF u skripti ne smeta)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY wsdl wsdl
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -q package -DskipTests

# 2) runtime: samo JRE i jar
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system wifiadmin && mkdir logs && chown wifiadmin logs
COPY --from=build /app/target/wifi-admin-*.jar app.jar
USER wifiadmin
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
