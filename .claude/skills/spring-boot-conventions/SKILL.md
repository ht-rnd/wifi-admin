---
name: spring-boot-conventions
description: Senior-level Spring Boot conventions for the wifi-admin project — layering, error handling, config, logging, testing. Use whenever writing or reviewing Spring Boot code in Java or Kotlin for this project (or similar REST-wraps-SOAP services).
---

# Spring Boot conventions (senior level)

Apply these when writing/reviewing Spring Boot code in this repo. Match, don't invent.

## Package layout

```
com.example.wifiadmin
├── config/            # @Configuration, @ConfigurationProperties
├── web/               # @RestController implementing generated OpenAPI interface
│   └── error/         # @ControllerAdvice → ErrorBody (from generated spec)
├── domain/            # pure model — no Spring, no JPA, no SOAP
├── service/           # orchestration, business rules
├── platform/          # SOAP adapter (uses CXF-generated port), fault mapping
├── persistence/       # JPA entities, repositories, mappers
└── scheduler/         # @Scheduled jobs
```

Rules:
- `domain` is framework-agnostic; entities/DTOs/SOAP types are separate and mapped at boundaries via **hand-rolled mapper classes** in each boundary package (`web/WifiWebMapper`, `platform/PlatformMapper`, `persistence/PersistenceMapper`). Mapping surface is small (~3 pairs × 5 fields); MapStruct annotation processor is overkill and adds build complexity for negligible gain.
- Controllers do NOT call SOAP or repositories directly — always via `service`.
- `platform` and `persistence` never appear in `web` imports.

## Error handling

- Single `@RestControllerAdvice` returning the `ErrorBody` DTO **generated from `openapi/openapi.yaml`** (`{ message, code }`). Do NOT return Spring's `ProblemDetail` — it violates the contract shape.
- RFC 7807 `ProblemDetail` is deliberately NOT used here because the spec is authoritative. If a future spec version adopts 7807, migration is a single change in the advice class — the internal exception hierarchy already carries enough context (message + code) to build either shape.
- Explicit exception → status mapping:
  - `CpeNotFoundException` → 404
  - `WifiValidationException` (business rule, e.g. WPA2_PSK without password) → 400
  - `MethodArgumentNotValidException` / `ConstraintViolationException` → 400
  - `PlatformException` (SOAP fault, timeout, IO) → 502
  - Fallback `Exception` → 500 with generic message (never leak stack traces).
- Never rely on default Spring error page.

## Business validation

- Bean Validation on request DTOs for syntactic rules.
- Semantic rule "password required when encryption ≠ OPEN" belongs in `service`, throws `WifiValidationException`. Do not stuff it into a custom `@Constraint` — the rule references two fields and is easier to test as service logic.

## Configuration

- Externalize everything platform-related via `@ConfigurationProperties(prefix = "wifi.platform")`: URL, connect/read timeouts, retry, credentials.
- Profiles: `dev` (verbose logging, SOAP envelope logging on), `test` (fast timeouts), `prod` (JSON logs, actuator secured).
- Secrets NEVER in `application.yml` — only `${WIFI_PLATFORM_PASSWORD}` placeholders resolved from env.

## Logging

- SLF4J only. No `System.out`.
- Structured JSON in prod (`logstash-logback-encoder`).
- MDC `correlationId` set by a `Filter` from `X-Correlation-Id` header (generate if missing), propagate to SOAP call.
- Log at INFO on entry/exit of service methods with cpeId; DEBUG for payloads; NEVER log passwords or full SOAP envelope in prod.

## Security

- Spring Security dependency present even if endpoints public initially.
- Actuator: only `/actuator/health` and `/actuator/info` unauthenticated; rest behind basic auth or disabled in prod profile.
- CORS: explicit allowlist per profile (React FE origin in dev).

## Testing pyramid

- **Unit**: services with Mockito, pure Java, no Spring context. Fast.
- **Web slice**: `@WebMvcTest` per controller — verifies routing, validation, error mapping. Mock service.
- **Persistence slice**: `@DataJpaTest` with Testcontainers PostgreSQL (NOT H2 — dialect drift is a real senior red flag).
- **Platform adapter**: WireMock or MockWebServer serving canned SOAP envelopes; verify SOAPAction header, request XML shape, fault mapping.
- **End-to-end**: `@SpringBootTest` + Testcontainers PG + WireMock for platform. One happy path per REST endpoint + one failure path per error category.

## Build

- Prefer Maven (matches enterprise HT/Telekom convention) unless there's a reason for Gradle.
- Java 21 (LTS). `spring-boot-starter-parent` 3.x.
- Plugins: `openapi-generator-maven-plugin` (see `openapi-contract-first` skill), `cxf-codegen-plugin` (see `soap-client-cxf` skill), `jacoco-maven-plugin`.

## Non-negotiables for senior code review

1. No business logic in controllers.
2. No `@Autowired` on fields — constructor injection, `final` fields.
3. No returning `null` from services — `Optional<T>` or throw.
4. No swallowed exceptions.
5. No `String` concatenation in log statements — parameterized `log.info("cpe={}", cpeId)`.
6. Every public service method has a test.
