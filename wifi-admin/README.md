# WiFi Admin

Spring Boot REST API for reading and updating WiFi parameters for CPE/router devices.
The public contract is JSON/REST. The external platform contract is SOAP 1.1, described by the provided WSDL and simulated locally with the Mockoon platform mock.

Zbog ograničenog vremena i poslovnih obaveza, fokus sam stavio na najvažniji deo zadatka: čistu, testiranu i lako preglednu backend implementaciju.
Opcioni frontend i dodatne produkcione komponente nisu implementirani u kodu, jer nisam želeo da ih dodam površno. Umesto toga, 
enterprise architecture sekcija opisuje kako bih proširio sistem u realnom produkcionom okruženju.

## Current Implementation

Implemented scope:

- `GET /wifi-parameter/{cpeId}` reads WiFi configuration from the local database cache first.
- If the CPE is not cached, GET performs a read-through SOAP lookup, stores the result, and returns it.
- `PUT /wifi-parameter` validates the request, sends the update to the SOAP platform, stores the confirmed platform response, and writes an audit log row.
- SOAP client uses Spring-WS `WebServiceTemplate` and JAXB classes generated from `src/main/resources/wsdl/wifi-platform.wsdl` by Apache CXF.
- Persistence uses Flyway migrations, Spring Data JPA, and H2 for local/demo runtime.
- Scheduler reads CPE IDs from `cpe_inventory`, not from hardcoded properties, and syncs due items with bounded concurrency.
- Resilience4j wraps SOAP calls with rate limiter, bulkhead, circuit breaker, and retry.
- Centralized error handling returns safe JSON error bodies with `message`, `code`, and `correlationId`.
- API-key security is available through the `secure` profile.
- Correlation ID logging and audit logging are implemented.
- Tests use JUnit 5, Spring Boot Test, MockMvc, AssertJ, PostgreSQL Testcontainers, and Mockoon Testcontainers.
- Local SonarQube analysis was used to clean Security, Reliability, Maintainability, and Security Hotspot findings.

Not implemented intentionally:

- React frontend is optional in the original task and is not included.
- Full customer login/ownership is represented by a `CpeAccessPolicy` port, but the demo implementation allows all access because OpenAPI/WSDL do not provide a user/customer model.
- PostgreSQL is not used as the local runtime database, but PostgreSQL is covered through Testcontainers integration tests.

## Current Architecture

```mermaid
flowchart LR
    Client[Insomnia / MojTelekom caller] --> Controller[REST Controller]
    Controller --> Service[Application Service]
    Service --> AccessPolicy[CPE Access Policy]
    Service --> Cache[Cache Transaction Service]
    Cache --> Store[Persistence Port]
    Store --> DB[(H2 / JPA / Flyway)]
    Service --> PlatformPort[Platform Port]
    PlatformPort --> SoapAdapter[Spring-WS SOAP Adapter]
    SoapAdapter --> Mockoon[Mockoon SOAP Platform]
    Service --> Audit[Audit Log Port]
    Audit --> DB
```

Package responsibilities:

- `api` - REST controller, request/response DTOs, JSON error handler.
- `application` - use cases, validation, cache transaction service, scheduler orchestration.
- `application.port` - interfaces used by application code, keeping infrastructure details out of the service layer.
- `domain` - internal WiFi model and enums.
- `infrastructure.soap` - SOAP adapter and generated SOAP model boundary.
- `infrastructure.persistence` - JPA entities, repositories, database adapters.
- `mapper` - REST/domain/SOAP/entity conversions.
- `config` - typed configuration for SOAP, scheduler, resilience, executors.
- `security` - API-key filter, profiles, startup validation, CPE access policy.
- `observability` - correlation ID filter and logging context.

The application layer does not import Spring-WS generated SOAP classes or JPA repositories. REST DTOs, SOAP generated classes, domain objects, and database entities are separate models by design.

## GET Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant API as WifiParameterController
    participant S as WifiParameterService
    participant DB as Database Cache
    participant SOAP as SOAP Platform

    C->>API: GET /wifi-parameter/{cpeId}
    API->>S: getWifiParameter(cpeId)
    S->>S: normalize cpeId and check access policy
    S->>DB: find cached WiFi configuration
    alt Found in DB
        DB-->>S: cached configuration
        S-->>API: response DTO
    else Not found in DB
        S->>SOAP: getCpeID(cpeId)
        SOAP-->>S: platform configuration
        S->>DB: save configuration and mark CPE fresh
        S-->>API: response DTO
    end
    API-->>C: 200 JSON or controlled error
```

Important behavior:

- GET is cache-first because the additional task asks that WiFi data is returned from the database, not from the platform, when available.
- Read-through fallback prevents a new valid CPE from failing only because it is not yet cached.
- Unknown platform CPE returns `404 CPE_NOT_FOUND`.
- SOAP/network/parsing failures return `502 PLATFORM_COMMUNICATION_ERROR`.

## PUT Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant API as WifiParameterController
    participant S as WifiParameterService
    participant SOAP as SOAP Platform
    participant DB as Database
    participant AUD as Audit Log

    C->>API: PUT /wifi-parameter JSON
    API->>S: updateWifiParameter(request)
    S->>S: map REST DTO to domain
    S->>S: access policy + business validation
    S->>DB: read previous cached configuration
    S->>SOAP: updateCpeId(configuration)
    SOAP-->>S: confirmed platform configuration
    S->>DB: save confirmed configuration and mark fresh
    S->>AUD: store audit row without password value
    S-->>API: response DTO
    API-->>C: 200 JSON or controlled error
```

Validation rules:

- `cpeId`, `wifiBand`, and `ssid` are required.
- If `encryptionType` is omitted, it defaults to `OPEN`.
- `OPEN` does not require a password and blank password is normalized to `null`.
- Non-`OPEN` encryption requires a non-blank password.

Why platform response is saved:

- The SOAP platform is the source of truth for updates.
- The database stores the confirmed platform state, not only what the caller requested.
- Audit log stores old/new SSID, old/new encryption type, password-changed flag, status, correlation ID, and timestamp. It does not store the actual password value.

## Scheduler Flow

The scheduler is a cache freshness mechanism, not the primary source of truth for every request.

```mermaid
flowchart TD
    Cron[Configured night cron] --> Job[Start sync_run]
    Job --> Read[Read due CPEs from cpe_inventory page 0]
    Read --> Empty{Any due CPE?}
    Empty -- No --> Complete[Complete sync_run]
    Empty -- Yes --> Workers[Process batch with bounded executor]
    Workers --> SOAP[SOAP getCpeID per CPE]
    SOAP --> Persist[Save changed config / update inventory status]
    Persist --> Limit{maxItemsPerRun reached?}
    Limit -- No --> Read
    Limit -- Yes --> Complete
```

Current scheduler design:

- CPE IDs are stored in `cpe_inventory`.
- The scheduler reads only due candidates using `next_sync_at <= now`.
- It always reads page `0` again after processing a batch, so paging does not skip rows while `next_sync_at` changes.
- It has configurable `cron`, `enabled`, `run-on-startup`, `page-size`, `concurrency`, `max-items-per-run`, and freshness TTL.
- One failed CPE does not stop the whole job.
- `sync_run` stores job history: source, status, started/finished time, total, success, not found, failed.

Why not full scan every night:

- The WSDL provides one-CPE operations, not a bulk or delta endpoint.
- For 120k CPEs, blindly calling SOAP for every CPE every night is expensive and can overload the platform.
- PUT keeps cache fresh immediately for changes made through this service.
- GET fallback discovers new CPEs on demand.
- Scheduler is a controlled safety net for stale, failed, or prioritized devices.

## Data Model

Main tables:

- `wifi_configuration` - cached WiFi configuration returned by GET.
- `cpe_inventory` - CPE/router inventory and sync metadata.
- `sync_run` - scheduler execution history.
- `wifi_audit_log` - successful WiFi update audit records.

Useful local H2 queries:

```sql
select * from wifi_configuration;
select * from cpe_inventory;
select * from sync_run;
select * from wifi_audit_log;
```

## Local Run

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

`GET /actuator/health` stays public for container/orchestrator health checks. API keys, WiFi passwords, and full PUT request bodies are not logged.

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

## Tests

Run all tests:

```powershell
.\mvnw.cmd clean test
```

The test suite uses:

- JUnit 5 for unit and integration tests.
- Spring Boot Test and MockMvc for REST integration tests.
- AssertJ for readable assertions.
- PostgreSQL Testcontainers for GET/PUT tests against a real PostgreSQL database.
- Mockoon Testcontainers for SOAP integration tests against a real containerized mock platform.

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

If the local Quality Gate requires coverage, add JaCoCo XML coverage reporting and connect it to SonarQube.

## Enterprise Production Architecture Sketch

The current project is intentionally small enough for the take-home task. In a real telecom production environment, this service would usually be one component in a larger platform.

```mermaid
flowchart LR
    User[MojTelekom Web / Mobile] --> CDN[CDN + WAF]
    CDN --> Ingress[Nginx / Kubernetes Ingress]
    Ingress --> Gateway[API Gateway]
    Gateway --> Auth[OAuth2/OIDC Authorization Server]
    Gateway --> WifiAPI[WiFi Admin API]

    WifiAPI --> Ownership[CRM/BSS Ownership Service]
    WifiAPI --> Redis[(Redis Cache)]
    WifiAPI --> Postgres[(PostgreSQL Primary)]
    Postgres --> Replica[(Read Replica)]
    WifiAPI --> SOAP[SOAP Platform Adapter]
    SOAP --> Platform[Network Platform / ACS]

    WifiAPI --> Kafka[Kafka Topics]
    Kafka --> AuditConsumer[Audit / Compliance Consumer]
    Kafka --> SearchIndexer[Search Indexer]
    SearchIndexer --> OpenSearch[(Elasticsearch / OpenSearch)]

    WifiAPI --> Metrics[Prometheus Metrics]
    Metrics --> Grafana[Grafana Dashboards]
    WifiAPI --> Logs[Structured Logs]
    Logs --> Loki[Grafana Loki or ELK]
    Vault[Vault / Cloud Secrets Manager] --> WifiAPI
```

Recommended production components:

- Frontend: React or mobile MojTelekom client calls only the API Gateway, never the internal service directly.
- Edge: CDN/WAF protects against common attacks, request floods, malicious payloads, and bad IP reputation.
- Nginx/Ingress: TLS termination, routing, request size limits, timeouts, and Kubernetes ingress policies.
- API Gateway: OAuth2/JWT validation, rate limiting, quotas, request/response policy, API versioning, and central audit metadata.
- Auth: Keycloak, Azure AD, Auth0, or an internal OIDC provider for customer identity.
- Authorization: customer-to-CPE ownership must be checked against CRM/BSS/customer inventory before GET or PUT.
- Database: PostgreSQL for transactional source of cached WiFi data, inventory, audit rows, and sync history.
- Redis: optional short-lived cache for hot reads, idempotency keys, rate-limit counters, or distributed locks.
- Kafka: useful for asynchronous audit events, WiFi change events, inventory updates, sync completion events, and retry/dead-letter flows.
- Elasticsearch/OpenSearch: not a transactional source of truth; useful for operational search over audit logs, CPE inventory, correlation IDs, and troubleshooting views.
- Observability: Micrometer + Prometheus + Grafana for metrics; OpenTelemetry tracing; Loki/ELK for structured logs.
- Secrets: Vault, AWS Secrets Manager, Azure Key Vault, or Kubernetes secrets sealed by KMS. Never store API keys/passwords in Git.
- Deployment: Docker image, Kubernetes Deployment, ConfigMaps, Secrets, readiness/liveness probes, HPA, and rolling updates.

Enterprise scheduler options:

- Small/medium scale: Spring scheduler with ShedLock so only one pod runs the job.
- Larger scale: Spring Batch with restartability, skip/retry policies, partitioning, and job repository.
- Very large scale: claim-based workers using PostgreSQL `FOR UPDATE SKIP LOCKED`, Kafka work queues, or a dedicated orchestration platform.
- Best platform option: if the external SOAP platform later provides bulk or delta APIs, use those instead of polling each CPE.

Enterprise OWASP Top 10 security approach:

- Broken Access Control: enforce customer-to-CPE ownership before GET/PUT; never trust `cpeId` as proof of ownership.
- Cryptographic Failures: TLS everywhere, mTLS internally where needed, secrets in Vault/Cloud Secrets Manager, no credentials in Git.
- Injection: Bean Validation, enum binding, parameterized JPA access, no dynamic SQL or string-built SOAP.
- Insecure Design: explicit application ports, ownership policy boundary, audit log, rate limits, and safe failure modes.
- Security Misconfiguration: separate `local`, `prod`, and `secure` profiles; minimal actuator exposure in production.
- Vulnerable Components: Maven dependency updates, dependency scanning, SonarQube, and container image scanning in CI.
- Identification/Auth Failures: OAuth2/OIDC in production, short-lived JWTs, API Gateway enforcement, no anonymous business access.
- Software/Data Integrity Failures: CI pipeline, signed images/artifacts, controlled migrations, immutable Docker images.
- Logging/Monitoring Failures: correlation IDs, structured logs, metrics, alerts, audit trail, and no sensitive payload logging.
- SSRF: strict outbound allow-list for platform URLs, no user-controlled SOAP target URL.

Why Kafka/Elasticsearch are not in this take-home implementation:

- The task contract only requires GET/PUT and optional scheduler/security/logging/profiles.
- Adding Kafka or Elasticsearch locally would increase complexity without changing the required REST/SOAP behavior.
- The README documents where they belong in production, while the code stays focused and reviewable.
