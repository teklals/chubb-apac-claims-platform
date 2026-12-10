# REST API Documentation

Interactive Swagger UI is available when the backend is running at:
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

All responses follow the standard envelope:
```json
{
  "success": true,
  "message": "...",
  "data": {},
  "timestamp": "2026-12-10T07:00:00Z"
}
```
Error responses return `"success": false` with HTTP status codes `400` (Validation/Business error), `401` (Unauthorized), `403` (Forbidden), `404` (Not Found), `409` (Invalid State Transition), or `413` (File Too Large).

---

## 1. Authentication & Users

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a new `CUSTOMER` account across APAC markets (`SG`, `HK`, `AU`, `JP`, `TH`, `MY`) |
| `POST` | `/api/auth/login` | Public | Authenticate with email & password; returns JWT Bearer token & user profile |
| `GET` | `/api/auth/me` | Authenticated | Return current authenticated user profile |
| `GET` | `/api/users/me` | Authenticated | Return current user profile |
| `GET` | `/api/users/officers` | `CLAIMS_OFFICER`, `MANAGER` | List active claims officers (optional `?marketCode=SG`) |

---

## 2. Claims Management

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/claims` | `CUSTOMER` | Submit a `MOTOR` or `PROPERTY` claim (auto-derives currency from `marketCode`) |
| `GET` | `/api/claims` | Authenticated | Paginated, sorted, filtered list (`status`, `marketCode`, `claimType`, `assignedToMe`, `unassignedOnly`, `search`, `page`, `size`, `sortBy`, `sortDir`). Customers see only their own claims. |
| `GET` | `/api/claims/my-claims` | Authenticated | Customer's submitted claims or Officer's assigned claims |
| `GET` | `/api/claims/{id}` | Authenticated | Full claim detail including documents, audit history, decisions, and settlement |
| `POST` | `/api/claims/{id}/documents` | Authenticated | Multipart upload (`file`, optional `description`). Moves `MORE_INFO_REQUIRED` → `UNDER_REVIEW` when uploaded by claimant. |
| `GET` | `/api/claims/{id}/documents/{docId}` | Authenticated | Secure file download (ownership/role verified) |
| `POST` | `/api/claims/{id}/respond` | `CUSTOMER` | Text response to `MORE_INFO_REQUIRED`, moving claim back to `UNDER_REVIEW` |

---

## 3. Claim Assignment, Assessment & Settlement

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/claims/{id}/assign` | `CLAIMS_OFFICER`, `MANAGER` | Assign claim to `officerId` (or self-pickup if `officerId` omitted by an officer). Transitions `SUBMITTED → ASSIGNED` or reassigns `ASSIGNED`. |
| `PUT` | `/api/claims/{id}/review` | `CLAIMS_OFFICER` | Assigned officer begins formal review (`ASSIGNED → UNDER_REVIEW`) |
| `POST` | `/api/claims/{id}/request-information` | `CLAIMS_OFFICER` | Assigned officer requests extra info (`UNDER_REVIEW → MORE_INFO_REQUIRED`) |
| `PUT` | `/api/claims/{id}/decision` | `CLAIMS_OFFICER` | Assigned officer records `APPROVED` (requires `approvedAmount > 0`) or `REJECTED` (`UNDER_REVIEW → APPROVED/REJECTED`) |
| `POST` | `/api/claims/{id}/settlement` | `CLAIMS_OFFICER` | Process payout for `APPROVED` claim (`APPROVED → SETTLED`) |

### Example Decision Payload
```json
{
  "decision": "APPROVED",
  "approvedAmount": 11250.00,
  "remarks": "Verified repair quote and policy coverage"
}
```

### Example Settlement Payload
```json
{
  "settlementAmount": 11250.00,
  "paymentMethod": "BANK_TRANSFER",
  "paymentReference": "PAY-AU-2026-0091",
  "notes": "Disbursed via EFT"
}
```

---

## 4. Dashboards & Notifications

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/dashboard/summary` | Authenticated | Role-specific KPI summary (`CUSTOMER`, `CLAIMS_OFFICER`, or `MANAGER`) |
| `GET` | `/api/dashboard/workload` | `CLAIMS_OFFICER`, `MANAGER` | Per-officer counts (`assignedCount`, `underReviewCount`, `moreInfoCount`, `completedCount`, `activeWorkloadCount`) |
| `GET` | `/api/dashboard/liability` | `MANAGER` | Outstanding liability exposure broken down by APAC market/currency, claim type, and status |
| `GET` | `/api/notifications` | Authenticated | Paginated notifications populated by the Kafka consumer |
| `GET` | `/api/notifications/unread-count` | Authenticated | Count of unread notifications |
| `PUT` | `/api/notifications/{id}/read` | Authenticated | Mark notification as read |
