---
name: jpa-patterns
description: Senior-level JPA/Hibernate patterns for the wifi-admin persistence layer — entity design, fetch strategies, migrations, Testcontainers, concurrency. Use when writing @Entity, @Repository, Flyway scripts, or reviewing persistence code.
---

# JPA patterns (senior)

For the bonus 1 (audit log of CPE configuration changes) and any future persistence work.

## Entity design

- Prefer immutable value objects at domain layer; entities live only in `persistence/` and are mapped to/from domain via a hand-rolled mapper (same rule as SOAP/REST boundaries).
- Never expose an entity out of `persistence/` — service returns domain records.
- Fields:
  - `@Id` with a database-generated sequence (`GenerationType.SEQUENCE`) — NOT `IDENTITY` (breaks batching in Hibernate).
  - `@Version Long version` for optimistic locking on anything that can be updated concurrently (config revisions, audit rows are append-only so no version needed).
  - `Instant createdAt` populated by `@PrePersist`, never client-supplied.
- Equality: use business key (`cpeId`, natural id) with `@NaturalId`, or override `equals/hashCode` on the id AFTER assignment. Never rely on `Objects.equals(id, other.id)` for detached entities (both nulls collide).
- Enums stored as `EnumType.STRING`. Never `ORDINAL`.

## Fetch strategies

- Default all associations to `LAZY`. `EAGER` is a landmine — a single innocent `findAll()` fires N joins.
- For known access paths use **JPQL fetch join** or **entity graphs** rather than turning `LAZY` off.
- `@Query` in the repository for anything beyond simple derivations — derived names ("findByCpeIdAndCreatedAtBetween...") get unreadable at 3+ predicates.
- Projections: use interface projections or a DTO constructor (`new com.example.Row(...)`) for read models; do not load full entity to read one column.

## The N+1 detector

- Enable Hibernate statistics in tests: `spring.jpa.properties.hibernate.generate_statistics=true`.
- Assert query count in critical persistence tests using `SessionFactory.getStatistics().getQueryExecutionCount()`.
- In dev profile enable `spring.jpa.properties.hibernate.format_sql=true` + `logging.level.org.hibernate.SQL=DEBUG`, and add a Datasource proxy (P6Spy or `datasource-proxy`) so slow queries are visible in JSON logs with the correlationId.

## Migrations (Flyway)

- Flyway, not Hibernate `ddl-auto` (never `update` in prod, never `create-drop` outside of tests).
- One SQL file per change: `V{n}__short_description.sql`. Never edit a released migration — always add a new one.
- Migrations run **only on Postgres**; Testcontainers with the same major version as prod (`postgres:16-alpine`).
- Baseline strategy: when adding Flyway to an existing DB, `baselineOnMigrate=true` with explicit baseline version — document why.
- Rollbacks: forward-only. Design each migration as reversible-by-newer-migration, not by `undo` script.

## Concurrency

- Optimistic (`@Version`) for user-driven edits — surfaces as `OptimisticLockException`, map to HTTP 409.
- Pessimistic (`LockModeType.PESSIMISTIC_WRITE`) only when you can prove optimistic loses (e.g. a job queue where retries are expensive). Document the choice.
- `SERIALIZABLE` isolation is rarely the answer — prefer application-level idempotency keys.
- Never do "read-modify-write" over multiple transactions. If UI shows current state, it must send `version` back on save.

## Testing

- `@DataJpaTest` + Testcontainers Postgres — NOT H2. H2 emulates enough SQL to pass tests but hides dialect drift (window functions, `JSONB`, `ON CONFLICT`, `SKIP LOCKED`, `GENERATED` columns).
- Container reuse: `.withReuse(true)` + `~/.testcontainers.properties` `testcontainers.reuse.enable=true`. Startup drops from ~3s to ~200ms after first run.
- Use `@Sql` sparingly — prefer builders that mirror the production creation path.
- Do NOT assert on generated ids; assert on business identity.
- Rollback per test (default) — but if you need visible-after-commit behavior, `@Transactional(propagation = NOT_SUPPORTED)` + manual cleanup.

## Anti-patterns to reject in review

- `@Transactional` on a `@RestController` method — wrong layer.
- `EntityManager` injected directly into services — go through a repository.
- Fetching a full entity to update one field (`entity.setStatus(...)` + save). Use `@Modifying @Query` for hot paths.
- `getOne` / `getReference` used without checking whether the caller actually needs a proxy vs a real load.
- Exceptions from persistence leaking as `DataIntegrityViolationException` into the web layer — translate to a domain exception in the service.
