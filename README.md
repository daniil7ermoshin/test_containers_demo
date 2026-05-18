# Testcontainers Demo: Why Unit Tests Are Not Enough

This project is a small Order service used to demonstrate how **Testcontainers-based component tests** catch failures that pure unit tests often miss.

## Goal

Show two things side by side:

- Unit tests are fast and useful for business logic validation.
- Container-backed tests are required to validate real runtime behavior across DB, Kafka, HTTP contracts, and configuration.

## Tech Stack

- Kotlin + Spring Boot
- PostgreSQL + Flyway
- Kafka
- WireMock
- Testcontainers

## Run Tests

Use this flag locally for Docker/Testcontainers compatibility:

```bash
./mvnw -Dapi.version=1.44 test
```

Useful subsets:

```bash
# Unit tests only
./mvnw -Dapi.version=1.44 -Dtest=OrderServiceUnitTest test

# Component tests only
./mvnw -Dapi.version=1.44 -Dtest=OrderComponentTest test

# Full verification
./mvnw -Dapi.version=1.44 clean verify
```

## Potential Failure Scenarios Best Caught by Testcontainers

These are examples you can add as future component tests. They are intentionally focused on issues that often slip through unit tests.

| Scenario | What Breaks | Why Unit Tests Miss It | Testcontainers Setup Hint |
|---|---|---|---|
| Invalid Flyway migration | App fails at startup or migration step | Unit tests don’t execute real migrations against a real DB | Run context startup against fresh Postgres container |
| Migration semantic mismatch | Schema migrates, but JPA queries fail at runtime | Mock repositories bypass SQL/schema reality | Apply migration + execute real repository path |
| Postgres version drift | SQL behavior changes after DB upgrade | Unit tests don’t validate DB-engine-specific behavior | Run matrix of Postgres images (`15`, `16`) |
| New DB constraint introduced | Inserts/updates start failing unexpectedly | Unit tests don’t hit real constraints/triggers | Persist real entity and assert DB exception mapping |
| Kafka bootstrap property typo/change | Producer cannot connect to broker | Mocked `KafkaTemplate` still “succeeds” | Override property in test and assert startup/send failure |
| Producer serializer changed | Consumers can’t parse event payload | Unit tests usually assert object-level send, not wire bytes | Consume raw bytes from Kafka and assert exact payload format |
| Topic name drift | Events published to wrong topic | Unit tests often hardcode/match old constant | Assert message appears in expected topic and not legacy topic |
| Kafka reliability config regression | Duplicate/lost messages under retries/acks changes | Unit tests don’t simulate broker semantics | Run real broker and assert delivery invariants |
| External API contract drift | Deserialization breaks (field names/types changed) | Mocked client bypasses JSON mapping layer | Use WireMock alternate payload versions |
| External API timeout path | Request hangs/fails incorrectly, wrong side effects | Unit tests don’t model socket/network timing | Add delayed WireMock response + assert no DB/Kafka side effects |
| Transaction boundary inconsistency | DB committed but Kafka publish failed (or reverse) | Unit tests don’t model multi-system consistency | Force publish failure in container-backed flow and assert outcome |
| Startup ordering/race issues | Flaky startup in CI/local | Unit tests skip service boot/dependency readiness | Full app startup with real container lifecycle |

## What This Repository Contains

- A minimal Order service (`POST /orders`) with PostgreSQL persistence and Kafka event publishing.
- Flyway-managed schema migration (`orders` table + DB-level quantity constraint).
- Unit tests for business logic in isolation.
- Component tests that run against real Postgres and Kafka containers, plus WireMock for external product-service behavior.
- Test utilities for Kafka assertions, including raw payload checks and no-event-over-time checks.

## Test Strategy in This Repo

- Unit tests are used for fast, deterministic checks of service logic and decision branches.
- Component tests are used for runtime concerns: migrations, serialization, HTTP contracts, and side effects across systems.
- The scenario table above is a backlog of additional integration risks you can cover as the demo evolves.
