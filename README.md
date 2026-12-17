# Insurance Policy Correspondence Platform
Independent portfolio prototype. Build and runtime verification pending.

## Architecture
```mermaid
flowchart LR
 UI[Angular / Nginx] --> API[Correspondence service]
 UI --> KC[Keycloak]
 API --> DB[(PostgreSQL)]
 API --> K[Kafka]
 K --> DOC[Document service]
 DOC --> S3[(MinIO)]
 DOC --> K
 K --> API
```
Java 21, Spring Boot 3.5, Angular 20, Kafka, PostgreSQL, Keycloak, PDFBox and MinIO. OAuth authorization code with PKCE, JWT resource server, separate author and approver roles, transactional outbox, deterministic document object keys, conditional status updates and audit history.

## Run locally
Generate credentials (only on first setup):
```bash
{ echo "DB_PASSWORD=$(openssl rand -hex 16)"; echo "KEYCLOAK_PASSWORD=$(openssl rand -hex 16)"; echo "S3_PASSWORD=$(openssl rand -hex 16)"; } > .env
docker compose up --build -d
```
Open http://localhost:8180 and sign into the administration console as admin using KEYCLOAK_PASSWORD from .env. Select the policy realm. Create two enabled users, author1 and approver1. Set each user's password under Credentials (temporary off). Under Role mapping assign the author realm role to author1 and approver realm role to approver1. Use different browser profiles for the two users.

Open http://localhost:4202, sign in as author1, create a synthetic letter, submit it. In another browser profile sign in as approver1, approve it, then refresh until GENERATED. Inspect audit. Open http://localhost:9001 using policyadmin and S3_PASSWORD, inspect letters bucket and download the PDF. Check http://localhost:8084/actuator/health.

## Design tradeoffs
Approval and outbox insertion share a transaction. Publishing is at least once; duplicate generation overwrites the same object key. Completion uses a conditional database update. The publisher assumes a single correspondence replica. No claim of exactly-once delivery. No real insurance data. Keycloak development mode and HTTP are local only. Kafka is ephemeral in this demo; do not use for durable production workloads. PDF text is ASCII only. Token renewal requires sign-in. Nginx provides routing, not Spring Cloud Gateway. No delivery to external recipients, Kubernetes, Resilience4j, distributed tracing or production deployment. CI and PDF unit test are provided but not yet executed. Failure recovery, authorization and end-to-end processing require local testing. No production metrics.
