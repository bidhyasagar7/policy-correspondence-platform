# Insurance Policy Correspondence Platform


## Project Overview

An enterprise-style, full-stack insurance correspondence
platform designed to demonstrate secure document processing,
approval workflows, event-driven microservices, and distributed
system design.

The application enables authorized users to create insurance
correspondence, submit documents for approval, generate PDF
documents asynchronously, and maintain an audit history.

This is an independent portfolio project using synthetic data.
It does not contain proprietary insurance software or customer
information.


## Business Objectives

- Digitize insurance correspondence workflows.
- Separate document creation and approval responsibilities.
- Automate PDF document generation.
- Maintain correspondence status and audit history.
- Reduce coupling between business workflows and document processing.
- Improve consistency between database transactions and event publishing.
- Demonstrate secure access to enterprise application features.

## Technology Stack

| Layer | Technology |
|---|---|
| Programming Language | Java 21 |
| Backend | Spring Boot 3.5 |
| Frontend | Angular 20 |
| Architecture | Event-Driven Microservices |
| Messaging | Apache Kafka |
| Database | PostgreSQL |
| Authentication | Keycloak |
| Authorization | OAuth 2.0, JWT, RBAC |
| Authentication Flow | Authorization Code with PKCE |
| Document Generation | Apache PDFBox |
| Object Storage | LocalStack S3 |
| Storage Client | MinIO Java SDK |
| Reverse Proxy | Nginx |
| Build Tool | Maven |
| Testing | JUnit |
| Containerization | Docker, Docker Compose |
| Continuous Integration | GitHub Actions |

## System Architecture

```mermaid
flowchart LR
    U[Author / Approver] --> UI[Angular Frontend]
    UI --> KC[Keycloak]
    UI --> NG[Nginx]
    NG --> CS[Correspondence Service]
    CS --> DB[(PostgreSQL)]
    CS --> OB[Transactional Outbox Publisher]
    OB --> K[Apache Kafka]
    K --> DS[Document Service]
    DS --> PDF[Apache PDFBox]
    PDF --> S3[(LocalStack S3)]
    DS --> K
    K --> CS
```

The architecture separates correspondence management from
document generation. Kafka provides asynchronous communication
between backend services.

## Microservices Responsibilities

### Correspondence Service

Responsible for:

- Correspondence creation.
- Submission and approval workflows.
- JWT authentication and authorization.
- Role-based access control.
- Correspondence status management.
- Transactional outbox event creation.
- Kafka event publishing.
- Document completion event processing.
- Audit history.
- PostgreSQL persistence.

### Document Service

Responsible for:

- Consuming correspondence approval events.
- Generating PDF documents using Apache PDFBox.
- Uploading generated documents to S3-compatible storage.
- Publishing document completion events.
- Using deterministic document object keys to reduce
  duplicate document creation.

### Frontend Application

The Angular application provides the user interface for:

- User authentication.
- Correspondence creation.
- Submission for approval.
- Approval operations.
- Correspondence status monitoring.
- Audit history inspection.

Nginx serves the frontend and provides request routing.

## Correspondence Processing Workflow

```mermaid
sequenceDiagram
    actor Author
    actor Approver
    participant UI as Angular
    participant CS as Correspondence Service
    participant DB as PostgreSQL
    participant K as Kafka
    participant DS as Document Service
    participant S3 as Object Storage

    Author->>UI: Create correspondence
    UI->>CS: Submit creation request
    CS->>DB: Persist correspondence
    Author->>UI: Submit for approval
    UI->>CS: Update submission status
    Approver->>UI: Approve correspondence
    UI->>CS: Approval request
    CS->>DB: Save approval and outbox event
    CS-->>K: Publish approval event
    K-->>DS: Consume approval event
    DS->>DS: Generate PDF
    DS->>S3: Store PDF
    DS-->>K: Publish completion event
    K-->>CS: Consume completion event
    CS->>DB: Update status to GENERATED
    UI->>CS: Retrieve updated correspondence
```

## Core Features

### Correspondence Management

- Create insurance correspondence using synthetic data.
- Submit correspondence for approval.
- Track correspondence processing status.
- Inspect workflow audit history.

### Approval Workflow

The platform separates correspondence creation from
approval through dedicated author and approver roles.

Document generation begins asynchronously after approval.

### Automated PDF Generation

The document service consumes Kafka events and generates
PDF documents using Apache PDFBox.

Generated documents are uploaded to S3-compatible object
storage using deterministic object keys.

### Audit History

Audit records provide visibility into correspondence
workflow operations and status changes.

## Security Architecture

The application uses Keycloak as its identity provider.

```mermaid
sequenceDiagram
    actor User
    participant UI as Angular
    participant KC as Keycloak
    participant API as Spring Boot API

    User->>UI: Sign in
    UI->>KC: Authorization request with PKCE
    KC->>User: Authentication
    KC-->>UI: Authorization code
    UI->>KC: Exchange code for token
    KC-->>UI: Access token
    UI->>API: Request with Bearer token
    API->>API: Validate JWT and role
    API-->>UI: Authorized response
```

### Role-Based Access Control

| Operation | Author | Approver |
|---|---|---|
| Create correspondence | Yes | No |
| Submit correspondence | Yes | No |
| Approve correspondence | No | Yes |

### Security Design

- OAuth 2.0 authorization code flow with PKCE.
- JWT-based resource server authentication.
- Separate author and approver roles.
- Environment-based infrastructure credentials.
- Local environment files excluded from version control.

The local development environment uses HTTP and Keycloak
development mode. Production deployment would require
additional security controls.

## Event-Driven Architecture

Apache Kafka decouples correspondence approval from
document generation.

Instead of generating documents directly during an approval
request, the correspondence service records an event that
can be processed asynchronously.

This design demonstrates:

- Separation of service responsibilities.
- Asynchronous communication.
- Reduced synchronous dependencies.
- Independent document processing.
- Eventual consistency between services.

## Transactional Outbox Pattern

A distributed system can experience inconsistent state
when database updates and message publishing occur as
independent operations.

For example, an approval could be committed successfully
while publishing its corresponding Kafka event fails.

The transactional outbox pattern addresses this problem
by storing the business update and outbox event within
the same database transaction.

```mermaid
flowchart TD
    A[Approval Request] --> B[Database Transaction]
    B --> C[Update Correspondence]
    B --> D[Insert Outbox Event]
    C --> E[Commit Transaction]
    D --> E
    E --> F[Outbox Publisher]
    F --> G[Apache Kafka]
    G --> H[Document Service]
```

### Design Benefits

- Maintains consistency between approval and event creation.
- Reduces the risk of losing an event after a database commit.
- Separates business transactions from message publishing.
- Supports at-least-once event delivery.

The current publisher assumes a single correspondence
service replica.

## Duplicate Event Handling

Kafka messages may be delivered more than once.

The application uses deterministic document object keys
so repeated processing targets the same storage location.

The correspondence service also uses conditional database
updates when processing document completion events.

These mechanisms reduce duplicate processing effects.
The application does not claim exactly-once delivery.

## Data Architecture

PostgreSQL stores application data associated with:

- Insurance correspondence.
- Correspondence workflow status.
- Transactional outbox events.
- Audit history.

Generated PDF documents are stored separately in
S3-compatible object storage.

This separation keeps binary document storage independent
from relational business data.

## Object Storage

The local environment uses LocalStack to emulate
Amazon S3 functionality.

The document service communicates with the S3-compatible
endpoint using the MinIO Java SDK.

The architecture demonstrates:

- External document storage.
- Deterministic object naming.
- Separation of document content from relational data.
- Local development without requiring an AWS account.

LocalStack is used for development and demonstration.
The project has not been deployed to AWS.

## Repository Structure

```text
policy-correspondence-platform/
|
|-- correspondence/
|   |-- src/
|   |   |-- main/
|   |       |-- java/
|   |       |-- resources/
|   |-- Dockerfile
|   |-- pom.xml
|
|-- document/
|   |-- src/
|   |   |-- main/
|   |   |-- test/
|   |-- Dockerfile
|   |-- pom.xml
|
|-- frontend/
|   |-- src/
|   |-- angular.json
|   |-- nginx.conf
|   |-- package.json
|   |-- Dockerfile
|
|-- docs/
|   |-- ADR-001.md
|
|-- .github/
|   |-- workflows/
|       |-- ci.yml
|
|-- compose.yaml
|-- realm.json
|-- .env.example
|-- .gitignore
|-- README.md
```

## Getting Started

### Prerequisites

- Git
- Docker Desktop
- Docker Compose
- OpenSSL
- Modern web browser

Java and Node.js installations are not required when
building and running through Docker Compose.

### 1. Clone the Repository

```bash
git clone https://github.com/bidhyasagar7/policy-correspondence-platform.git

cd policy-correspondence-platform
```

### 2. Configure Environment Variables

Generate local credentials during the first setup.

```bash
{
  echo "DB_PASSWORD=$(openssl rand -hex 16)"
  echo "KEYCLOAK_PASSWORD=$(openssl rand -hex 16)"
  echo "S3_PASSWORD=$(openssl rand -hex 16)"
} > .env
```

Do not commit the generated `.env` file.

### 3. Build and Start the Application

```bash
docker compose up --build -d
```

### 4. Verify Running Containers

```bash
docker compose ps
```

The Docker Compose environment includes:

| Container | Responsibility |
|---|---|
| Frontend | Angular application and Nginx |
| Correspondence | Business workflow processing |
| Document | PDF generation |
| PostgreSQL | Relational database |
| Kafka | Event streaming |
| Keycloak | Identity and access management |
| LocalStack | S3-compatible object storage |

### 5. Access Application Services

| Service | Address |
|---|---|
| Angular Application | http://localhost:4202 |
| Correspondence API | http://localhost:8084 |
| Backend Health | http://localhost:8084/actuator/health |
| Keycloak | http://localhost:8180 |
| LocalStack | http://localhost:4566 |

## Configure Application Users

1. Open the Keycloak administration console.
2. Sign in as `admin` using `KEYCLOAK_PASSWORD`
   from the local `.env` file.
3. Select the `policy` realm.
4. Create an enabled user named `author1`.
5. Create an enabled user named `approver1`.
6. Configure a password for each user.
7. Disable the temporary password option.
8. Assign the `author` realm role to `author1`.
9. Assign the `approver` realm role to `approver1`.

Use separate browser profiles to test both roles.

## End-to-End Demonstration

### Author Workflow

1. Open the Angular application.
2. Authenticate as `author1`.
3. Create a correspondence record using synthetic data.

Example:

| Field | Sample Value |
|---|---|
| Policy Number | POL-1001 |
| Subject | Policy Renewal Notice |
| Content | Your insurance policy is due for renewal. |

4. Submit the correspondence for approval.

### Approver Workflow

1. Open the application in another browser profile.
2. Authenticate as `approver1`.
3. Locate the submitted correspondence.
4. Approve the correspondence.
5. Refresh until the status becomes `GENERATED`.
6. Inspect the audit history.

### Verify Generated Documents

List objects stored in the local S3 environment.

```bash
docker compose exec storage awslocal s3 ls --recursive
```

Generated PDF objects can be retrieved from the
corresponding S3 bucket using the local S3 tools.

## Health Checks and Monitoring

### Correspondence Service

```bash
curl http://localhost:8084/actuator/health
```

### LocalStack

```bash
curl http://localhost:4566/_localstack/health
```

### Application Logs

```bash
docker compose logs -f correspondence
```

### Document Processing Logs

```bash
docker compose logs -f document
```

### Kafka Logs

```bash
docker compose logs -f kafka
```

Spring Boot Actuator provides basic application health
visibility.

Centralized logging, distributed tracing, and production
monitoring are future enhancements.

## Testing Strategy

The repository includes a PDF generation unit test and
a GitHub Actions continuous integration workflow.

### Local Unit Tests

With Java 21 and Maven installed:

```bash
cd document
mvn test
```


## Continuous Integration

GitHub Actions provides automated verification through
the repository CI workflow.

Workflow configuration:

```text
.github/workflows/ci.yml
```

View workflow execution history:

[GitHub Actions](https://github.com/bidhyasagar7/policy-correspondence-platform/actions)

## Architecture Decision Records

Architecture decisions are documented under:

```text
docs/ADR-001.md
```

### Decision 1: Event-Driven Document Processing

**Decision:** Separate document generation from the
correspondence approval request using Kafka.

**Benefits:**

- Reduced synchronous coupling.
- Independent document processing.
- Clear separation of responsibilities.

**Trade-offs:**

- Eventual consistency.
- Additional messaging infrastructure.
- More complex failure handling.

### Decision 2: Transactional Outbox

**Decision:** Persist approval changes and outgoing events
within the same database transaction.

**Benefits:**

- Improved consistency between database state and events.
- Reduced event-loss risk.

**Trade-offs:**

- Additional database writes.
- Outbox polling overhead.
- Additional coordination required for multiple publishers.

### Decision 3: External Identity Provider

**Decision:** Use Keycloak for authentication and
role management.

**Benefits:**

- Centralized identity management.
- Standards-based authentication.
- Separation of authentication from business logic.

**Trade-offs:**

- Additional infrastructure.
- Identity provider availability dependency.
- Additional configuration and operational requirements.

### Decision 4: Object Storage

**Decision:** Store generated PDF documents in
S3-compatible object storage.

**Benefits:**

- Separates binary documents from relational data.
- Provides a path toward cloud object storage.
- Keeps document storage independent of workflow persistence.

**Trade-offs:**

- Additional storage dependency.
- Consistency considerations between database and object storage.

## Scalability Considerations

The service boundaries provide a foundation for future
independent scaling of correspondence and document processing.

Before scaling horizontally, additional work would be
required for:

- Coordinated outbox publishing.
- Kafka partition and consumer configuration.
- Concurrent processing verification.
- Database connection management.
- Failure recovery.
- Resource and performance monitoring.

No production throughput or scalability benchmark
is claimed.

## Troubleshooting

### Check Container Status

```bash
docker compose ps
```

### Inspect Application Errors

```bash
docker compose logs --tail=100 correspondence document
```

### Rebuild Application Images

```bash
docker compose up --build -d
```

### Stop the Application

```bash
docker compose down
```

Avoid deleting Docker volumes unless you intentionally
want to reset stored application data.

## Current Limitations

- Designed for local development and demonstration.
- Uses Keycloak development mode.
- Local HTTP communication without production TLS.
- Kafka configuration is intended for demonstration.
- Outbox publisher assumes a single service replica.
- No exactly-once event delivery guarantee.
- PDF generation currently supports ASCII text.
- Token renewal requires signing in again.
- No external email or postal correspondence delivery.
- No Kubernetes deployment.
- No Resilience4j integration.
- No distributed tracing.
- No production performance benchmarks.
- Comprehensive failure recovery testing remains pending.

## Future Enhancements

### Backend and Distributed Systems

- Distributed outbox publisher coordination.
- Enhanced retry and dead-letter processing.
- Resilience4j circuit breakers.
- Improved event schema management.
- Document versioning.
- Expanded integration testing with Testcontainers.

### Cloud and DevOps

- AWS ECS or EKS deployment.
- Amazon RDS integration.
- Amazon S3 integration.
- Infrastructure as Code using Terraform.
- Production secrets management.
- Automated deployment pipelines.

### Observability

- Prometheus metrics.
- Grafana dashboards.
- OpenTelemetry distributed tracing.
- Centralized structured logging.
- Alerting and operational dashboards.

### Security

- HTTPS and TLS configuration.
- Token refresh handling.
- Expanded authorization testing.
- Dependency vulnerability scanning.
- Production identity provider configuration.

### Business Features

- Correspondence templates.
- Document version history.
- Email delivery integration.
- Advanced search and filtering.
- Expanded approval workflows.
- Multilingual PDF generation.

## Engineering Concepts Demonstrated

- Java enterprise application development.
- Spring Boot microservices.
- Angular frontend development.
- REST API integration.
- Event-driven architecture.
- Transactional outbox pattern.
- Asynchronous document processing.
- Eventual consistency.
- Duplicate event handling.
- OAuth 2.0 and JWT authentication.
- Role-based authorization.
- Relational database persistence.
- S3-compatible object storage.
- Containerized application environments.
- Continuous integration.
- Architecture decision documentation.

## Related Portfolio Projects

- [Enterprise Employee Management](https://github.com/bidhyasagar7/enterprise-employee-management)
- [Event-Driven Microservices](https://github.com/bidhyasagar7/event-driven-microservices)
- [Healthcare Data Validation Engine](https://github.com/bidhyasagar7/healthcare-data-validation-engine)

## Author

**Bidhya Sagar Paudel**

Senior Full Stack Java Developer

Technical Interests:

- Java and Spring Boot
- Enterprise Application Development
- Distributed Systems
- Event-Driven Microservices
- Angular
- Cloud Architecture
- System Design

[GitHub](https://github.com/bidhyasagar7) |
[LinkedIn](https://www.linkedin.com/in/bidhyasagarpaudel) |
[Email](mailto:bidhyasagarpaudel7@gmail.com)

