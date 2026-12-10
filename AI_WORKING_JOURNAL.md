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

## Phase 2: Authentication and Authorization (Completed)
- Implemented BCrypt password hashing (`BCryptPasswordEncoder`), JJWT 0.12.6 token signing/validation (`JwtService`), `JwtAuthenticationFilter`, and stateless `SecurityConfig` with explicit 401/403 JSON responses.
- Created `AuthController` (`POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`) and `UserController` (`GET /api/users/me`, `GET /api/users/officers`).
- Security decision: Public `/api/auth/register` always creates `CUSTOMER` accounts to prevent privilege escalation; staff (`CLAIMS_OFFICER`, `MANAGER`) accounts are seeded or provisioned internally.
- Verified with `AuthControllerIntegrationTest` + `ClaimRepositorySchemaTest` (`2/2` passed).

---

## Phase 3: Claims CRUD and Lifecycle (Completed)
- Built `ClaimStateMachine` enforcing valid transitions across `SUBMITTED → ASSIGNED → UNDER_REVIEW ↔ MORE_INFO_REQUIRED → APPROVED → SETTLED` and `REJECTED`.
- Implemented `ClaimService`, `ClaimSpecification`, `ClaimHistoryService`, `DocumentStorageService` (with path-traversal guards & content-type whitelisting), and `ClaimController` (`POST /api/claims`, `GET /api/claims`, `GET /api/claims/my-claims`, `GET /api/claims/{id}`, `POST /api/claims/{id}/documents`, `GET /api/claims/{id}/documents/{docId}`, `POST /api/claims/{id}/respond`).
- Enforced customer ownership checks so customers can only view/download their own claims and documents.
- Verified with `ClaimStateMachineTest` and `ClaimControllerIntegrationTest` (`5/5` total tests passing).

---

## Phase 4: Officer Assignment, Assessment, and Settlement (Completed)
- Built `ClaimAssignmentService`/`Controller` (`POST /api/claims/{id}/assign`) supporting officer self-pickup and manager-directed assignment/reassignment while deactivating prior assignments.
- Built `ClaimAssessmentService`/`Controller` (`PUT /api/claims/{id}/review`, `POST /api/claims/{id}/request-information`, `PUT /api/claims/{id}/decision`) enforcing assigned-officer authorization, `BigDecimal` payout validation, and state transitions.
- Built `ClaimSettlementService`/`Controller` (`POST /api/claims/{id}/settlement`) preventing duplicate settlements and enforcing `settlementAmount <= approvedAmount`.
- Verified full end-to-end claim lifecycle (`SUBMITTED → ASSIGNED → UNDER_REVIEW → MORE_INFO_REQUIRED → UNDER_REVIEW → APPROVED → SETTLED`) via `ClaimWorkflowIntegrationTest` (`6/6` total tests passing).

---

## Phase 5: Kafka Integration & Transactional Outbox (Completed)
- Implemented 6 sealed Java 21 domain events (`ClaimSubmitted`, `ClaimAssigned`, `AdditionalInformationRequested`, `ClaimApproved`, `ClaimRejected`, `ClaimSettled`) serialized polymorphically via Jackson on `chubb.claims.events`.
- Implemented `OutboxPublisherService` + `OutboxClaimLifecycleEventPublisher` with atomic `outbox_events` persistence in the caller transaction, immediate `afterCommit()` relay, and scheduled fallback polling.
- **Debugging & Override Note**: Caught a subtle Spring transaction bug where `TransactionSynchronization.afterCommit()` executed `outboxRepository.save()` without an active fresh transaction, leaving `outbox_events.status` as `PENDING` despite successful Kafka delivery. Fixed by wrapping outbox dispatch in `TransactionTemplate` with `PROPAGATION_REQUIRES_NEW`.
- Implemented `ClaimEventConsumer` + `NotificationProcessingService` with `eventId` deduplication and DB unique constraint guard (`notifications.event_id`), plus `NotificationController` (`GET /api/notifications`, `GET /api/notifications/unread-count`, `PUT /api/notifications/{id}/read`).
- Verified with `KafkaOutboxIntegrationTest` against `@EmbeddedKafka` (`7/7` total tests passing).

---

## Phase 6: Dashboard APIs & Data Seeding (Completed)
- Built `DashboardService` & `DashboardController` (`GET /api/dashboard/summary`, `GET /api/dashboard/workload`, `GET /api/dashboard/liability`) returning live database aggregations tailored to `CUSTOMER`, `CLAIMS_OFFICER`, and `MANAGER` roles.
- Ensured multi-currency APAC liability exposure (`SG/SGD`, `HK/HKD`, `AU/AUD`, `JP/JPY`, `TH/THB`, `MY/MYR`) is itemized per market & currency rather than blindly summing across currencies without FX rates.
- Added `DataInitializer` seeding 5 demo users and 7 realistic claims across all 6 APAC markets for `dev` and `docker` profiles (disabled in `test` profile).
- Verified with `DashboardControllerIntegrationTest` and Mockito `DashboardServiceTest` (`10/10` total tests passing).

---

## Phase 7: Angular Frontend (Completed)
- Built Angular 19 + Angular Material SPA (`frontend/`) with lazy-loaded standalone feature routes for `LoginComponent`, `CustomerDashboardComponent`, `SubmitClaimComponent`, `ClaimTrackingComponent`, `OfficerDashboardComponent`, `ClaimReviewComponent`, and `ManagerDashboardComponent`.
- Implemented functional `jwtInterceptor` (attaches JWT Bearer token and handles 401 expiry), `authGuard`, `roleGuard`, Reactive Forms, and RxJS notification polling.
- Built reusable components: `NavbarComponent`, `StatusBadgeComponent`, `MetricCardComponent`, `ClaimTimelineComponent`, `DocumentUploadComponent` (with authenticated blob download).
- Verified clean production bundle compilation (`npm run build` — 0 errors, lazy-loaded chunks generated).

---

## Phase 8: Docker Compose, End-to-End Verification & Documentation (Completed)
- Created `backend/Dockerfile`, `frontend/Dockerfile`, `frontend/nginx.conf`, and `docker-compose.yml` (PostgreSQL 16, Apache Kafka 3.8 KRaft, Spring Boot Backend, Nginx Angular Frontend).
- Generated `README.md`, `ARCHITECTURE.md`, `API_DOCUMENTATION.md`, and `DATABASE_DESIGN.md`.
- Executed full `mvn clean test package` (`10/10` unit & integration tests passing with `@EmbeddedKafka` and H2 PostgreSQL mode; production JAR packaged cleanly).
- Executed live HTTP smoke test against packaged JAR (`dev` profile): verified `HEALTH: UP`, Manager JWT login (`Priya Menon`), live dashboard summary (`totalClaims=7`, `outstanding=5`), and claims listing (`CLAIMS COUNT: 7`).
