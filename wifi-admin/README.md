# WiFi Admin

Spring Boot REST API that exposes WiFi parameters as JSON and integrates with the provided SOAP platform mock.

## Start Here

If the project structure feels confusing, read `APP_GUIDE.md` first.

It explains the important naming:

- `wifi_configuration` = cached WiFi data returned to users
- `cpe_inventory` = list of CPE/router IDs that the scheduler should check
- `sync_run` = history of scheduler executions
- DTO = REST JSON model
- domain = internal application model
- entity = database table model

## Architecture

- `api` - REST controller, request/response DTOs, JSON error handling
- `application` - use-case services, business validation, paged sync job, scheduler
- `domain` - internal WiFi configuration model and enums
- `infrastructure.soap` - SOAP adapter behind `WifiPlatformClient`
- `infrastructure.persistence` - H2/JPA cache, CPE inventory and sync history adapters
- `mapper` - conversions between REST, domain, persistence and SOAP generated models
- `config` - Spring configuration and typed properties

The SOAP model is generated from `src/main/resources/wsdl/wifi-platform.wsdl` with Apache CXF during the Maven build.

The sync flow is database-driven. `cpe_inventory` stores the CPE IDs that should be synchronized, and `sync_run` stores each job execution. This avoids keeping thousands of IDs in `application.properties` and scales better for large inventories.

## Run

Start the platform mock first:

```powershell
docker compose up -d
```

Start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

The application runs on:

```text
http://localhost:8081
```

The mock platform runs on:

```text
http://localhost:8080/platform
```

Opening `http://localhost:8080` in a browser can show `Cannot GET`; that is normal because the mock endpoint is `/platform` and expects SOAP POST requests.

### Profiles

Local profile is the default profile and keeps the application easy to test:

```powershell
.\mvnw.cmd spring-boot:run
```

Run local mode with API-key protection:

```powershell
$env:WIFI_ADMIN_API_KEY="dev-secret"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local,secure
```

Run production-like mode with API-key protection:

```powershell
$env:WIFI_ADMIN_API_KEY="replace-with-real-secret"
$env:WIFI_PLATFORM_URL="http://localhost:8080/platform"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=prod,secure
```

When the `secure` profile is active, business endpoints require:

```http
X-API-Key: dev-secret
```

`GET /actuator/health` remains public so container/orchestrator health checks can work.

## Test With Insomnia

GET existing configuration from the local H2 cache:

```http
GET http://localhost:8081/wifi-parameter/CPE_001
```

GET paged cache data:

```http
GET http://localhost:8081/wifi-parameter?page=0&size=50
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

PUT secure network without password should return `400`:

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

Expected error body shape:

```json
{
  "message": "Password is required when encryption type is WPA2_PSK",
  "code": "VALIDATION_ERROR"
}
```

The scheduled sync job reads CPE IDs from `cpe_inventory` by pages, sends bounded concurrent SOAP `getCpeID` calls, updates `wifi_configuration`, and stores per-CPE status back into `cpe_inventory`.
Scheduler execution history is kept internally in the `sync_run` table and can be checked through the H2 console.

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

Then run:

```sql
select * from wifi_configuration;
select * from cpe_inventory;
select * from sync_run;
select * from wifi_audit_log;
```

`wifi_audit_log` stores successful WiFi update events. It records SSID/encryption changes and whether the password changed, but it never stores the old or new password value.

## Logging And Security Notes

Each HTTP request receives an `X-Correlation-ID`. If the caller sends the header, the application reuses it; otherwise it generates a new one. The same value is written to logs through MDC, which makes REST, service, SOAP and sync logs easier to connect.

The application includes an `CpeAccessPolicy` port. The demo implementation allows access because the provided OpenAPI/WSDL contracts do not include a user, customer or ownership model. A production implementation should validate authenticated customer ownership against CRM/BSS/customer inventory before allowing access to a `cpeId`.

The application never logs API keys, WiFi passwords or full PUT request bodies. In a real MojTelekom production setup, this service should also sit behind an API Gateway or reverse proxy that handles TLS, rate limiting, request size limits and centralized authentication.

## Build

```powershell
.\mvnw.cmd clean test
```

Java 21 is required because the project targets Java 21.
