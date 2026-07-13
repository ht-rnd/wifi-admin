# CLAUDE.md

Guidance for working in this repo. See [SOLUTION.md](SOLUTION.md) for the full
write-up and [README.md](README.md) for the original task.

## What this is

A REST API that wraps a legacy SOAP platform for managing WiFi parameters of CPE
devices. Two REST operations (`GET /wifi-parameter/{cpeId}`, `PUT /wifi-parameter`)
front two SOAP operations (`getCpeID`, `updateCpeId`). `updateCpeId` changes the
**whole WiFi config** (SSID, band, encryption, password), not just an id.

## Layout

| Path | What |
|---|---|
| `backend/` | Spring Boot 3, Java 21 — REST API + SOAP client |
| `frontend/` | React (Vite + TypeScript) UI over the REST API |
| `openapi/openapi.yaml` | REST contract (OpenAPI 3.0.3) — source of truth |
| `wsdl/wifi-platform.wsdl` | SOAP contract (SOAP 1.1, doc/literal) |
| `mockoon/` | Mockoon mock of the platform |
| `docker-compose.yml` | mock + Postgres + backend + frontend |

## Architecture

```
[React :3000] ──REST(JSON)──▶ [Backend :8081] ──SOAP 1.1(XML)──▶ [Mock :8080/platform]
                                     │
                                     ▼
                               [Postgres]  (read cache + nightly sync)
```

Backend request flow is strictly layered — never skip a layer:
`web (controller/dto/mapper) → service (orchestration + validation) → soap (platform I/O)`.
Domain types (`domain/`) are immutable Java records. Reads may be served from the
DB cache (`wifi.read-source=database`); writes always go to the platform (source
of truth), then refresh the cache.

## Conventions that bite if ignored

- **OpenAPI is the contract.** Change `openapi/openapi.yaml` in the same PR as any
  REST change; controller statuses/schemas must match.
- **SOAP is hand-rolled on purpose.** The mock reads request fields by literal
  `soap:`/`tns:` prefix, and returns `NotFound` as an HTTP-200 fault. So requests
  use fixed prefixes (`SoapEnvelopeBuilder`), responses are read raw and parsed
  namespace-aware by local name (`SoapResponseParser`). Do not replace with a
  generated JAX-WS client. Keep the XXE hardening in the parser.
- **Error contract.** All errors return `ErrorBody{message, code}` via
  `GlobalExceptionHandler`: 400 `VALIDATION_ERROR`, 404 `CPE_NOT_FOUND`,
  502 `PLATFORM_ERROR`, 500 `INTERNAL_ERROR`.
- **Validation split.** Structural rules = Bean Validation on the DTO; cross-field
  business rules (password vs. encryption type) = service-layer validator.
- **Feature toggles** via `@ConditionalOnProperty` and `@ConfigurationProperties`
  records (`wifi.read-source`, `wifi.security.enabled`, `wifi.sync.enabled`).
- **Frontend UI copy is Croatian**; validation mirrors the backend but the backend
  is authoritative.

## Common tasks → skills

Project skills live in `.claude/skills/` and auto-load in Claude Code:

- adding/changing a REST endpoint → **backend-add-endpoint**
- adding a SOAP platform operation → **backend-soap-operation**
- adding a frontend feature → **frontend-add-feature**

## Build & run

```bash
docker compose up -d --build          # prod stack: Postgres + DB cache + sync + auth-ready
docker compose -f docker-compose.dev.yml up -d --build   # dev stack: H2, platform reads, no auth, no Postgres
cd backend && mvn test                # backend tests
cd backend && mvn spring-boot:run     # backend only (H2, reads from platform, no auth)
cd frontend && npm install && npm run dev    # UI on :5173, proxies to :8081
cd frontend && npm run build          # type-check + prod build
```

Profiles: default = dev (H2, `read-source=platform`, auth off); `prod` = Postgres,
`read-source=database`, auth on, nightly sync enabled (see `application-prod.yml`).
