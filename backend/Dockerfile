# --- Build stage -------------------------------------------------------------
# Build context is the repo root (see docker-compose.yml) so the WSDL contract,
# which lives outside backend/, is reachable by the cxf-codegen plugin.
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build

# Cache dependencies first for faster incremental builds.
COPY backend/pom.xml .
RUN mvn -q -B dependency:go-offline

# Shared SOAP contract: pom points cxf-codegen at ${project.basedir}/../wsdl,
# which resolves to /wsdl relative to WORKDIR /build.
COPY wsdl /wsdl
COPY backend/src ./src
RUN mvn -q -B clean package -DskipTests

# --- Runtime stage -----------------------------------------------------------
FROM eclipse-temurin:25-jre
WORKDIR /app

# Run as a non-root user.
RUN useradd --system --uid 10001 appuser
USER appuser

COPY --from=build /build/target/wifi-admin-*.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
