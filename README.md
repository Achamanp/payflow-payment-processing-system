# PayFlow Service

Java 21, Spring Boot 3.4.5, Maven and Oracle Free. Layered REST backend for simulated INR payments. Use synthetic data only. No connection to a payment network. Swagger UI and Postman are the clients.

## Quick start on Windows

Install Docker Desktop with Linux containers and Python 3. Open PowerShell in the extracted payflow-service folder. Run the setup script once. It refuses to overwrite an existing .env.

```powershell
py -3 infra/setup.py
docker compose up --build -d
docker compose logs -f app
```

On Linux or macOS use `python3 infra/setup.py`. The first startup downloads the images, builds the JAR, runs the test suite and initializes Oracle. Allow several minutes. Stop following the logs with Ctrl+C. Use `docker compose down` to stop the services and keep the database volume.

1. Open http://localhost:8080/actuator/health and check for UP.
2. Import [the Postman collection](docs/PayFlow.postman_collection.json). Set local values for adminPassword from ADMIN_PASSWORD in .env and bankPassword to a new password of 12–72 UTF-8 bytes with at least 12 characters. Keep secrets and returned tokens out of exports.
3. Run the collection in order. It creates a fresh bank each run. The platform login uses PLATFORM and admin. Each bank also starts with username admin and the password passed during onboarding.
4. Confirm balances of INR 8,500 and INR 1,500 after funding 10,000, paying 2,500 twice with the same key, then refunding 1,000. The system treasury holds -10,000. The journal has six lines. Notification delivery is asynchronous.
5. Open http://localhost:8080/swagger-ui/index.html for interactive API documentation. Log in at POST /api/v1/auth/login. Copy data.accessToken into Authorize. Clear expired tokens before logging in again. The saved OpenAPI snapshot is in docs/openapi.json.

Keep .env private. Oracle initialization runs once on an empty volume. Changing DB_PASSWORD or ADMIN_PASSWORD in .env does not rotate existing database credentials or the initial admin password. Use the password change endpoint for application users.

## Running from IntelliJ or Maven

Start only the database with `docker compose up -d oracle`. Select JDK 21, enable annotation processing, import pom.xml and set DB_PASSWORD, JWT_SECRET and ADMIN_PASSWORD from .env in your local run configuration. Maven does not read .env automatically. Run com.payflow.PayflowApplication with the dev profile. With the same environment variables in PowerShell use the following commands.

```powershell
mvn package
java -jar target/payflow-service-1.0.0.jar --spring.profiles.active=dev
```

For an existing database, review infra/init.sh with the DBA. Provision PAYFLOW_USER with quota on PAYFLOW_TS and the listed grants in a dedicated PDB. Override DB_URL if different from jdbc:oracle:thin:@//localhost:1521/FREEPDB1. Flyway owns all application tables and sequences. Hibernate uses validate. Keep test databases separate.

## Tests

- `mvn test` runs MockMvc integration tests on H2 in Oracle mode and a Mockito ledger test. H2 is test-scoped.
- `mvn -Dtest=OracleIT test` runs the same lifecycle, concurrency and authentication tests in a disposable Oracle Free container. Requires a Docker daemon with sufficient memory and a compatible CPU.
- [Verification notes](docs/verification.md) describe the checks actually executed. [Integration setup](docs/integrations.md) covers the optional services.
- The feature branch is preserved in payflow.bundle. To restore the repository in a separate directory run `git clone -b feature/jpa-crud payflow.bundle ../payflow-git`.

## Package map

All Java packages below are relative to `com.payflow`. The main class is still `PayflowApplication`. Open this version in a fresh folder so classes from the previous layout cannot be picked up by component scanning.

| Package | Contents |
| --- | --- |
| controller | All 13 REST controllers, including reports, investigations and webhooks |
| service | Authentication, payments, ledger, rules, settlement, reconciliation and notifications |
| repository | Spring Data JPA repositories, JPQL projections and shared transaction helpers |
| entity | Entities for all 29 PF tables, TransactionView and composite keys |
| dto.request | Input records such as PaymentRequest and RefundRequest |
| dto.response | ApiResponse, PaymentResponse and TenantResponse |
| dto | BankEntry and CachedRule internal data records |
| mapper | TenantMapper |
| enums | Rule fields, operators and decisions |
| exception | GlobalExceptionHandler and PayflowException |
| config | Spring Security, OpenAPI and Spring Batch configuration |
| security | Authenticated actor, tenant context, tenant resolver and rate limiter |
| aspect | AuditAspect |
| scheduler | BatchScheduler and OutboxPublisher |
| integration | Kafka, IBM MQ and SFTP adapters |

Flyway discovers Java migrations separately in `db.migration`. SQL migrations remain under `src/main/resources/db/migration`. No database migration is required to switch layouts.

## Reading the source

Start in src/main/java/com/payflow. Follow SecurityConfig → AuthService → TenantContext → PaymentController → PaymentService → RuleService → LedgerService → OutboxPublisher → NotificationService. For a step-by-step walkthrough see [the developer guide](docs/flows.md).

The design favors clarity for small simulated banks. Bank-level serialization limits throughput. Spring Data JPA and Hibernate handle all application CRUD. Read [the JPA walkthrough](docs/jpa.md) for examples of composite keys, locking, managed updates and projections. Classes are grouped by technical layer. There is no separate React client.

## Boundaries

This is a learning system. Operator and bank admin roles can debit any non-system account at their own bank. Each user has one assigned role. Merchant users see their account-related transaction history. There is no real customer consent flow, identity verification, external settlement payout, email or SMS. API reports and inbox notifications are stored in Oracle. Reconciliation compares complete daily payment snapshots. Batch tasks read a day into memory. Audit advice records successful authenticated mutations and event consumption. It does not guarantee tamper-proof collection of all failed attempts. Production deployment would require further security review, load testing, credential management, retention policies and operational monitoring.
