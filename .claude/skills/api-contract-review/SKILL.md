---
name: api-contract-review
description: Review OpenAPI (or SOAP WSDL) contract changes for breaking vs non-breaking, naming, versioning, and error shape consistency. Use when editing openapi.yaml, WSDL, or reviewing a PR that touches contract files.
---

# API contract review

Contract is the source of truth in this repo (contract-first with `openapi-generator-maven-plugin` and CXF `wsdl2java`). A wrong contract change breaks clients silently at build time or worse — at runtime.

## When to use
- Editing `src/main/resources/openapi/openapi.yaml` or platform WSDL/XSD
- Reviewing a PR that changes any contract file
- Before publishing a new API version

## Breaking vs non-breaking

**Non-breaking (safe to release under same version):**
- Adding an optional response field
- Adding an optional request field with server-side default
- Adding a new endpoint
- Loosening a validation (e.g. widening `maxLength`)
- Adding a new enum value **on request-only enums** (server accepts more; clients don't have to handle it)

**Breaking (bump major or use new path):**
- Renaming/removing any field
- Making an optional field required
- Changing a field's type or format
- Tightening validation (shorter `maxLength`, stricter pattern)
- Adding a new enum value **on response enums** — existing clients may hard-switch and throw on unknown values
- Reordering XML elements in a sequence (SOAP)
- Changing HTTP status codes returned for an error

**Special SOAP gotchas:**
- `xsd:sequence` order matters; XJC generates ordered accessors. Reordering breaks unmarshalling.
- Adding an element mid-sequence is breaking. Add at end or wrap in a `<choice>` group.
- Changing element `minOccurs` from `0` to `1` breaks all existing consumers.

## Naming conventions

- **JSON wire**: `camelCase` field names. Do NOT expose Java enum `snake_case` directly — spec's enum values are the wire values, generator picks safe Java identifier.
- **XML wire (SOAP)**: match existing convention of the platform. Do not mix.
- **Enum values**: stable, machine-readable. `BAND_2_4_GHZ` not `2.4 GHz`. Never localize enum values.
- **Endpoint paths**: nouns, plural for collections (`/wifi-parameters`), singular for singletons. `PUT /wifi-parameter` in this repo is a single-CPE upsert — document why singular.

## Error shape

- Single error DTO defined in `openapi.yaml` and returned from `@RestControllerAdvice`.
- Error `code` is a **stable machine identifier** (`cpe.not_found`, `password.required`), not a human sentence.
- `message` is human-readable, safe to display, does NOT leak internals (no stack traces, no SQL, no file paths).
- New error codes are additive; renaming a code is breaking.

## Versioning

- Prefer path-based versioning (`/v1/wifi-parameter`) over media type — easier to route through gateway, cache, deprecate.
- Deprecate before remove: mark endpoint `deprecated: true` in spec for at least one release + document sunset date in description.
- Never fork a spec; use OpenAPI 3.1 `$ref` composition instead.

## Generator hygiene

- Regenerate on every contract change; commit generated code review artifacts only if they land in a stable package (this repo generates on build, does not commit).
- Watch for name collisions: OpenAPI generator sanitizes leading digits (`BAND_5_GHZ` → `_5_GHZ`). Use `.getValue()` / `fromValue()` in mappers for the wire-safe representation.
- After every contract change: `mvn clean compile` then run test suite. Compilation failures = breaking change for callers.

## Review checklist

1. Is this change backwards compatible? (see lists above)
2. Are new fields validated (pattern, min/max)? Un-validated string fields = future incidents.
3. Are error codes stable and documented?
4. Does the naming match the rest of the spec?
5. Is there an example (`example:` key) for humans reading the doc?
6. Did the CI run against a real generated client? Local `mvn compile` is not enough — verify `src/main/generated` compiles AND downstream mappers still compile.
