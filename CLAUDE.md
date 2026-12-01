# Vehicle Management

Learning project: Spring Boot 4 / Java 25 REST API for vehicles and weekly payments. Study roadmap: `STUDY_PLAN.md`.

## Commands
- `docker compose up -d`: dev Postgres on localhost:**5433** (db/user/pass: `vehicles`)
- `./mvnw verify`: full build and tests (Testcontainers needs Docker running)
- `./mvnw spring-boot:run`: run the app on :8080

## Rules
- Money: `BigDecimal` only (DB `NUMERIC(12,2)`), never `double`. Dates: `java.time`.
- Schema changes only via new Liquibase changesets in `src/main/resources/db/changelog/changes/`; never edit an applied one. `ddl-auto=validate`.
- Package-by-feature under `com.example.vehicles` (`vehicle/`, `payment/`). Constructor injection only.
- Tests: JUnit 5 + AssertJ; integration tests use Testcontainers (`TestcontainersConfiguration`).

## Working with the user
They are learning: explain the why, keep steps interactive, give IntelliJ tips, and let them write code where practical.
