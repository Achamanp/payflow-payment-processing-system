# Verification record

Java 21 and Maven 3.9.9 compiled the source from an empty target directory and produced a Spring Boot executable JAR. Five JUnit tests passed with Spring MockMvc, H2 Oracle compatibility mode and Mockito. Assertions cover repository create/read/update/delete with persistence-context clears, rule edits, case notes, case closure, authentication rotation, logout and lockout, bank isolation, a conflicting key, replayed transfers and refunds, insufficient funds, concurrent debit and refund races, ledger checks, a reviewer separate from the maker, repeated event consumption, reconciliation file deduplication, settlement arithmetic and repeat batch submission.

The JPA JAR was launched with an external test-only H2 driver and Oracle session command override. Health returned UP. The OpenAPI snapshot contains the same 53 HTTP method and path pairs as the earlier project. See startup.txt. The test profile and H2 are for automated checks. The production JAR has no H2 dependency.

No Docker daemon or live Oracle server was available. The Oracle-only trigger body, Docker images, OracleIT, Redis, Kafka, IBM MQ, SFTP and external HTTPS deliveries have not been run against those services. The Oracle guard migration skips the trigger DDL on H2. The OpenAPI file is a local snapshot. Some generic response types are shown as objects. The API wraps successful data under data and includes a traceId.

A separate HTTP client replayed the 17 request definitions from the Postman collection against a fresh server. Every request returned 200. The client asserted six journal lines and final balances of -10,000, 8,500 and 1,500. See demo-results.txt. The Postman desktop app itself was not used.
