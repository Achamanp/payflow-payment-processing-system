PayFlow
PayFlow is a multi-tenant REST backend for simulated INR payments. It lets banks onboard merchants and customers, transfer test funds, review suspicious payments, issue refunds, and reconcile a daily bank file. Each bank shares one Oracle schema while its business records are scoped by tenant.

Java 21 · Spring Boot 3.4.5 · Spring Data JPA · Hibernate · Oracle Free · Flyway · Maven

Quick start · First payment · Architecture · API examples · Tests · Troubleshooting
Use synthetic data only. PayFlow has no connection to a live payment network. Settlement produces a report. Swagger UI and Postman are the included clients.

Quick start
Option A — Run the app and Oracle with Docker
Install Docker Desktop with Linux containers and Python 3. Open PowerShell in the project root, where pom.xml and compose.yaml are located. Keep ports 8080 and 1521 available.

On first setup, generate local credentials. Skip this step if you already have a working .env.
py -3 infra/setup.py
On Linux or macOS, use python3 infra/setup.py. The script refuses to overwrite an existing file. Keep the generated credentials private and out of Git.
docker compose up --build -d
docker compose ps
docker compose logs -f app
The first run builds the JAR and initializes Oracle. Allow several minutes. Press Ctrl+C to leave the log viewer, then check the application.
Invoke-RestMethod http://localhost:8080/actuator/health
Expect status to be UP. Open Swagger UI or continue to First payment. Use docker compose down to stop the services while keeping the database volume.
Option B — Debug in IntelliJ or run with Maven
Use JDK 21 and Maven 3.9.x. If Option A is running, stop its app container with docker compose stop app to free port 8080. Generate the local credentials as above, then start Oracle alone.
docker compose up -d oracle
docker compose ps
Wait for Oracle to become healthy. In IntelliJ, import [pom.xml](pom.xml), select JDK 21, enable annotation processing, and run com.payflow.PayflowApplication with profile dev. Copy DB_PASSWORD, JWT_SECRET, and ADMIN_PASSWORD from your private .env into the run configuration.

For a terminal launch, load those three generated values into the current PowerShell process. Maven does not automatically read .env.
Get-Content .env | ForEach-Object {
    if ($_ -match '^(DB_PASSWORD|JWT_SECRET|ADMIN_PASSWORD)=(.+)$') {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
    }
}
mvn package
java -jar target/payflow-service-1.0.0.jar --spring.profiles.active=dev
Already have Oracle? Skip the Oracle container. Use a dedicated PDB and review [init.sh](infra/init.sh) with your DBA. Its datafile path belongs to the container image. Provision the schema with the correct local path, tablespace quota and grants. Set the following values in IntelliJ or your shell.
Setting	Value or purpose
DB_URL	Defaults to jdbc:oracle:thin:@//localhost:1521/FREEPDB1
DB_USER	Defaults to PAYFLOW_USER
DB_PASSWORD	Actual schema password
JWT_SECRET	Private random signing secret of at least 32 characters
ADMIN_PASSWORD	Initial platform administrator password on a fresh database
Flyway applies the schema migrations at startup. Hibernate validates the mappings. Changing credentials in .env does not change passwords already stored in Oracle.
First payment
Import [PayFlow.postman_collection.json](docs/PayFlow.postman_collection.json). Set these collection variables locally and run all 17 requests in order.
Variable	Local value
base	http://localhost:8080/api/v1
adminPassword	The current platform admin password, initially ADMIN_PASSWORD
bankPassword	A new demo bank password with at least 12 characters and at most 72 UTF-8 bytes
The collection signs in as PLATFORM / admin, creates a bank with a unique code, signs in as that bank’s admin, and captures the new account numbers and payment ID. Keep generated tokens and passwords out of shared exports.
Step	Customer	Merchant	Treasury	Journal lines
Open both accounts	₹0	₹0	₹0	0
Fund customer	₹10,000	₹0	−₹10,000	2
Transfer ₹2,500	₹7,500	₹2,500	−₹10,000	4
Replay the same request and key	₹7,500	₹2,500	−₹10,000	4
Refund ₹1,000	₹8,500	₹1,500	−₹10,000	6
Verify the final balances with GET /accounts and the six lines with GET /ledger. On a closed business day with only these transactions, settlement reports ₹1,450 payable after the ₹1,000 refund and ₹50 processing fee. The report does not debit the merchant account.
Architecture
PayFlow runs as one Spring Boot application. The payment service owns the financial transaction boundary. The outbox lets notifications run after the database commit.
```mermaid
flowchart TD
    A[REST client] --> B[JWT verification and tenant context]
    B --> C[PaymentController]
    C --> D[PaymentService]
    D --> E[RuleService]
    D --> F[LedgerService]
    E --> G[Spring Data JPA]
    F --> G
    D --> G
    G --> H[(Oracle)]
    H --> I[OutboxPublisher]
    I -->|Local mode| J[NotificationService]
    I -->|Events profile| K[Kafka]
    K --> J
```
How a payment is protected
- Tenant isolation. The verified JWT determines the bank. A request header cannot switch banks. Composite keys and foreign keys prevent cross-bank references.
- Idempotency. Funding, payment and refund requests require an Idempotency-Key. A replay returns the original outcome. Reusing the key with changed input returns HTTP 409.
- Concurrency. JPA pessimistic locks serialize financial writes per bank. Account versions provide optimistic locking. This design limits throughput within a busy bank.
- Ledger integrity. A successful posting writes equal debit and credit lines. Balances, journal, transaction outcome, idempotency record and outbox event commit together.
- Monitoring. The strongest matching rule wins in the order REJECT > REVIEW > ALERT > ALLOW. A review does not reserve funds. A different checker must approve it, and the service checks funds again.
- Refunds. Each reversal has its own journal entry. Cumulative refunds cannot exceed the original payment.
Where to read the code
Area	Start here
Entry point and configuration	[PayflowApplication](src/main/java/com/payflow/PayflowApplication.java), [application.yml](src/main/resources/application.yml)
Identity and tenant scoping	[SecurityConfig](src/main/java/com/payflow/config/SecurityConfig.java), [TenantContext](src/main/java/com/payflow/security/TenantContext.java)
HTTP contracts	Controllers, Request and response DTOs
Financial logic	[PaymentService](src/main/java/com/payflow/service/PaymentService.java), [LedgerService](src/main/java/com/payflow/service/LedgerService.java)
Monitoring and cases	[RuleService](src/main/java/com/payflow/service/RuleService.java), [CaseController](src/main/java/com/payflow/controller/CaseController.java)
Persistence	Entities, Repositories, [JPA walkthrough](docs/jpa.md)
Database setup	SQL migrations V1–V19, Java migrations V20–V21
Background work	Schedulers, Integration adapters
All 29 application tables have JPA mappings. Application CRUD uses Spring Data JPA, JPQL and Hibernate dirty checking. The Oracle JDBC driver remains a runtime dependency of Hibernate. Flyway manages schema changes separately.
API examples
Paths below are relative to http://localhost:8080/api/v1. The [OpenAPI snapshot](docs/openapi.json) lists all 53 method and path combinations.
Sign in
POST /api/v1/auth/login
Content-Type: application/json

{
  "tenantCode": "PLATFORM",
  "username": "admin",
  "password": "{{adminPassword}}"
}
Use the platform token to create a bank through POST /tenants. Sign in again with that bank’s code and admin password before creating accounts or transferring funds. In Swagger, paste the value of data.accessToken into Authorize. Access tokens last 15 minutes. Refresh tokens rotate on use and expire after seven days.
Transfer between existing accounts
Replace placeholders with the bank token and account numbers from the account creation responses. Keep account numbers as strings to preserve leading zeros.
POST /api/v1/payments
Authorization: Bearer {{token}}
Idempotency-Key: PAY-001
Content-Type: application/json

{
  "sourceAccount": "{{customerNo}}",
  "destinationAccount": "{{merchantNo}}",
  "amount": 2500.00,
  "currency": "INR",
  "paymentMode": "INTERNAL_TRANSFER",
  "description": "Demo purchase"
}
Save data.transactionId as tx. If the result is REVIEW, use a separate authorized checker account to approve or reject it. Read the latest status through GET /transactions.
Issue a partial refund
POST /api/v1/payments/{{tx}}/refunds
Authorization: Bearer {{token}}
Idempotency-Key: REF-001
Content-Type: application/json

{"amount": 1000.00}
Settlement and reconciliation
- Run POST /settlements?day=YYYY-MM-DD for a closed day in the bank’s timezone. Inspect GET /settlements and GET /settlements/{id}.
- Adapt [sample.csv](docs/sample.csv) with real demo transaction IDs. Send a complete daily payment snapshot as raw text/csv to POST /reconciliation?day=YYYY-MM-DD.
- Use the returned file ID with GET /reconciliation/{id}. The comparison flags amount and status mismatches as well as records missing on either side.
See the [Hinglish workflow guide](docs/flows.md) for rules, investigations, refunds and batch recovery.
Optional integrations
The default setup runs Oracle and the app with local inbox delivery. Use [the integration guide](docs/integrations.md) for service prerequisites and recovery drills.
Capability	Enablement
Kafka events, Redis rule cache and rate limits	Set INTEGRATIONS=true and run docker compose --profile events up -d --build
IBM MQ simulator	Review the image license and follow the mq profile instructions
SFTP reconciliation	Start the files profile, verify the host key and configure PF_SFTP
Signed webhooks	Set WEBHOOK_URL and WEBHOOK_SECRET, then register the bank through POST /webhooks
Tests
Run from the repository root with Java 21 and Maven.
mvn test
mvn "-Dtest=OracleIT" test
The first command uses H2 in Oracle compatibility mode and Mockito. The second requires Docker and launches a disposable Oracle Free instance. Keep tests separate from any shared database.

The [verification record](docs/verification.md) documents five passing JUnit tests and a [17-request HTTP replay](docs/demo-results.txt) on H2. Live Oracle, Oracle-specific triggers and external integrations still need independent verification.
Troubleshooting
Symptom	First check
Port 8080 or 1521 is busy	Check for another application or Oracle instance before starting Compose.
Oracle login fails	Confirm the PDB service name, schema password and existing volume. Check docker compose logs oracle.
HTTP 401	Clear any expired bearer token before login. Check for a 15-minute lock after five failed attempts.
HTTP 403	Verify the bank status, assigned role and whether the maker is trying to approve their own payment.
HTTP 409	Check the idempotency key, original payload, duplicate file or stale version before retrying.
HTTP 422	Inspect the response error code for insufficient funds, a refund limit or rule rejection.
Scope and limitations
This project is intended for learning and local testing. It uses bank-level operator permissions, one role per user and in-memory daily file processing. It does not implement customer consent, KYC, live payouts, a separate frontend or email/SMS delivery. Use a dedicated development environment and keep real customer data out of the system.