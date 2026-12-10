# Database Design

The platform uses **PostgreSQL 16** (with H2 PostgreSQL compatibility mode for local `dev` and `test` profiles). All monetary columns use `NUMERIC(19, 4)` (`BigDecimal` in Java) to avoid floating-point rounding issues across currencies including high-denomination `JPY` and decimal `SGD`/`AUD`/`HKD`/`THB`/`MYR`.

---

## 1. Entity-Relationship Overview

```mermaid
erDiagram
    USERS ||--o{ CLAIMS : "submits (customer_id)"
    USERS ||--o{ CLAIMS : "reviews (assigned_officer_id)"
    CLAIMS ||--o{ CLAIM_DOCUMENTS : has
    CLAIMS ||--o{ CLAIM_ASSIGNMENTS : tracks
    CLAIMS ||--o{ CLAIM_HISTORY : audits
    CLAIMS ||--o{ CLAIM_DECISIONS : records
    CLAIMS ||--o| CLAIM_SETTLEMENTS : settles
    USERS ||--o{ NOTIFICATIONS : receives
    CLAIMS ||--o{ OUTBOX_EVENTS : emits
```

---

## 2. Supported APAC Markets

| `market_code` | Country | `currency` |
|---|---|---|
| `SG` | Singapore | `SGD` |
| `HK` | Hong Kong | `HKD` |
| `AU` | Australia | `AUD` |
| `JP` | Japan | `JPY` |
| `TH` | Thailand | `THB` |
| `MY` | Malaysia | `MYR` |

---

## 3. Tables & Indexes

### `users`
- Primary key: `id` (`UUID`)
- Columns: `email` (unique), `password_hash`, `full_name`, `role` (`CUSTOMER`, `CLAIMS_OFFICER`, `MANAGER`), `market_code`, `phone`, `active`, `created_at`, `updated_at`
- Indexes: `idx_users_email` (unique on `email`), `idx_users_role_market` (`role, market_code`)

### `claims`
- Primary key: `id` (`UUID`)
- Columns: `claim_number` (unique), `policy_number`, `customer_id` (FK → `users`), `assigned_officer_id` (FK → `users`), `claim_type` (`MOTOR`, `PROPERTY`), `status`, `market_code`, `currency`, `incident_date`, `incident_location`, `description`, `vehicle_registration`, `property_address`, `estimated_amount` (`NUMERIC(19,4)`), `approved_amount` (`NUMERIC(19,4)`), `settled_amount` (`NUMERIC(19,4)`), `info_request_message`, `version` (optimistic locking), `created_at`, `updated_at`, `closed_at`
- Indexes: `idx_claims_number` (unique), `idx_claims_customer`, `idx_claims_officer`, `idx_claims_status_market` (`status, market_code`), `idx_claims_created_at`

### `claim_documents`
- Primary key: `id` (`UUID`)
- Columns: `claim_id` (FK → `claims`), `uploaded_by_id` (FK → `users`), `file_name`, `content_type`, `file_size`, `storage_path`, `description`, `uploaded_at`
- Indexes: `idx_claim_docs_claim` (`claim_id`)

### `claim_assignments`
- Primary key: `id` (`UUID`)
- Columns: `claim_id` (FK → `claims`), `officer_id` (FK → `users`), `assigned_by_id` (FK → `users`), `notes`, `active`, `assigned_at`
- Indexes: `idx_assignments_claim_active` (`claim_id, active`), `idx_assignments_officer_active` (`officer_id, active`)

### `claim_history`
- Primary key: `id` (`UUID`)
- Columns: `claim_id` (FK → `claims`), `changed_by_id` (FK → `users`), `previous_status`, `new_status`, `action`, `remarks`, `changed_at`
- Indexes: `idx_claim_history_claim_time` (`claim_id, changed_at`)

### `claim_decisions`
- Primary key: `id` (`UUID`)
- Columns: `claim_id` (FK → `claims`), `officer_id` (FK → `users`), `decision_type` (`APPROVED`, `REJECTED`, `MORE_INFO_REQUIRED`), `approved_amount` (`NUMERIC(19,4)`), `remarks`, `decided_at`
- Indexes: `idx_decisions_claim`, `idx_decisions_officer`

### `claim_settlements`
- Primary key: `id` (`UUID`)
- Columns: `claim_id` (unique FK → `claims`), `settled_by_id` (FK → `users`), `settlement_amount` (`NUMERIC(19,4)`), `currency`, `payment_reference` (unique), `payment_method`, `notes`, `settled_at`
- Indexes: `idx_settlement_claim` (unique), `idx_settlement_reference` (unique)

### `notifications`
- Primary key: `id` (`UUID`)
- Columns: `event_id` (unique), `event_type`, `recipient_id` (FK → `users`), `claim_id`, `claim_number`, `title`, `message`, `channel`, `is_read`, `created_at`
- Indexes: `idx_notifications_recipient_read` (`recipient_id, is_read`), `idx_notifications_event_id` (unique on `event_id` for idempotent Kafka deduplication)

### `outbox_events`
- Primary key: `id` (`UUID`)
- Columns: `event_id` (unique), `aggregate_type`, `aggregate_id`, `event_type`, `topic`, `payload` (`TEXT`), `status` (`PENDING`, `PUBLISHED`, `FAILED`), `retry_count`, `created_at`, `published_at`
- Indexes: `idx_outbox_status_created` (`status, created_at`)
