# WiFi Admin

Spring Boot REST API for reading and updating WiFi parameters for CPE/router devices. The public API is JSON/REST, while the external platform integration is SOAP 1.1 through the provided WSDL and Mockoon platform mock.

## What Is Implemented

- `GET /wifi-parameter/{cpeId}` reads WiFi configuration from the local database cache first.
- If a CPE is not cached, GET performs a read-through SOAP lookup, stores the platform result, and returns it.
- `PUT /wifi-parameter` validates the request, sends the update to the SOAP platform, stores the confirmed response, and writes an audit log entry.
- SOAP client uses Spring-WS `WebServiceTemplate` and JAXB classes generated from `src/main/resources/wsdl/wifi-platform.wsdl` by Apache CXF.
- H2/Flyway/JPA persistence stores WiFi cache, CPE inventory, sync metadata, sync run history, and audit log.
- Scheduler sync is database-driven through `cpe_inventory`, with page size, concurrency, max items per run, and cron time configurable.
- Resilience4j wraps SOAP calls with rate limiter, bulkhead, circuit breaker, and retry.
- Centralized error handling returns safe JSON error bodies with `message`, `code`, and `correlationId`.
- Security profile supports API-key protection without hardcoding secrets.
- Local SonarQube analysis was used to clean Security, Reliability, Maintainability, and Security Hotspot findings.

## Architecture

- `api` - REST controller, DTOs, error handler.
- `application` - use cases, validation, cache transactions, scheduler logic.
- `application.port` - interfaces used by the application layer.
- `domain` - internal WiFi model and enums.
- `infrastructure.soap` - SOAP adapter and generated SOAP model boundary.
- `infrastructure.persistence` - JPA entities, repositories, database adapters.
- `mapper` - REST/domain/SOAP/entity conversions.
- `config` and `security` - typed configuration, profiles, logging, and API-key security.

The application layer does not depend on SOAP or JPA implementation details. REST DTOs, SOAP generated classes, domain objects, and database entities are intentionally separated.

## Run Locally

Start the platform mock from the repository root that contains `docker-compose.yml`:

```powershell
docker compose up -d
```

Start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

Application URL:

```text
http://localhost:8081
```

SOAP mock endpoint:

```text
http://localhost:8080/platform
```

Opening `http://localhost:8080` in a browser may show `Cannot GET`. That is expected because Mockoon exposes `/platform` for SOAP POST requests.

## Profiles And Security

Default local run keeps endpoints open for easy task testing:

```powershell
.\mvnw.cmd spring-boot:run
```

Run with local API-key protection:

```powershell
$env:WIFI_ADMIN_API_KEY="dev-secret"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local,secure
```

Run production-like secure mode:

```powershell
$env:WIFI_ADMIN_API_KEY="replace-with-real-secret"
$env:WIFI_PLATFORM_URL="http://localhost:8080/platform"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=prod,secure
```

When `secure` is active, business endpoints require:

```http
X-API-Key: dev-secret
```

`GET /actuator/health` stays public for container/orchestrator health checks. API keys and WiFi passwords are not logged.

## Insomnia Examples

GET existing or read-through cached configuration:

```http
GET http://localhost:8081/wifi-parameter/CPE_001
```

PUT valid WPA2 configuration:

```http
PUT http://localhost:8081/wifi-parameter
Content-Type: application/json

{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Moj-Novi-Wifi",
  "encryptionType": "WPA2_PSK",
  "password": "nova-lozinka-123"
}
```

PUT open network without password:

```http
PUT http://localhost:8081/wifi-parameter
Content-Type: application/json

{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Guest-Wifi",
  "encryptionType": "OPEN"
}
```

PUT secure network without password returns `400`:

```http
PUT http://localhost:8081/wifi-parameter
Content-Type: application/json

{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Bad-Wifi",
  "encryptionType": "WPA2_PSK"
}
```

Expected error shape:

```json
{
  "message": "Password is required when encryption type is WPA2_PSK",
  "code": "VALIDATION_ERROR",
  "correlationId": "..."
}
```

## H2 Console

Open:

```text
http://localhost:8081/h2-console
```

Use:

```text
JDBC URL: jdbc:h2:file:./data/wifi-admin
User Name: sa
Password:
```

Useful queries:

```sql
select * from wifi_configuration;
select * from cpe_inventory;
select * from sync_run;
select * from wifi_audit_log;
```

## Tests

Run all tests:

```powershell
.\mvnw.cmd clean test
```

The test suite includes unit tests, REST integration tests with PostgreSQL Testcontainers, and SOAP integration tests with a Mockoon Testcontainer.

## SonarQube

The repository includes `sonar-project.properties`. Run analysis against a local SonarQube server:

```powershell
.\mvnw.cmd clean verify sonar:sonar "-Dsonar.host.url=http://localhost:9000" "-Dsonar.token=<token>"
```

SonarQube was used during development to review security, maintainability, reliability, and security hotspots. The token is intentionally not stored in the repository.
Current local findings after cleanup:

- Security issues: 0
- Reliability issues: 0
- Maintainability issues: 0
- Security hotspots: 0
- Duplications: 0.0%
