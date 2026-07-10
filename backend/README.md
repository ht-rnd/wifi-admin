# WiFi Admin API (backend)

Spring Boot REST API that wraps the existing WiFi **platform SOAP** service. It exposes the two
REST operations from [`../openapi/openapi.yaml`](../openapi/openapi.yaml) and, per request, calls the
SOAP platform described in [`../wsdl/wifi-platform.wsdl`](../wsdl/wifi-platform.wsdl), mapping the same
business model JSON ⇄ SOAP in both directions.

- **Stack:** Java 25 (LTS), Spring Boot 4.0, Maven, **Apache CXF** (SOAP client generated from the WSDL).

**Endpoints** (all documented in the served OpenAPI / Scalar, see *API documentation* below):

| Method & path | Auth | Notes |
|---------------|------|-------|
| `GET /wifi-parameter/{cpeId}` | — (open) | legacy → SOAP `getCpeID` |
| `PUT /wifi-parameter` | — (open) | legacy → SOAP `updateCpeId` (changes the **whole config**, despite the name) |
| `POST /auth/login` | — (open) | `{username, password}` → `{token, role}` (JWT) |
| `GET /2.0/wifi-parameter` | JWT (ADMIN/VIEWER) | **paginated list** of summaries (no password) |
| `GET /2.0/wifi-parameter/{cpeId}` | JWT (ADMIN/VIEWER) | full config |
| `PUT /2.0/wifi-parameter` | JWT (**ADMIN**) | VIEWER → 403 |

## Architecture

```
controller (WifiController, WifiControllerV2,     REST/JSON, validation, HTTP verbs;
            AuthController)                        JWT-secured /2.0 + /auth/login
        │
service (IWifiService → impl.WifiService,          business rules (password vs. encryption),
         impl.validator, impl.PlatformSyncService, cache-aside + write-through, startup + nightly sync,
         impl.JwtService, impl.UserSeeder)         JWT issue/verify, demo-user seeding
        │
        ├── repository (WifiConfigRepository,       Postgres read-cache; password encrypted at rest
        │   UserRepository) + model.jpa (entities) (model.converter.EncryptedStringConverter;
        │   + model.mapper (WifiPersistenceMapper)  model.mapper: DTO ⇄ entity, MapStruct)
        │        │
        │     [ Postgres ]
        │
        └── soap (WifiPlatformSoapClient)          fault → exception mapping (404/502)
                 │  (model.mapper.WifiMapper: DTO ⇄ SOAP model — MapStruct)
           platform.generated (CXF wsdl2java:      JAX-WS port + JAXB beans, generated
             WifiPlatformPortType + JAXB beans)    from wsdl/wifi-platform.wsdl at build time
                 │
           [ WiFi platform SOAP mock — Mockoon ]
```

The `service` layer is the only place that knows both back-ends exist; it decides read-from-cache vs.
fetch-from-platform. The SOAP details (envelope, prefixes, SOAPAction, faults) never leak above the
`soap` package, and JPA/entity concerns stay in `model.jpa` / `repository`.

The `model` package groups the domain types: `model.dto` (REST DTOs), `model.jpa` (JPA entities),
`model.mapper` (MapStruct mappers), `model.converter` (the AES `EncryptedStringConverter`).

Cross-cutting concerns live in `inf` (infrastructure): `inf.config` (`@ConfigurationProperties` + Spring
beans for the SOAP client, persistence, cache, sync, crypto, metrics, security/JWT, CORS),
`inf.exception.handler` (`GlobalExceptionHandler` → `ErrorBody`), `inf.web.filter` (`MDCLoggingFilter`
correlation id + `JwtAuthFilter` bearer-token auth) and `inf.aop` — `RestEndpointLoggingAspect`
(controller entry/exit) and `MethodTracingAspect` (SOAP-call timing + service-layer trace). See
*Resilience & observability* below.

The SOAP client is **generated from the contract** by the `cxf-codegen-plugin` (`wsdl2java`) into
`target/generated-sources/cxf` (package `com.ht.wifiadmin.platform.generated`) — so the client always
tracks `wsdl/wifi-platform.wsdl` and there is no hand-maintained SOAP plumbing. `WifiPlatformSoapClient`
is a thin adapter that calls the generated port and translates CXF `SoapFault`s into the application's
exceptions; `PlatformClientConfig` builds the client (endpoint, timeouts, prefixes) as a Spring bean.

### How the JAXB beans + JAX-WS client are generated

The `platform.generated` package is **not committed** — it is produced from the WSDL on every build by
the CXF `wsdl2java` tool, wired into Maven's `generate-sources` phase (see `pom.xml`):

```xml
<plugin>
  <groupId>org.apache.cxf</groupId>
  <artifactId>cxf-codegen-plugin</artifactId>
  <version>${cxf.version}</version>          <!-- 4.2.2 -->
  <executions>
    <execution>
      <id>generate-platform-client</id>
      <phase>generate-sources</phase>
      <goals><goal>wsdl2java</goal></goals>
      <configuration>
        <sourceRoot>${project.build.directory}/generated-sources/cxf</sourceRoot>
        <wsdlOptions>
          <wsdlOption>
            <wsdl>${project.basedir}/../wsdl/wifi-platform.wsdl</wsdl>
            <extraargs>
              <extraarg>-p</extraarg>
              <extraarg>com.ht.wifiadmin.platform.generated</extraarg>   <!-- target package -->
            </extraargs>
          </wsdlOption>
        </wsdlOptions>
      </configuration>
    </execution>
  </executions>
</plugin>
```

- **Input:** the given contract [`../wsdl/wifi-platform.wsdl`](../wsdl/wifi-platform.wsdl) (and its inline XSD).
- **Output:** `target/generated-sources/cxf/com/ht/wifiadmin/platform/generated/` — the JAXB beans
  (`WifiConfigurationType`, `GetCpeIdRequest/Response`, `UpdateCpeIdRequest/Response`, enums,
  `ObjectFactory`) plus the JAX-WS port `WifiPlatformPortType` and `WifiPlatformService`.
- **When:** automatically during any Maven build — `mvn compile`, `mvn test`, `mvn package`. To generate
  them on their own (e.g. to inspect the code): `mvn generate-sources`.
- **Not versioned:** the output lives under `target/` (git-ignored), so it always tracks the WSDL and
  never drifts. Nothing is hand-edited. In IntelliJ, `target/generated-sources/cxf` is picked up as a
  generated sources root after a Maven reimport.

> One consequence of `wsdl2java`: `xjc` renames enum constants with digits, so `WPA2_PSK` becomes
> `WPA_2_PSK` on the generated `EncryptionType`. `WifiMapper` bridges that back to the REST enum via the
> XSD value — see *Error handling* below and the mapper's javadoc.

### Interop notes (generated client ↔ Mockoon mock)

The mock reads the request via `xml-js` (it matches **literal prefixed paths**, not resolved
namespaces) and accepts either `soap:`/`tns:` or `soapenv:`/`v1:`. CXF already emits `soap:` for the
envelope; we pin the platform namespace to `tns` (`JAXBDataBinding.setNamespaceMap`) so the payload
lands on a branch the mock understands.

Because the mock is a lightweight Node process that returns *slightly* non-standard responses, three
small allowances are made on the client (see `PlatformClientConfig` + `LenientSoapResponseInterceptor`):

| Mock quirk | Symptom in a strict SOAP stack | Handling |
|------------|--------------------------------|----------|
| Resets the socket on CXF's default `java.net.http` conduit | `Connection reset` / `header parser received no bytes` | force the classic URL-connection conduit; send a plain, buffered request (`allowChunking=false`) |
| A stray newline before `<?xml?>` in the update response | Woodstox: `Illegal processing instruction target "xml"` | `LenientSoapResponseInterceptor` trims leading whitespace |
| An undeclared `tns:` prefix in `<faultcode>tns:NotFound</faultcode>` | CXF: `Invalid QName in mapping` | the same interceptor declares `xmlns:tns` on the envelope |

A spec-compliant platform would need none of these; they exist purely for mock interop and are isolated
in one interceptor.

## Error handling

Errors return the `ErrorBody` schema from the OpenAPI spec (`{ message, code }`, `application/json`)
with meaningful HTTP statuses. `code` is a stable, machine-readable value the client can branch on.

| Situation                                             | HTTP | `code`                  |
|-------------------------------------------------------|------|-------------------------|
| Structural validation (missing/oversized field)       | 400  | `VALIDATION_ERROR`      |
| Business rule (e.g. password vs. encryption)          | 400  | `PASSWORD_REQUIRED`, `PASSWORD_NOT_ALLOWED`, `PASSWORD_LENGTH_INVALID` |
| Malformed JSON                                        | 400  | `MALFORMED_REQUEST`     |
| Unknown `cpeId` (platform `NotFound` fault)           | 404  | `CPE_NOT_FOUND`         |
| Platform unreachable / timeout / unexpected fault     | 502  | `PLATFORM_ERROR`        |

Business rules (`WifiConfigValidator`): encryption defaults to `OPEN` when omitted; `OPEN` must carry
no password; every other mode requires one; WPA pre-shared keys (`WPA_PSK`, `WPA2_PSK`, `WPA3_SAE`)
must be 8–63 characters.

## Persistence, caching & sync

Reads are served from a **Postgres store** rather than the platform, per the bonus task. The platform
stays the source of truth; the database is a materialised read-cache.

- **Read (`GET`) — cache-aside with TTL.** A row that is fresh (synced within `app.cache.max-age`,
  default 15 min) is returned straight from the database. A missing or *stale* row is re-fetched from the
  platform, stored, and returned. So steady-state reads never touch the platform, and staleness is bounded
  by the TTL even between nightly syncs.
- **Write (`PUT`) — write-through.** The update goes to the platform first (source of truth); only the
  confirmed result is written to the store. A platform failure (502) leaves the database untouched.
- **Startup + nightly sync.** `PlatformSyncService` warms the read-cache once on `ApplicationReadyEvent`,
  immediately after the app has started, then refreshes the same configured CPE set on the scheduled cron
  (`@Scheduled`, `app.sync.cron`, default 02:00 every day in `app.sync.zone`, default `Europe/Zagreb`).
  Containers normally run on UTC, so the scheduler zone is configured explicitly. CPE ids are generated
  from `app.sync.cpe-id-prefix` + `001..count`. Each CPE is refreshed independently — one failure is logged
  and the run continues. The platform has no "list" operation, hence the configured id set.
- **Password at rest is encrypted** (`EncryptedStringConverter`) — never stored in clear text; a database
  dump alone is useless without the key. See *Security* below for the scheme (AES-256-GCM, HKDF-derived key,
  versioned for rotation). `last_synced_at` records freshness.

Schema is owned by **Flyway** (`db/migration/V1__create_wifi_config.sql`); Hibernate runs in `validate`
mode. H2 is not used — dev/prod run Postgres (docker-compose), tests run a real Postgres via Testcontainers.

### Sync flow

The sync path has two triggers and one implementation. Startup sync is fired by `ApplicationReadyEvent`, so
the read-cache is warm as soon as the app comes up. The recurring sync is fired by Spring scheduling at
`app.sync.cron` in `app.sync.zone` (`Europe/Zagreb` by default). Both paths call the same
`syncFromPlatform()` method.

![Startup and nightly sync UML sequence](docs/sync-sequence-uml.svg)

PlantUML source: [`docs/sync-flow.puml`](docs/sync-flow.puml).

If one CPE fails, the exception is caught inside the loop, logged as `SKIPPED`, and the next configured CPE
is still refreshed. The sync does not require a platform "list" operation; the configured prefix and count
define the refresh set.

## Resilience & observability

The platform is a flaky external SOAP service, so calls to it are made resilient and observable — all with
zero extra libraries (Spring Boot 4 / Framework 7 natives + Micrometer, which ships with Actuator).

- **Retry (native `@Retryable`).** `WifiPlatformSoapClient.getCpe/updateCpe` use Spring's native `@Retryable`
  (`org.springframework.resilience`, enabled by `@EnableResilientMethods` — no external library): a transient
  `PlatformException` (timeout, connection reset — the mock resets sockets) is retried up to 2 times with
  exponential backoff (200ms → 400ms, capped at 1s). A `CpeNotFoundException` (definitive 404) is **not**
  retried (only `PlatformException` is `includes`d). The policy is tunable via `platform.retry.*` in
  `application.yml`.
- **SOAP timing (AOP).** `MethodTracingAspect` logs each SOAP call and its duration at INFO
  (`SOAP getCpe completed in 148ms`) — so platform latency, and every retry attempt, is visible separately
  from total request time.
- **Metrics (Micrometer).** The same SOAP calls are timed as `platform.soap.calls` (tags: `operation`,
  `exception`) via `@Timed` + Micrometer's `TimedAspect`, exposed at
  `/actuator/metrics/platform.soap.calls`. HTTP endpoints are covered by Boot's built-in
  `http.server.requests`. Ready for Prometheus/Grafana.
- **Correlation id + tracing.** `MDCLoggingFilter` stamps a correlation id on every request (in the log
  pattern and the `X-Correlation-Id` response header); `MethodTracingAspect` adds a DEBUG trace of the
  `service.impl` layer (args, result, duration) in the `dev` profile.
- **Health.** `/actuator/health` (liveness/readiness probes enabled) stays public for orchestrators.

### Logging flow

Every HTTP request gets a correlation id before it reaches Spring MVC. If the caller sends
`X-Correlation-Id`, that value is reused; otherwise `MDCLoggingFilter` generates a UUID. The id is stored in
SLF4J's MDC, echoed back in the response header and printed by the configured log pattern, so REST logs,
service traces and SOAP timing can be tied back to the same request.

![Logging and observability UML sequence](docs/logging-sequence-uml.svg)

PlantUML source: [`docs/logging-flow.puml`](docs/logging-flow.puml).

| Component | Level | What it logs | Notes |
|-----------|-------|--------------|-------|
| `MDCLoggingFilter` | DEBUG | generated/reused correlation id | Always sets `X-Correlation-Id`; clears MDC after the request. |
| `RestEndpointLoggingAspect` | DEBUG / ERROR | controller entry/exit, request/response payloads, duration, errors | DEBUG payload logging stays off in the `prod` profile. |
| `MethodTracingAspect.timeSoapCall` | INFO / WARN | SOAP operation duration or failure | Fires for each retry attempt, so platform latency is visible. |
| `MethodTracingAspect.traceServiceCall` | DEBUG | service method args, result, duration, exception | Active only when DEBUG is enabled, typically `dev`. |
| Micrometer `@Timed` | metrics | `platform.soap.calls` with operation/exception tags | Exposed through `/actuator/metrics/platform.soap.calls`. |

## Run

### Option A — everything in Docker (recommended)

From the **repository root** (builds this backend and starts it next to the mock):

```bash
docker compose up -d --build
```

For everyday startup, when the images are already current, this is enough:

```bash
docker compose up -d
```

Use `--build` after code or resource changes (for example `src/main/resources/static/openapi.yaml`, which
Scalar serves from the backend image). Without rebuilding, an already-created container can still serve the
old bundled OpenAPI file.

Compose starts the whole stack — the SOAP mock, **Postgres**, this API, and the **React UI** (the UI is a
separate project under [`../frontend/`](../frontend/); this README covers the backend only).

- REST API: <http://localhost:8081>
- UI (React): <http://localhost:8082> (login `admin`/`admin123` or `viewer`/`viewer123`)
- Mock (SOAP): <http://localhost:8080/platform>
- Postgres: `localhost:5432` (db `wifiadmin`, user/pass `wifi`/`wifi`)
- Health: <http://localhost:8081/actuator/health>

To start just the backend and its dependencies (no UI): `docker compose up -d platform-mock postgres wifi-admin`.

### Option B — run the app locally, mock + DB in Docker

```bash
docker compose up -d platform-mock postgres   # from the repo root
cd backend
mvn spring-boot:run                            # talks to the mock + Postgres on localhost by default
```

> Requires **JDK 25** locally (Option A / Docker does not — the image bundles it).
> No Maven installed? Use the build stage of the Docker image, or add a wrapper with
> `mvn -N wrapper:wrapper` and then use `./mvnw`.

### Option C — deploy to the cloud (Fly.io)

Two Fly apps (mock + API), both auto-stopping when idle. See
[`../deploy/fly/README.md`](../deploy/fly/README.md) for step-by-step commands.

## Security

The bundled OpenAPI contract ([`../openapi/openapi.yaml`](../openapi/openapi.yaml)) **declares no security
scheme**, so the two **legacy** endpoints (`GET /wifi-parameter/{cpeId}`, `PUT /wifi-parameter`) are left
**fully open** — an exact 1:1 with the contract, unchanged and unauthenticated for backward compatibility.
Authentication is instead added on a **new, versioned API surface** (`/2.0`) that exposes the same
functionality through the same service layer, without touching the legacy endpoints. Beyond that:

- the WiFi password is **encrypted at rest** by `EncryptedStringConverter` — never in clear text, so a DB
  dump / backup / DBA snoop is useless without the key;
- the `prod` profile **fails fast** if a required secret (`SPRING_DATASOURCE_PASSWORD`, `WIFI_DB_SECRET`) is absent;
- the API is **stateless** (no sessions) — JWT bearer tokens, no server-side state.

### JWT authentication + RBAC (`/2.0`)

The new `/2.0/wifi-parameter` API version is protected with stateless **JWT** bearer tokens and two roles:

| Role        | `GET /2.0/wifi-parameter` (list) | `GET /2.0/wifi-parameter/{cpeId}` | `PUT /2.0/wifi-parameter` |
|-------------|:--------------------------------:|:---------------------------------:|:-------------------------:|
| **ADMIN**   | ✅ 200                           | ✅ 200                            | ✅ 200                    |
| **VIEWER**  | ✅ 200                           | ✅ 200                            | ⛔ 403                    |
| *no token*  | ⛔ 401                           | ⛔ 401                            | ⛔ 401                    |

- **List endpoint (paginated):** `GET /2.0/wifi-parameter` returns a **page of summaries** from the local
  store (no platform call — the platform has no "list" operation). Standard Spring paging params:
  `?page=0&size=20&sort=cpeId` (defaults: page 0, size 20, sorted by `cpeId`). The body is a Spring `Page`
  (`content`, `totalElements`, `totalPages`, `number`, `size`, …). Each item is a
  `WifiConfigurationSummaryDto`: `{ cpeId, wifiBand, ssid, encryptionType, lastSyncedAt }` — **no password**,
  so the secret never leaves the store for the list view. Used by the frontend table/cards.
- **Login:** `POST /auth/login` with `{username, password}` → `{token, role}`. Send the token as
  `Authorization: Bearer <token>` on `/2.0` calls. Tokens are HS256 and expire after
  `app.jwt.expiration-minutes` (default 15 min); the signing secret is `app.jwt.secret` (`JwtService`).
- **Demo users** (seeded on startup when `app_user` is empty, BCrypt-hashed — *demo only, never reuse*):
  `admin`/`admin123` (ADMIN), `viewer`/`viewer123` (VIEWER). Passwords are stored only as BCrypt hashes.
- **Filter chain** (`SecurityConfig`): a `JwtAuthFilter` (`OncePerRequestFilter`) populates the security
  context from a valid token; the legacy endpoints, `/auth/login`, the docs and health stay `permitAll`.
  Failed login returns a generic `INVALID_CREDENTIALS` (never reveals whether a username exists).

![Login and JWT authorization UML sequence](docs/jwt-login-sequence-uml.svg)

PlantUML source: [`docs/jwt-login-flow.puml`](docs/jwt-login-flow.puml).

- **CORS:** the browser frontend runs on a different origin (`:8082`), so its origin is allowlisted via
  `app.cors.allowed-origins` (default `http://localhost:8082`, comma-separated / `APP_CORS_ALLOWED_ORIGINS`).
  Preflight is handled by the security chain; a disallowed origin gets no `Access-Control-Allow-Origin`.
- **Versioning:** Spring Boot 4's native API versioning (`version = "2.0"` on the mappings). Because the
  built-in path-segment strategy treats *every* request's first segment as a version (which rejects the
  legacy paths), a small custom `ApiVersionResolver` in `WebConfig` reads the first segment only when it
  looks like a version — so legacy / `/auth` / `/docs` / `/actuator` are unaffected.

> **Out of scope** (future work, not implemented): refresh tokens, password reset, user self-registration /
> management, and deprecating the legacy unversioned endpoints (they stay indefinitely).

### Password encryption at rest

The stored password must be recoverable (the API returns it), so it is reversibly encrypted rather than
hashed. `EncryptedStringConverter` (a JPA `AttributeConverter`) applies:

- **AES-256-GCM** with a fresh random 12-byte IV per value and a 128-bit authentication tag (confidentiality
  + tamper detection). Stored form: `v1:base64(iv || ciphertext+tag)`.
- **HKDF-SHA256 key derivation** — the AES key is *derived* from `app.crypto.secret`, not the raw bytes, so
  any-length secret works and the key is bound to this purpose. The secret is validated at startup (≥ 32
  chars, else the app refuses to start).
- **Versioned for rotation** — the `v1:` prefix lets the key/scheme be rotated later (`v2:`) without
  ambiguity.

Everything rests on the secret. In **production**, supply it from a **KMS / secrets manager** (ideally
envelope encryption with a KMS-managed data key) rather than a plain env var, and never reuse the dev
default. This protects against database theft; it does not protect against an attacker who already holds
the key.

## Configuration

`platform.soap.*` (see `src/main/resources/application.yml`):

| Property                   | Env var                   | Default                          |
|----------------------------|---------------------------|----------------------------------|
| `platform.soap.endpoint`   | `PLATFORM_SOAP_ENDPOINT`  | `http://localhost:8080/platform` |
| `platform.soap.connect-timeout` |                      | `3s`                             |
| `platform.soap.read-timeout`    |                      | `5s`                             |
| `platform.retry.max-retries` / `.delay` / `.multiplier` / `.max-delay` | | `2` / `200ms` / `2.0` / `1s` |
| `spring.datasource.url`    | `SPRING_DATASOURCE_URL`   | `jdbc:postgresql://localhost:5432/wifiadmin` |
| `spring.datasource.username` | `SPRING_DATASOURCE_USERNAME` | `wifi`                     |
| `spring.datasource.password` | `SPRING_DATASOURCE_PASSWORD` | `wifi`                     |
| `app.cache.max-age`        |                           | `15m` (read-cache TTL)           |
| `app.sync.cron`            | `APP_SYNC_CRON`           | `0 0 2 * * *` (daily at 02:00; startup sync runs separately) |
| `app.sync.zone`            | `APP_SYNC_ZONE`           | `Europe/Zagreb`                  |
| `app.sync.cpe-id-prefix` / `app.sync.count` |          | `CPE_` / `12`                    |
| `app.crypto.secret`        | `WIFI_DB_SECRET`          | secret for the at-rest key (HKDF-derived, ≥ 32 chars); dev-only default — **override in prod** |
| `app.crypto.key-version`   |                           | `v1` (tag on new ciphertexts, for rotation) |
| `app.crypto.min-secret-length` |                       | `32` (startup fail-fast floor)   |
| `app.jwt.secret`           | `JWT_SECRET`              | HS256 signing secret (≥ 32 chars); dev-only default — **override in prod** |
| `app.jwt.expiration-minutes` |                         | `15` (JWT lifetime)              |
| `app.cors.allowed-origins` | `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:8082` (browser frontend origin) |

Profiles: `dev` (`-Dspring-boot.run.profiles=dev`) raises log verbosity; `prod`
(`SPRING_PROFILES_ACTIVE=prod`) drops every insecure default — `SPRING_DATASOURCE_PASSWORD` and
`WIFI_DB_SECRET` must come from the environment, so the app fails fast on startup if either is missing.

## Try it

Seed CPEs are `CPE_001` … `CPE_012` (see the root README):

```bash
# Fetch
curl -s http://localhost:8081/wifi-parameter/CPE_001

# Update (secured network)
curl -s -X PUT http://localhost:8081/wifi-parameter \
  -H "Content-Type: application/json" \
  -d '{"cpeId":"CPE_001","wifiBand":"BAND_2_4_GHZ","ssid":"Office-2G","encryptionType":"WPA2_PSK","password":"new-pass-123"}'

# Unknown CPE -> 404
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8081/wifi-parameter/CPE_999
```

The secured **`/2.0`** API needs a JWT (see *Security*). Log in, then send the token as a bearer:

```bash
# Log in (viewer = read-only, admin = read + write)
TOKEN=$(curl -s -X POST http://localhost:8081/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r .token)

# GET /2.0 list — paginated summaries (ADMIN or VIEWER) -> 200
curl -s "http://localhost:8081/2.0/wifi-parameter?page=0&size=20&sort=cpeId" -H "Authorization: Bearer $TOKEN"

# GET /2.0 single (ADMIN or VIEWER) -> 200
curl -s http://localhost:8081/2.0/wifi-parameter/CPE_001 -H "Authorization: Bearer $TOKEN"

# PUT /2.0 (ADMIN only; VIEWER -> 403) -> 200
curl -s -X PUT http://localhost:8081/2.0/wifi-parameter \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"cpeId":"CPE_001","wifiBand":"BAND_5_GHZ","ssid":"Office-5G","encryptionType":"WPA2_PSK","password":"new-pass-123"}'

# No token -> 401
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8081/2.0/wifi-parameter/CPE_001
```

See [`requests.http`](requests.http) for a ready-to-run set (IntelliJ HTTP client / VS Code REST Client).

## Test

Unit tests and the integration test are split by phase (Surefire vs. Failsafe):

```bash
mvn test      # fast unit tests only (no Docker)
mvn verify    # unit + the *IT integration test + coverage + javadoc gate (needs Docker)
```

**Unit tests** (Surefire, `mvn test`):
- `WifiConfigValidatorTest` — business rules.
- `WifiMapperTest` — DTO ⇄ generated SOAP model, incl. the `WPA2_PSK`/`WPA_2_PSK` enum bridge.
- `WifiControllerTest` — REST contract and HTTP status mapping (`@WebMvcTest`).
- `PlatformSyncServiceTest` — startup and nightly sync refresh every configured CPE and keep going when one fails.
- `JwtServiceTest` — token generation (username + role), expiry, and rejection of tampered / wrongly-signed tokens.
- `AuthControllerTest` — login success (both roles) and failure (wrong password, unknown user) → generic 401 (`@WebMvcTest`).

**Integration tests** (Failsafe, `mvn verify`):
- `WifiPlatformIT` — full `@SpringBootTest` driving the REST endpoints through the real generated CXF client
  against a **WireMock**-stubbed platform and a **real Postgres via Testcontainers**. The stubs reproduce the
  mock's quirks (leading newline before `<?xml?>`, undeclared `tns:` in the fault) so it proves
  `LenientSoapResponseInterceptor`, and it exercises the cache-aside path (a second read is served from the DB
  without hitting the platform). Covers GET → 200, unknown CPE → 404, PUT → 200, the served OpenAPI spec,
  and caching.
- `WifiSecurityIT` — full `@SpringBootTest` (real security chain + native versioning + Testcontainers Postgres
  with the demo users seeded; `IWifiService` mocked). Proves the legacy endpoints stay open (200, no auth), the
  `/2.0` RBAC (VIEWER GET → 200 / PUT → 403, ADMIN GET & PUT → 200, no token → 401), the **paginated list**
  endpoint (`GET /2.0/wifi-parameter` → a Spring `Page` of summaries, no password, 401 without a token), and
  **CORS** (the allowed frontend origin is echoed in `Access-Control-Allow-Origin`).

> `*IT` needs **Docker** running (Testcontainers); it is named `*IT` so only Failsafe/`mvn verify` runs it,
> keeping `mvn test` fast and Docker-free.

**Coverage** — JaCoCo runs during `mvn verify` (report at `target/site/jacoco/index.html`) and enforces a
floor: **≥ 80% line / ≥ 55% branch** (bundle-level; the generated SOAP client is excluded). The build fails
if coverage drops below it.

## CI

[`.github/workflows/ci.yml`](../.github/workflows/ci.yml) runs `mvn clean verify` (JDK 25, Maven cache) on
every push and PR to `main`. That single command runs every gate: unit tests (Surefire), the integration
test (Failsafe), the JaCoCo coverage check, and the **Javadoc doclint** gate (`failOnWarnings` — broken
`{@link}`s or malformed tags fail the build). GitHub-hosted runners provide the Docker daemon Testcontainers
needs.

## API documentation (Scalar)

A modern, interactive API reference — [Scalar](https://scalar.com) — is served straight from the app
and renders the project's OpenAPI contract:

- **Reference UI:** <http://localhost:8081/docs>
- **Raw spec:** <http://localhost:8081/openapi.yaml>

Notes:
- The canonical `../openapi/openapi.yaml` remains the **given legacy contract** and is not modified.
  The served spec (`src/main/resources/static/openapi.yaml`) keeps those legacy operations and adds the
  documented `/auth/login` + JWT-protected `/2.0` operations, split into separate Scalar tag groups
  (`Legacy WiFi (open)`, `Authentication`, `WiFi 2.0 (JWT)`).
- Scalar loads from a CDN, so the docs page needs internet access when opened.
