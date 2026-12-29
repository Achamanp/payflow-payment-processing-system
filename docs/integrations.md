# Local integration profiles

The default application uses Oracle and dispatches outbox rows to the database inbox locally. No bank credentials are required. External services are optional. Use only private development networks. The Compose services use simulated data and local plaintext connections.

## Kafka and Redis

Set INTEGRATIONS=true in .env. Run `docker compose --profile events up -d --build`. Kafka and Redis are reachable on the Compose network only. Use this profile consistently from the first test payment if you want messages in Kafka. Earlier local deliveries already marked SENT are not replayed.

Redis holds versioned rule lists for ten minutes. A rule edit increments the version. The rate limiter applies 30 login requests per source address per minute and 180 requests per authenticated user per minute. Redis must be available for rate-limited requests. The outbox publisher waits for Kafka acknowledgments and retries unsent rows. The inbox transaction locks an event and suppresses repeated deliveries. Kafka consumer failures are retried three times before forwarding to payment.dlt. For a recovery drill, stop kafka, submit a small payment and inspect PF_OUTBOX_EVENT. Restart kafka and check /notifications. Do not delete broker storage.

## IBM MQ simulator

Review and accept the IBM developer image terms independently before setting MQ_LICENSE=accept and PF_MQ=true. Run `docker compose --profile mq up -d`. The simulation uses QM1, DEV.APP.SVRCONN, DEV.QUEUE.1 and DEV.QUEUE.2. MockBank publishes event references, runs a local echo responder and records MQ_ACK in PF_NOTIFICATION. This demonstration assumes dedicated queues. It is independent of the real-time authorization decision.

## SFTP

1. Start `docker compose --profile files up -d sftp`. Leave PF_SFTP=false for now.
2. Obtain the host key from your own container. In PowerShell run `docker compose exec -T sftp cat /etc/ssh/ssh_host_ed25519_key.pub`. Write one ASCII line to infra/known_hosts consisting of the hostname sftp, a space and the complete public key from the container. Recheck the key if the container is recreated.
3. Set PF_SFTP=true and run `docker compose --profile files up -d app`. Connect using `sftp -P 2222 bank@127.0.0.1` and the generated SFTP_PASSWORD. Verify the host key against the container.
4. Upload into inbox with a temporary name, then rename to HDFC-2026-12-28.csv using an existing tenant code and actual business day. The scheduler polls every minute and appends .done after success. This is a trusted shared operator inbox. Do not give tenants direct access.

When using multiple profiles together, include all corresponding --profile flags.

## Webhooks

Use WEBHOOK_URL to allow one HTTPS endpoint controlled by the operator. Set WEBHOOK_SECRET to a separate random secret and recreate the app. POST /api/v1/webhooks as the bank admin to opt into future messages. Every 15 seconds a worker sends pending JSON with X-Signature equal to lowercase hex HMAC-SHA256 over the UTF-8 tenant number, a period and the exact JSON body. The secret is shared by the local simulator. POST /api/v1/webhooks/verify with that header and the original raw body to check the signature as the same bank. Verify before processing and deduplicate by tenant and event ID. Delivery stops after five failed attempts. GET /api/v1/webhooks shows attempts.
