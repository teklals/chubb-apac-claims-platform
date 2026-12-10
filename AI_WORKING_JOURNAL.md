# AI Working Journal — Chubb APAC Insurance Claims Management Platform

> Running log of architecture prompts, decisions, challenges, overrides, and verification results across all development phases.

---

## Phase 0: Workspace Inspection & Architecture Planning

### Environment & Tooling Discovery
- Verified Java 21 (`OpenJDK 21.0.12.1 LTS`), Node `v24.20.0`, npm `11.19.0`, Git, and Maven 3.9.16 (via `~/.m2/wrapper/dists`).
- Docker CLI is not installed in the local shell environment, so in addition to a complete `docker-compose.yml` (PostgreSQL 16 + Apache Kafka KRaft + Backend + Angular Nginx), we designed a `dev` Spring profile using H2 in PostgreSQL compatibility mode and configurable Kafka support, plus a `test` profile using `@EmbeddedKafka` and H2 PostgreSQL mode so all builds and tests run reliably locally.

### Key Architecture Decisions (Challenged & Confirmed)
1. **Modular Monolith vs Microservices**:
   - **Decision**: Modular Monolith with strict package boundaries (`auth`, `user`, `claim`, `assignment`, `assessment`, `settlement`, `dashboard`, `notification`, `common`) and repository/service isolation.
   - **Reasoning**: Under a sprint assessment constraint, microservices add distributed transaction, service discovery, and deployment overhead without immediate benefit. A modular monolith enforces domain boundaries while allowing ACID transactions across claim state + outbox writes, and permits clean extraction later (e.g., extracting `notification` or `dashboard`).
2. **REST vs Kafka Split**:
   - **Decision**: Synchronous REST/HTTP for user-facing commands and queries (immediate feedback, validation, optimistic state transitions). Asynchronous Apache Kafka for domain events (`ClaimSubmitted`, `ClaimAssigned`, `AdditionalInformationRequested`, `ClaimApproved`, `ClaimRejected`, `ClaimSettled`) consumed by the Notification module.
   - **Override**: Added a Transactional Outbox table (`outbox_events`) + idempotent consumer (`notifications.event_id` unique constraint) rather than naive `kafkaTemplate.send()` inside service methods, preventing dual-write inconsistency between DB commits and Kafka publishing.
3. **Single Angular Application for All Roles**:
   - **Decision**: Role-aware shell with lazy-loaded feature routes protected by `authGuard` and `roleGuard`, plus an HTTP JWT interceptor.

---

## Phase 1: Project Setup and Database (Completed)
- Created Spring Boot 3.4.5 + Java 21 Maven project (`backend/pom.xml`) with JPA, Security, Validation, Kafka, Actuator, JJWT, Springdoc OpenAPI, PostgreSQL, and H2.
- Modeled 9 core JPA entities across domain modules: `User`, `Claim`, `ClaimDocument`, `ClaimHistory`, `ClaimAssignment`, `ClaimDecision`, `ClaimSettlement`, `Notification`, `OutboxEvent`.
- Enforced `BigDecimal(19, 4)` for all monetary fields (`estimatedAmount`, `approvedAmount`, `settledAmount`) and `marketCode` + `currency` across 6 APAC markets (`SG`, `HK`, `AU`, `JP`, `TH`, `MY`).
- Added optimistic locking (`@Version`) on `Claim` to prevent concurrent double-assignment or double-settlement.
- Verified schema generation and `ClaimRepositorySchemaTest` (`1/1` passed on H2 PostgreSQL mode).

---

## Phase 2: Authentication and Authorization (In Progress)
- Implementing BCrypt password hashing, JJWT token generation/validation, stateless `SecurityFilterChain` with `@EnableMethodSecurity`, and `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`, and `GET /api/users/officers`.
