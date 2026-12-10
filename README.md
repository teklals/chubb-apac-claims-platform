# Chubb APAC Insurance Claims Management Platform

A full-stack **Modular Monolith** Insurance Claims Management Platform supporting **Motor** and **Property** claims across **6 APAC markets** (`SG`, `HK`, `AU`, `JP`, `TH`, `MY`), built with **Java 21 / Spring Boot 3.4.5**, **PostgreSQL**, **Apache Kafka**, and **Angular 19 + Angular Material**.

---

## Key Features

- **3 Role-Based Experiences in One Angular Application**:
  - **Customer (`CUSTOMER`)**: Register/login, submit Motor & Property claims, track lifecycle timeline, upload supporting documents, respond to information requests, view decisions & settlements.
  - **Claims Officer (`CLAIMS_OFFICER`)**: View incoming unassigned queue, pick up / reassign claims, start formal review, request additional information, approve (with `BigDecimal` payout) or reject claims, process financial settlements, and monitor team workload.
  - **Manager (`MANAGER`)**: Executive oversight across all 6 APAC markets — total outstanding claims, claims by status, per-market/per-currency liability exposure, team workload, average processing time, and regional claims explorer.
- **Strict Claim Lifecycle State Machine**:
  `SUBMITTED → ASSIGNED → UNDER_REVIEW ↔ MORE_INFO_REQUIRED → APPROVED → SETTLED` (or `REJECTED`) with optimistic locking (`@Version`) and complete `ClaimHistory` audit trail.
- **Reliable Event-Driven Notifications**:
  6 typed Kafka events (`ClaimSubmitted`, `ClaimAssigned`, `AdditionalInformationRequested`, `ClaimApproved`, `ClaimRejected`, `ClaimSettled`) published via the **Transactional Outbox Pattern** and consumed idempotently by the Notification module.

---

## Technology Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.4.5, Spring Data JPA, Spring Security (JWT + BCrypt), Spring Kafka, Springdoc OpenAPI |
| Database | PostgreSQL 16 (Docker/Prod), H2 PostgreSQL compatibility mode (Local Dev & Tests) |
| Messaging | Apache Kafka 3.8 (KRaft mode), Transactional Outbox (`outbox_events`) |
| Frontend | Angular 19, TypeScript, Angular Material, RxJS, Reactive Forms, Lazy-Loaded Routes |
| Testing | JUnit 5, Mockito, Spring MockMvc, `@EmbeddedKafka` |
| Packaging | Maven, Docker Compose, Nginx |

---

## Running Locally

### Option 1: Docker Compose (Full Stack: PostgreSQL + Kafka + Backend + Frontend)
```bash
docker compose up --build
```
- **Angular Frontend**: http://localhost:4200
- **Backend REST API**: http://localhost:8080
- **Swagger / OpenAPI UI**: http://localhost:8080/swagger-ui.html

### Option 2: Local Development (No Docker Required)
1. **Start Backend** (uses `dev` profile with file-backed H2 in PostgreSQL compatibility mode & automatic demo data seeding):
   ```bash
   cd backend
   mvn spring-boot:run -Dspring-boot.run.profiles=dev
   ```
   *(If you have local PostgreSQL & Kafka running on default ports, omit `-Dspring-boot.run.profiles=dev`.)*

2. **Start Angular Frontend** (with `proxy.conf.json` forwarding `/api` to `http://localhost:8080`):
   ```bash
   cd frontend
   npm install
   npm start
   ```
   Open http://localhost:4200

---

## Seeded Demo Accounts

All seeded demo users share the password: **`Password123!`**

| Role | Email | Market |
|---|---|---|
| `CUSTOMER` | `customer@chubb-demo.com` | Singapore (`SG`) |
| `CUSTOMER` | `kenji.sato@chubb-demo.com` | Japan (`JP`) |
| `CLAIMS_OFFICER` | `officer@chubb-demo.com` | Singapore (`SG`) |
| `CLAIMS_OFFICER` | `chloe.chen@chubb-demo.com` | Australia (`AU`) |
| `MANAGER` | `manager@chubb-demo.com` | Singapore (`SG`) |

---

## Running Tests

### Backend Tests (JUnit 5 + Mockito + Integration Tests with `@EmbeddedKafka`)
```bash
cd backend
mvn test
```

### Frontend Production Build
```bash
cd frontend
npm run build
```

---

## Additional Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md) — Modular monolith structure, REST vs Kafka rationale, Transactional Outbox design, and trade-offs
- [API_DOCUMENTATION.md](API_DOCUMENTATION.md) — Complete REST endpoint contracts, payloads, and role permissions
- [DATABASE_DESIGN.md](DATABASE_DESIGN.md) — Entity-relationship model, indexes, monetary precision, and APAC markets
- [AI_WORKING_JOURNAL.md](AI_WORKING_JOURNAL.md) — Running log of AI collaboration, challenges, overrides, and verification
