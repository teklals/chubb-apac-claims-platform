# Architecture & Design Decisions

## 1. Architectural Style: Modular Monolith

The backend (`com.chubb.apac.claims`) is structured as a **Modular Monolith** rather than microservices. Each business capability lives in an isolated module following `Controller → Service → Repository` layering:

| Module | Package | Responsibility |
|---|---|---|
| Authentication | `auth` | JWT issuance/validation, BCrypt hashing, `SecurityFilterChain`, `/api/auth/*` |
| User Management | `user` | User profiles, role model (`CUSTOMER`, `CLAIMS_OFFICER`, `MANAGER`), officer directory |
| Claims Management | `claim` | Claim intake, dynamic filtering (`ClaimSpecification`), `ClaimStateMachine`, secure document storage, `ClaimHistory` |
| Claim Assignment | `assignment` | Self-pickup and manager-assigned officer allocation with assignment history |
| Claim Assessment | `assessment` | Formal review start, additional info requests, approve/reject decisions |
| Claim Settlement | `settlement` | Payout disbursement, payment references, duplicate-settlement prevention |
| Dashboard & Reporting | `dashboard` | Role-aware KPIs, team workload aggregation, per-market APAC liability exposure |
| Notification & Kafka | `notification` | Sealed domain events, Transactional Outbox (`OutboxPublisherService`), Kafka consumer, idempotent notifications |
| Common | `common` | `ApacMarket` enum, `ApiResponse`, `PagedResponse`, `GlobalExceptionHandler`, `ClaimLifecycleEventPort` |

### Why Modular Monolith?
1. **ACID Consistency**: Claim mutations, `ClaimHistory` audit entries, `ClaimDecision`/`ClaimSettlement` records, and `OutboxEvent` rows commit atomically in one database transaction.
2. **Low Operational Overhead**: Single deployable JAR with PostgreSQL + Kafka avoids premature distributed-system complexity (distributed sagas, service discovery, cross-service auth) while keeping strict package boundaries for future extraction (e.g., extracting `notification` into a standalone worker).

---

## 2. Synchronous REST vs Asynchronous Kafka

| Operation | Channel | Rationale |
|---|---|---|
| Login, Registration, Claim Submission | **REST/HTTP** | User requires immediate validation feedback, generated `claimNumber`, and JWT |
| Assign, Start Review, Request Info, Decision, Settlement | **REST/HTTP** | Synchronous optimistic-locking (`@Version`) state-machine checks (`409 Conflict` on invalid transitions) |
| Dashboard KPIs, Workload, Liability | **REST/HTTP** | Live read queries with pagination/filtering |
| Customer & Officer Notifications (`ClaimSubmitted`, `ClaimAssigned`, `AdditionalInformationRequested`, `ClaimApproved`, `ClaimRejected`, `ClaimSettled`) | **Apache Kafka** | Decouples core claim transactions from notification delivery (email/SMS/in-app) so broker latency never fails a claim state change |

---

## 3. Reliable Event Delivery: Transactional Outbox Pattern

Publishing directly to Kafka inside a `@Transactional` service method introduces a dual-write problem: the database commit might succeed while Kafka fails (lost event), or Kafka succeeds while the DB rolls back (phantom event).

### Implementation in This Platform
1. **Atomic Write**: `ClaimService`, `ClaimAssignmentService`, `ClaimAssessmentService`, and `ClaimSettlementService` invoke `ClaimLifecycleEventPort` (`OutboxClaimLifecycleEventPublisher`). Inside the caller's active database transaction (`Propagation.MANDATORY`), `OutboxPublisherService.enqueue()` serializes the sealed `ClaimDomainEvent` and persists an `outbox_events` row with `status = PENDING`.
2. **Immediate Post-Commit Relay**: A `TransactionSynchronization.afterCommit()` hook triggers `dispatchById(outboxId)` inside a fresh `TransactionTemplate` (`PROPAGATION_REQUIRES_NEW`), sending the event to Kafka topic `chubb.claims.events` (partitioned by `claimId` to preserve per-claim ordering) and marking the row `PUBLISHED`.
3. **Scheduled Recovery Relay**: `OutboxRelayScheduler` (`@Scheduled(fixedDelayString = "${app.outbox.relay-interval-ms:5000}")`) polls any `PENDING` rows (up to 5 retries before `FAILED`) so temporary Kafka unavailability self-heals after broker recovery.
4. **Future Evolution**: For high throughput, the polling relay can be replaced with Debezium CDC reading PostgreSQL's WAL (`outbox_events` table) without changing domain services.

### Safe Duplicate Event Consumption (Idempotent Consumer)
Because at-least-once delivery can deliver duplicates:
- Every event carries a deterministic `eventId` (UUID) generated once at domain mutation time.
- `NotificationProcessingService.processEvent()` checks `notificationRepository.existsByEventId(eventId)` before inserting.
- The `notifications` table enforces a unique index `idx_notifications_event_id` on `event_id`, catching `DataIntegrityViolationException` under concurrent consumer races.

---

## 4. Security Architecture

- **Stateless JWT**: HMAC-SHA (`JJWT 0.12.6`) signed tokens containing `sub` (email), `userId`, `role`, and `marketCode`.
- **Password Hashing**: `BCryptPasswordEncoder` for all stored credentials.
- **Role-Based Access Control (RBAC)**: Method-level `@PreAuthorize` combined with service-layer ownership checks (e.g., `CUSTOMER` can only view their own claims/documents; only the assigned `CLAIMS_OFFICER` can assess a claim).
- **Document Storage Security**: Uploaded filenames are sanitized, validated against an explicit MIME-type allowlist, and verified against normalized `Path.startsWith(rootLocation)` to prevent path traversal. Downloads require JWT authentication and claim ownership/staff verification.

---

## 5. Single Angular Application Architecture

One Angular 19 + Angular Material SPA serves all 3 roles:
- **Lazy Loading**: Every feature component is lazy-loaded via `loadComponent` in `app.routes.ts`.
- **Guards & Interceptors**: Functional `authGuard`, `roleGuard(['...'])`, and `jwtInterceptor` enforce access and attach Bearer tokens automatically.
- **Reusable Components**: `NavbarComponent` (role-aware menu + Kafka notification bell), `StatusBadgeComponent`, `MetricCardComponent`, `ClaimTimelineComponent`, and `DocumentUploadComponent`.

---

## 6. Trade-Offs & What We Would Add Next

1. **Multi-Currency FX Normalization**: Currently `DashboardService` reports `outstandingExposure` itemized per APAC market & currency (`SGD`, `HKD`, `AUD`, `JPY`, `THB`, `MYR`) rather than summing different currencies without an FX rate service. With more time, we would integrate daily FX spot rates to show both local-currency exposure and USD/SGD consolidated executive totals.
2. **Object Storage (S3 / Azure Blob)**: Documents currently store on local/Docker volume (`/app/uploads`); `DocumentStorageService` can be swapped to an S3/Blob adapter without changing controllers or metadata entities.
3. **Database Migrations (Flyway / Liquibase)**: Hibernate `ddl-auto: update` was used for sprint velocity; production deployment should lock schema evolution with Flyway SQL migrations.
4. **Dead-Letter Topic (DLQ)**: Add a Kafka `DeadLetterPublishingRecoverer` for malformed consumer payloads after retry exhaustion.
