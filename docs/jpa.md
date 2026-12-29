# PayFlow with Spring Data JPA

## Trace one payment

1. Open PaymentController.transfer and follow PaymentService.transfer. TenantRepository.lockActive acquires a JPA pessimistic write lock on the current bank. That lock serializes financial writes for a given bank.
2. IdempotencyRepository.findByTenantIdAndRequestKey uses a derived Spring Data query. If a payment was already accepted, the saved outcome is returned. A different payload with the key yields a conflict.
3. AccountRepository.lockAccount loads each account with PESSIMISTIC_WRITE. The query contains both tenant ID and account number.
4. PaymentTransactionRepository.save persists the pending transaction. Hibernate allocates the identifier using PF_SEQ. RuleService checks enabled rules and stores each outcome with RuleExecutionRepository.
5. LedgerService.post requires an existing transaction. AccountRepository.findById receives a BankKey containing both tenant ID and account ID. Hibernate tracks changes to each managed account and flushes balance changes. The account version is checked on write. JournalEntryRepository and JournalLineRepository save the matching debit and credit.
6. PaymentTransactionRepository.finish updates the status through a modifying JPQL query. Modifying queries flush pending entity writes before execution and clear stale managed state afterwards. OutboxEventRepository and IdempotencyRepository persist the event and replay key in the same transaction.

## Create, read, update and delete

See FlowTest.repositoryCrudRoundTrip. It creates a temporary customer with saveAndFlush, clears the persistence context, loads the row with findById, changes its name, flushes, then deletes it with deleteById. Re-reading between steps tests database state. The test rolls back. Production journal rows remain append-only and banks use status changes. RefreshTokenRepository.consume and revokeAll are examples of application deletes.

## Mapping and compatibility

- Hibernate maps all 29 PF tables. TransactionView remains a second, immutable mapping of PF_TRANSACTION for tenant-filtered history. The payment service uses PaymentTransaction for writes.
- BankKey models the existing (TENANT_ID, ID) primary keys. PermissionKey represents the global role-permission pair. Each tenant-scoped read must supply the authenticated bank or an explicitly selected background job tenant. Some worker queries intentionally scan pending events across banks.
- Oracle sequences are defined by Flyway and referenced by JPA generation annotations. The Hibernate provider supports generation of one part of a composite key. Check that behavior before switching providers.
- Some read endpoints use Tuple projections so the public JSON keys stay compatible. DatabaseRepository now contains shared projection helpers, error functions, hashing, bank locking and outbox delegation. It does not execute SQL.
- The Oracle driver and HikariCP remain required by Hibernate. Spring Batch uses its own metadata tables. Flyway uses SQL and schema-level migration code for provisioning. Neither is used as an alternative path for application CRUD.

## Run locally

Use the same Oracle URL and credentials as the layered version. Stop the old app, extract into a clean directory and copy your private .env from the previous installation. If using Docker Compose, reuse the same Compose project name and database volume. The migrations are unchanged. Run mvn test and, with Docker installed, mvn -Dtest=OracleIT test against a disposable Oracle container. Avoid running the test profile on a live database.
