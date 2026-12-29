# Developer walkthrough

## Login aur tenant isolation

Platform admin pehle bank create karta hai. Bank ke saath ek admin aur TREASURY system account banta hai. JWT se user aur bank identify hote hain. SecurityConfig har request par current status, token revision aur DB permissions check karta hai. Header X-Tenant-Id bank switch nahi kar sakta. TenantContext finally block mein clear hota hai. Background jobs explicitly tenant ID pass karte hain. Hibernate history queries use @TenantId. Composite foreign keys protect tenant relationships on JPA writes.

Access tokens expire in 900 seconds. POST auth/refresh with a JSON refreshToken within seven days to rotate. POST auth/logout revokes all sessions for the signed-in user. Five wrong attempts lock the user for 15 minutes. Password changes require oldPassword and newPassword.

## Payment trace

1. POST /api/v1/payments accepts the sample JSON from the collection. Supply a new Idempotency-Key per action and reuse it only on retries.
2. PaymentService locks the bank and accounts. The bank lock makes simultaneous duplicate submissions wait. A different payload with the same key returns PF1004. A replay returns the initial outcome. Query GET /transactions for current status.
3. Administrators can configure rules through POST /rules or PUT /rules/{id}. No rules are seeded. Example below.
4. REVIEW holds the request without reserving funds. A different CHECKER or BANK_ADMIN can POST /payments/{id}/approve or /reject. Approval checks available funds and current rejection rules again.
5. LedgerService posts equal DEBIT and CREDIT lines. Oracle triggers reject changes to existing journal entries and lines. Correct a posted payment by a compensating refund through POST /payments/{id}/refunds with amount and a fresh key. Full refunds use the remaining amount.
6. Successful balance changes, transaction, journal, idempotency key and outbox commit together. Failed balance and rule decisions are recorded before returning PF1001 or PF1010. Validation failures before processing do not create a transaction.

```json
{"ruleName":"High value","field":"AMOUNT","operator":"GREATER_THAN","value":"50000","action":"REVIEW","priority":1,"active":true}
```

| Field | Example comparison | Action |
| --- | --- | --- |
| AMOUNT | GREATER_THAN 200000 | REJECT |
| COUNT_1M | GREATER_THAN 5 | REVIEW |
| DAILY_TOTAL | GREATER_THAN 500000 | REJECT |
| BLOCKED_MERCHANT | EQUALS 1 | REJECT |
| MIDNIGHT_AMOUNT | GREATER_THAN 25000 | ALERT |

COUNT_1M counts attempts including this request. DAILY_TOTAL counts gross posted source payments plus the request. Midnight is the first local hour. Blocked merchants are always rejected. Other operators include LESS_THAN and GREATER_OR_EQUAL. The strongest matching decision wins. View /rules/executions and /alerts. An INVESTIGATOR can open /alerts/{id}/cases, POST comments and evidence references to /cases/{id}/notes and POST /cases/{id}/close.

## Settlement and reconciliation

The scheduler polls local clock boundaries each minute. At local midnight it runs the previous day and checks again hourly for recovery. Each batch includes any earlier unsettled items. Settlement uses posting time, groups by merchant, charges 2% of gross rounded half up, and deducts refunds. Later refunds reduce the next net, which may be negative. Only the report is created. GET /settlements/{id} lists the items. POST /settlements?day=YYYY-MM-DD can restart a failed closed day.

POST /reconciliation?day=YYYY-MM-DD with Content-Type text/csv. Use the transaction creation date in the bank timezone. Replace the sample IDs with actual payment IDs. Supply a full snapshot, including current refund statuses. The simple CSV parser expects three unquoted columns, no duplicate IDs and at most one million characters. A missing entry is reported for every payment omitted. Amount mismatches take precedence over status differences. GET /reconciliation/{id} returns results. PATCH /reconciliation/results/{id} with a notes field for investigation. POST /reconciliation/{id}/retry restarts a failed persisted file. Malformed files are rejected before processing.

All routes above are relative to /api/v1 unless already prefixed.
