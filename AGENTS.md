# AGENTS.md

Guidance for AI coding agents working on this repository. Read this before making changes.

## Project

Food delivery system — a team university project (3 authors, see `AUTHORS`). REST API backend for customers, couriers, and establishment admins: browse establishments and menus, place orders, track order status, deliver orders.

Implements the course technical specification; components required by the spec but not yet built are listed under [Planned per spec](#planned-per-spec) and must not be assumed to exist.

## Stack (current state)

- Java 25 (Gradle toolchain; SDKMAN `25.0.4-tem` installed locally), Spring Boot 4.2, Gradle wrapper
- Spring Web MVC + Spring Security (session-based form login with JSON success/failure handlers), bean validation
- Spring Data JPA (Hibernate) + PostgreSQL 16, Flyway migrations (`spring.flyway.locations=classpath:db/migrations`)
- Lombok + MapStruct 1.6.3 (mapper binding via `lombok-mapstruct-binding`)
- Testing: JUnit 5, Spring Boot Test, Testcontainers (`spring-boot-testcontainers`)
- `docker-compose.yml`: PostgreSQL only (for now)

## Commands

```bash
./gradlew build          # compile + all tests
./gradlew test           # tests only
./gradlew bootRun        # run app locally (requires PostgreSQL + .env)
docker compose up -d     # start infrastructure (currently: postgres)
lefthook install         # one-time: install git hooks (needs license-eye on PATH)
```

Local env: create `.env` in the repo root (loaded by Spring via `spring.config.import=optional:file:.env[.properties]` and by docker compose for substitution):

```
POSTGRES_URL=jdbc:postgresql://localhost:5432/food_delivery
POSTGRES_DB=food_delivery
POSTGRES_USER=...
POSTGRES_PASSWORD=...
```

App listens on `http://localhost:8080` by default.

## Architecture

Feature-first packages under `ru.fooddelivery`. Each feature module owns its `controller`, `dto`, `entity`, `repository`, `service` layers. `shared` holds cross-cutting code (`entity/BaseEntity`, `exception/ProblemTypes`, `exception/GlobalExceptionHandler`).

| Module     | Status      | Purpose                                        |
|------------|-------------|------------------------------------------------|
| `auth`     | implemented | users, roles, login/logout, security config    |
| `shared`   | implemented | BaseEntity, problem types, validation advice   |
| `user`     | planned     | customer profiles                              |
| `establishment` | planned | establishments, menu items                     |
| `order`    | planned     | orders, order items, status transitions        |
| `delivery` | planned     | courier assignment and delivery                |
| `admin`    | planned     | administrative operations                      |

Persistence conventions:

- All entities extend `shared/entity/BaseEntity` (identity `id`, `createdAt`, `updatedAt`).
- `spring.jpa.hibernate.ddl-auto=none` — Hibernate never touches the schema; Flyway owns it.
- Roles are DB rows (`roles` + `user_roles` join tables), not Java enums.

## Domain

Order lifecycle (enforced by a DB check constraint, mirrored in `order_status_history`):

```
CREATED → CONFIRMED → PREPARING → READY_FOR_PICKUP → ON_THE_WAY → DELIVERED
                                                    ↘ CANCELLED (from any pre-delivery state)
```

Actors: customer (creates orders), establishment admin (confirms, prepares), courier (picks up, delivers), system admin. Planned role names: `CUSTOMER`, `COURIER`, `ESTABLISHMENT_ADMIN`, `ADMIN` — seed them via a Flyway migration when the order module lands.

Key tables (V1 migration): `users`, `roles`, `user_roles`, `addresses`, `establishments`, `establishment_types`, `establishment_admins`, `menu_items`, `orders`, `order_items`, `order_status_history`. See `src/main/resources/db/migrations/V1__init_required_table.sql` for the authoritative schema.

## Hard conventions

Violating any of these breaks tooling or the course spec. An agent MUST:

1. **Add the Apache-2.0 license header to every new `.java` file.** `license-eye` checks staged files in the lefthook pre-commit hook and in CI; a missing header fails the commit. Exact template (matches `.licenserc.yaml`):

   ```java
   /*
    * Copyright 2026 The food-delivery Authors
    * SPDX-License-Identifier: Apache-2.0
    */
   ```

2. **Treat Flyway migrations as append-only.** Never edit or renumber an existing migration (V1 is applied everywhere). Schema changes go in a new file: `src/main/resources/db/migrations/V<n>__<description>.sql`.

3. **Follow the feature-package layout.** New code goes under `ru.fooddelivery.<feature>/{controller,dto,entity,repository,service}`; cross-cutting code in `shared`. Do not create a flat `service`/`controller` tree at the root package.

4. **Keep business logic out of controllers.** Controllers map HTTP ↔ DTOs and delegate to services. Validate request DTOs with `jakarta.validation` annotations; never trust raw input.

5. **Return errors as RFC 9457 `application/problem+json`.** Define stable type URNs in `shared/exception/ProblemTypes` under the canonical namespace `urn:food-delivery:*` (e.g. `urn:food-delivery:validation-failed`). Do not invent ad-hoc error bodies or new namespaces.

6. **Use conventional commits** (`feat:`, `fix:`, `chore:`, `refactor:`, `test:`, ...), matching existing history.

7. **Map entity ↔ DTO with MapStruct**, Lombok for boilerplate. Follow the existing `UserMapper` pattern.

8. **Log significant operations** via SLF4J (Lombok `@Slf4j`): order creation/status changes, auth failures, admin actions. No `System.out`.

9. **Keep secrets and connection settings out of code** — environment variables / `.env` only, referenced from `application.properties`.

## Testing

- **Layout and naming (pinned)**: tests mirror the `src/main` package structure under `src/test/java` (`ru.fooddelivery.<feature>...`). Plain unit tests use the `Test` suffix (e.g. `OrderServiceTest`); integration tests use the `IT` suffix (e.g. `OrderRepositoryIT`, `OrderApiIT`). Test methods are named `shouldX_whenY`. Every test file carries the Apache-2.0 header.
- **Discovery and tooling (pinned)**: the `test` task in `build.gradle.kts` includes `**/*Test.class` and `**/*IT.class` and passes the Mockito `-javaagent` (required on Java 25 for the inline mock maker) — do not remove either. `src/test/resources/junit-platform.properties` sets `spring.test.constructor.autowire.mode = all`, so `@RequiredArgsConstructor` injects `MockMvc`/`ObjectMapper`/repositories into test constructors.
- **Unit tests** (services, entities, mappers): pure JUnit + Mockito, no Spring context. Mock repositories and collaborators; use the real generated MapStruct impl (`new UserMapperImpl()`, wrapped in `@Spy` when constructor-injected via `@InjectMocks`).
- **Controller ITs**: `@WebMvcTest(<Controller>.class)` slice with `@MockitoBean` services — no DB. `@Import` the security filter chain config and the generated `UserMapperImpl`; send mutations with the `csrf()` post-processor; compare JSON bodies with `JsonCompareMode.STRICT`; assert problem+json `$.type` URNs from `ProblemTypes`.
- **Repository ITs**: extend the abstract `shared/test/BaseJpaTest` (`@DataJpaTest` + `@Import(TestcontainersConfig)` + `@AutoConfigureTestDatabase(replace = NONE)`); inject `TestEntityManager` and the repository. Flyway migrations run automatically on the container.
- **Full-flow ITs**: `@SpringBootTest` + `@AutoConfigureMockMvc` + `@Import(TestcontainersConfig.class)`. Do not mark them `@Transactional` (the DB is per-context) — isolate data with UUID-suffixed emails/values.
- **Testcontainers (pinned)**: one `@ServiceConnection` bean in `shared/config/TestcontainersConfig`; image defaults to `postgres:16`, overridable via the `TESTCONTAINERS_POSTGRES_IMAGE` env var (docker compose uses its own `POSTGRES_IMAGE` var, default `postgres:16`). No `@Container` needed.
- **CSRF cookie pitfall (pinned)**: the `csrf()` MockMvc post-processor reflectively replaces the shared `CsrfFilter`'s `tokenRepository` for the whole Spring context — after any `.with(csrf())` request, no `XSRF-TOKEN` cookie is ever issued again. Tests asserting cookie issuance must live in their own `@SpringBootTest` class with a distinct `properties = "..."` marker to force a fresh context (see `SecurityXsrfCookieIT`).
- Tests must assert real behavior (status codes, problem bodies, DB state), not just "method ran". Cover error paths: validation failures → 400 + problem JSON, auth failures → 401, not-found → 404, illegal status transitions → conflict.
- Spec requires ≥2 unit + ≥2 integration tests. Run everything with `./gradlew test`; CI runs the same.

## Planned per spec

Agreed structural decisions for components not yet built. Do not implement these silently ahead of schedule; when the task says to, follow these rules.

- **Kafka**: single-node Apache Kafka in KRaft mode (no ZooKeeper) as a compose service. Producer inside the Spring Boot app publishes on significant business operations (order created, status changed, order cancelled). Consumer also in the same app via `@KafkaListener`, with handling for malformed messages (log + dead-letter/skip, never crash the loop). Topics named `<domain>.<entity>.<event>` (e.g. `fooddelivery.order.status-changed`).
- **Event envelope** (pinned contract, JSON):

  ```json
  {
    "eventType": "ORDER_STATUS_CHANGED",
    "version": 1,
    "entityId": 123,
    "occurredAt": "2026-12-13T12:00:00Z",
    "payload": { }
  }
  ```

- **ClickHouse**: compose service; analytic tables fed from Kafka (consumer writes) and/or ETL. ≥3 analytic queries + one aggregated mart (e.g. orders per period, status distribution, establishment popularity).
- **ETL**: Airflow (Python DAGs) in `etl/` at the repo root, run as its own compose service. Extract from PostgreSQL/Kafka → transform/aggregate → load into ClickHouse. Single repo, two processes: the Spring Boot app and Airflow.
- **CI/CD**: GitHub Actions (extend `.github/workflows/`). Pipeline: checkout → set up JDK 25 → deps → start service containers → `./gradlew build` (tests) → docker image build. The existing license-check workflow stays.
- **Docker**: add `Dockerfile` for the app and compose services for kafka, clickhouse, airflow with healthchecks and named volumes.

### Spec requirement checklist

| Requirement | Status |
|---|---|
| REST API, CRUD, ≥5 methods, validation, error handling | in progress (auth only) |
| PostgreSQL: ≥3 related tables, FKs, constraints, indexes | done (V1, V2) |
| Migrations mechanism | done (Flyway) |
| Kafka producer/consumer/topic | planned |
| ClickHouse: table, ≥3 analytic queries, mart | planned |
| ETL in Airflow | planned |
| Docker Compose full stack | partial (postgres) |
| Tests: ≥2 unit + ≥2 integration | done (auth: 4 unit + 4 IT classes) |
| CI/CD pipeline | partial (license check) |
| README with run instructions | partial |
