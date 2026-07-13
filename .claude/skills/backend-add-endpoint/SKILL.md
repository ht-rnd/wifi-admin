---
name: backend-add-endpoint
description: Add or change a REST endpoint in the Spring Boot backend, keeping the layered architecture, OpenAPI contract, validation, error mapping, and tests in sync. Use when the user asks to add/modify a REST route, request/response field, or business rule on the API.
---

# Add a REST endpoint (backend)

The backend is a thin REST wrapper over the SOAP platform. Requests flow
`web → service → soap` and never skip a layer. Domain types are immutable
Java records. Follow the existing `wifi-parameter` slice as the template.

## Layers and where things live

| Concern | Package | Example |
|---|---|---|
| HTTP mapping, Swagger annotations | `web/` | `WifiController.java` |
| Request/response DTO + bean validation | `web/dto/` | `WifiConfigurationDto.java` |
| DTO ↔ domain mapping | `web/` | `WifiConfigurationMapper.java` |
| Exception → HTTP status + `ErrorBody` | `web/` | `GlobalExceptionHandler.java` |
| Orchestration + business validation call | `service/` | `WifiService.java`, `WifiConfigurationValidator.java` |
| Domain model | `domain/` | `WifiConfiguration.java`, enums |
| Platform I/O | `soap/` | see `backend-soap-operation` skill |

## Checklist

1. **Domain** — model the data as an immutable `record` in `domain/`. Enums that
   carry behaviour follow `EncryptionType.requiresPassword()`.
2. **DTO** — new record in `web/dto/` mirroring the OpenAPI schema. Structural
   rules only via Bean Validation (`@NotBlank`, `@NotNull`); add `@Schema`
   examples. Cross-field/business rules do **not** go here.
3. **Mapper** — add `toDomain`/`toDto` in a `web/` mapper. Apply OpenAPI defaults
   here (e.g. omitted `encryptionType` → `OPEN`).
4. **Controller** — method annotated with `@GetMapping`/`@PutMapping` etc.,
   `@Valid` on the body, explicit `produces`/`consumes`, and `@ApiResponses` for
   every status the endpoint can return. Delegate to the service; keep it thin.
5. **Service** — orchestrate in `service/`. Call the validator before any write,
   then the platform client, then refresh the reader via `reader.onUpdated(...)`
   for writes. Log at `info` with `cpeId` context.
6. **Business validation** — cross-field rules go in a `@Component` validator
   that throws `InvalidWifiConfigurationException` (→ 400).
7. **Error mapping** — reuse `GlobalExceptionHandler`. Every `ErrorBody` has a
   stable `code` string (`VALIDATION_ERROR`, `CPE_NOT_FOUND`, `PLATFORM_ERROR`,
   `INTERNAL_ERROR`). Add a new handler + code only for a genuinely new failure.
8. **OpenAPI** — update `openapi/openapi.yaml` in the same change. The contract
   is the source of truth; statuses and schemas must match the controller.
9. **Tests** — add cases to `WifiApiIntegrationTest` (`@SpringBootTest` +
   `@AutoConfigureMockMvc`, `WifiPlatformClient` mocked with `@MockBean`). Assert
   status **and** the `ErrorBody.code` for error paths. Unit-test any new
   validator/mapper logic directly.

## Status mapping (keep consistent)

- invalid input / broken business rule → **400** `VALIDATION_ERROR`
- unknown `cpeId` → **404** `CPE_NOT_FOUND` (from `CpeNotFoundException`)
- platform fault/timeout/comms failure → **502** `PLATFORM_ERROR`
- anything unexpected → **500** `INTERNAL_ERROR`

## Verify

```bash
cd backend && mvn -q test
```
Run the endpoint against the stack (`docker compose up -d`) and confirm the
Swagger UI at http://localhost:8081/swagger-ui.html reflects the new contract.
