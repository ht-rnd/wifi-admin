# Submission notes — Valentina Viskov

Ove bilješke prate rješenje zadatka. `README.md` je originalni task-provider file i namjerno nije mijenjan.

## AI workflow (Claude Code)

Rješenje je razvijeno uz **Claude Code**. Konvencije koje sam zadala kao smjernice generatoru žive u [.claude/skills/](.claude/skills) i primjenjuju se automatski kad se dodiruje odgovarajući sloj koda:

| Skill | Domena |
|-------|--------|
| [spring-boot-conventions](.claude/skills/spring-boot-conventions/SKILL.md) | Layering (controller / service / adapter), `@ControllerAdvice` + generirani `ErrorBody`, config profili, testing piramida (unit / slice / Testcontainers) |
| [openapi-contract-first](.claude/skills/openapi-contract-first/SKILL.md) | DTO-ovi i kontroler interface generiraju se iz [openapi/openapi.yaml](openapi/openapi.yaml) preko `openapi-generator-maven-plugin` — nikad ručno |
| [soap-client-cxf](.claude/skills/soap-client-cxf/SKILL.md) | CXF `wsdl2java` iz [wsdl/wifi-platform.wsdl](wsdl/wifi-platform.wsdl), `SOAPAction`, timeout/logging kroz `HTTPConduit`, fault → REST error mapping |
| [react-openapi-client](.claude/skills/react-openapi-client/SKILL.md) | React + TS klijent generiran iz istog OpenAPI dokumenta (single source of truth) |

Skills služe i kao **lightweight ADR** — svaki dokumentira *zašto* je neka odluka donesena (npr. CXF umjesto Spring WS, Testcontainers umjesto H2, contract-first umjesto ručno pisanih DTO-ova). Za brzu orijentaciju prije čitanja koda, ovo je ulazna točka.

## Ključne tehničke odluke

- **Build:** Maven.
- **Java:** 21 (LTS s 2+ godine produkcijskog iskustva; current LTS 25 još svjež za enterprise).
- **Framework:** Spring Boot 3.x.
- **SOAP klijent:** Apache CXF (`cxf-codegen-plugin` iz `wsdl/wifi-platform.wsdl`).
- **REST DTO-ovi:** generirani iz `openapi/openapi.yaml` (`openapi-generator-maven-plugin`, `interfaceOnly=true`).
- **Error handling:** contract-first — `@RestControllerAdvice` vraća generirani `ErrorBody` (`{ message, code }`) iz spec-a. `ProblemDetail` (RFC 7807) svjesno nije korišten jer bi kršio kontrakt.
- **DB testovi:** Testcontainers PostgreSQL (ako je uključen DB bonus).

## Scope

<!-- Popuniti kad se scope zamrzne. -->
