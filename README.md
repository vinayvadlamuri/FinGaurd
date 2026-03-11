# 🛡️ AegisFin — Microservices Financial Platform

> A production-ready fintech microservices platform built with **Spring Boot 3.2.3** and **Java 17**, demonstrating transaction aggregation, real-time fraud detection, and secure document delivery.

[![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue?logo=postgresql)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)](https://www.docker.com/)
[![Maven](https://img.shields.io/badge/Maven-3.9.6-C71A36?logo=apachemaven)](https://maven.apache.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## 📋 Table of Contents

- [Overview](#-overview)
- [Architecture](#-architecture)
- [Project Structure](#-project-structure)
- [Prerequisites](#-prerequisites)
- [Quick Start (Docker)](#-quick-start-docker)
- [Running Individual Services](#-running-individual-services)
- [Building from Source](#-building-from-source)
- [Running Tests](#-running-tests)
- [API Reference & Testing](#-api-reference--testing)
  - [Service 1 — Transaction Aggregation API](#service-1--transaction-aggregation-api-port-8080)
  - [Service 2 — Fraud Rule Engine](#service-2--fraud-rule-engine-port-8081)
  - [Service 3 — Secure File Delivery](#service-3--secure-file-delivery-port-8082)
- [Swagger / OpenAPI Docs](#-swagger--openapi-docs)
- [Environment Variables](#-environment-variables)
- [Health Checks](#-health-checks)
- [Troubleshooting](#-troubleshooting)

---

## 🌐 Overview

**AegisFin** is composed of three independently deployable microservices, each with its own PostgreSQL database:

| Service | Port | Database | Responsibility |
|---|---|---|---|
| `transaction-aggregation-api` | **8080** | `transactions_db` | Multi-source transaction ingestion, categorisation & analytics |
| `fraud-rule-engine` | **8081** | `fraud_db` | Real-time fraud scoring with a configurable, pluggable rule engine |
| `secure-file-delivery` | **8082** | `statements_db` | JWT-secured financial statement upload & time-limited delivery |

**Key engineering highlights:**
- 🔌 **Database-per-service** pattern — full data isolation, independent schema evolution
- 🧩 **Strategy pattern** fraud rules — add new rules without touching the engine core
- 🔐 **JWT + SHA-256** token hashing for tamper-proof file downloads
- 🛡️ **Flyway** versioned schema migrations on every service
- 🐳 **Docker multi-stage builds** with non-root execution and container health checks
- 📊 **Spring Boot Actuator** + **Swagger UI** on every service

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        AegisFin Platform                        │
│                                                                 │
│  ┌──────────────────────┐  ┌──────────────────────┐            │
│  │  transaction-        │  │  fraud-rule-engine   │            │
│  │  aggregation-api     │  │                      │            │
│  │                      │  │  Rules:              │            │
│  │  • Sync 3 sources    │  │  • High Amount       │            │
│  │  • Auto-categorise   │  │  • Velocity          │            │
│  │  • Analytics API     │  │  • Round Number      │            │
│  │                      │  │  • Off-Hours         │            │
│  │  :8080               │  │  • Duplicate Txn     │            │
│  └──────────┬───────────┘  │                      │            │
│             │               │  :8081               │            │
│  ┌──────────▼───────────┐  └──────────┬───────────┘            │
│  │  PostgreSQL           │             │                        │
│  │  transactions_db      │  ┌──────────▼───────────┐            │
│  │  :5432                │  │  PostgreSQL           │            │
│  └──────────────────────┘  │  fraud_db             │            │
│                             │  :5433                │            │
│  ┌──────────────────────┐  └──────────────────────┘            │
│  │  secure-file-        │                                       │
│  │  delivery            │  ┌──────────────────────┐            │
│  │                      │  │  PostgreSQL           │            │
│  │  • PDF upload        │  │  statements_db        │            │
│  │  • JWT tokens        ├──►  :5434                │            │
│  │  • Download audit    │  └──────────────────────┘            │
│  │  • SHA-256 checksum  │                                       │
│  │  :8082               │                                       │
│  └──────────────────────┘                                       │
└─────────────────────────────────────────────────────────────────┘
```

---

## 📂 Project Structure

```
Project001/
├── docker-compose.yml                  # Full stack orchestration (all 3 services + 3 DBs)
├── README.md
│
├── transaction-aggregation-api/        # Service 1
│   ├── Dockerfile
│   ├── docker-compose.yml              # Standalone service compose
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/fintech/aggregation/
│       │   │   ├── controller/         # REST controllers
│       │   │   ├── service/            # Business logic
│       │   │   ├── repository/         # Spring Data JPA
│       │   │   ├── model/              # JPA entities & enums
│       │   │   ├── dto/                # Request/Response DTOs
│       │   │   └── mocksource/         # Simulated upstream data feeds
│       │   └── resources/
│       │       ├── application.yml
│       │       └── db/migration/V1__init.sql
│       └── test/
│
├── fraud-rule-engine/                  # Service 2
│   ├── Dockerfile
│   ├── docker-compose.yml
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/fintech/fraud/
│       │   │   ├── controller/
│       │   │   ├── service/
│       │   │   ├── rule/               # Strategy pattern rule implementations
│       │   │   ├── repository/
│       │   │   ├── model/
│       │   │   ├── dto/
│       │   │   └── config/             # FraudRulesProperties, JacksonConfig
│       │   └── resources/
│       │       ├── application.yml
│       │       └── db/migration/V1__init.sql
│       └── test/                       # Unit + @WebMvcTest + @SpringBootTest suites
│
└── secure-file-delivery/               # Service 3
    ├── Dockerfile
    ├── docker-compose.yml
    ├── pom.xml
    └── src/
        ├── main/
        │   ├── java/com/fintech/delivery/
        │   │   ├── controller/
        │   │   ├── service/            # StatementService, StorageService, TokenService
        │   │   ├── repository/
        │   │   ├── model/
        │   │   ├── dto/
        │   │   └── config/             # DeliveryProperties
        │   └── resources/
        │       ├── application.yml
        │       └── db/migration/V1__init.sql
        └── test/
```

---

## ✅ Prerequisites

| Tool | Minimum Version | Check |
|---|---|---|
| **Java (JDK)** | 17 | `java -version` |
| **Maven** | 3.9+ | `mvn -version` |
| **Docker Desktop** | 24+ | `docker --version` |
| **Docker Compose** | 2.x (v2 CLI) | `docker compose version` |

> **Apple Silicon (M1/M2/M3) users:** Docker Desktop with Rosetta 2 emulation enabled is required. The Dockerfiles target `linux/amd64` — this is handled automatically.

---

## 🚀 Quick Start (Docker)

This is the recommended way to run the entire platform. One command starts all 3 services and their 3 databases.

```bash
# 1. Clone the repository
git clone https://github.com/<your-username>/aegisfin.git
cd aegisfin

# 2. Build images and start all services
docker compose up --build
```

Wait for all services to report healthy (approximately 60–90 seconds on first run while Maven downloads dependencies).

You will see output similar to:
```
transaction-aggregation-api  | Started TransactionAggregationApplication in 4.2 seconds
fraud-rule-engine            | Started FraudRuleEngineApplication in 4.5 seconds
secure-file-delivery         | Started SecureFileDeliveryApplication in 4.1 seconds
```

**Verify all services are up:**
```bash
curl -s http://localhost:8080/actuator/health | python3 -m json.tool
curl -s http://localhost:8081/actuator/health | python3 -m json.tool
curl -s http://localhost:8082/actuator/health | python3 -m json.tool
```

All three should return `"status": "UP"`.

**Stop all services:**
```bash
docker compose down
```

**Stop and remove all data volumes:**
```bash
docker compose down -v
```

---

## 🔧 Running Individual Services

Each service has its own `docker-compose.yml` for isolated development:

```bash
# Run only the Transaction Aggregation API + its database
cd transaction-aggregation-api
docker compose up --build

# Run only the Fraud Rule Engine + its database
cd fraud-rule-engine
docker compose up --build

# Run only the Secure File Delivery + its database
cd secure-file-delivery
docker compose up --build
```

### Running locally without Docker (requires PostgreSQL on the host)

Ensure PostgreSQL is running locally, then:

```bash
# Transaction Aggregation API (expects PostgreSQL on localhost:5432)
cd transaction-aggregation-api
mvn spring-boot:run

# Fraud Rule Engine (expects PostgreSQL on localhost:5433)
cd fraud-rule-engine
mvn spring-boot:run

# Secure File Delivery (expects PostgreSQL on localhost:5434)
cd secure-file-delivery
mvn spring-boot:run
```

Override the database URL if your PostgreSQL setup differs:
```bash
DATABASE_URL=jdbc:postgresql://localhost:5432/mydb mvn spring-boot:run
```

---

## 🔨 Building from Source

Build all services without running tests:
```bash
# From each service directory:
mvn package -DskipTests

# The JAR will be at:
# target/<service-name>-1.0.0.jar
```

Build with tests:
```bash
mvn package
```

Build a single service Docker image manually:
```bash
cd fraud-rule-engine
docker build --platform linux/amd64 -t fraud-rule-engine:local .
```

---

## 🧪 Running Tests

Each service has a full test suite using JUnit 5, Mockito, `@WebMvcTest`, and `@SpringBootTest` with an H2 in-memory database (no external database required).

```bash
# Run all tests in a service
cd fraud-rule-engine
mvn test

# Run tests with coverage report (JaCoCo)
mvn verify

# Run a specific test class
mvn test -Dtest=RuleEngineServiceUnitTest

# Run all tests in all services from root
for dir in transaction-aggregation-api fraud-rule-engine secure-file-delivery; do
  echo "=== Testing $dir ==="
  (cd "$dir" && mvn test -q)
done
```

Test coverage reports are generated at:
```
<service>/target/site/jacoco/index.html
```

---

## 📡 API Reference & Testing

> All examples use `curl`. Replace UUIDs shown in responses with real values from your environment.

---

### Service 1 — Transaction Aggregation API (Port 8080)

#### Step 1: Seed data from mock sources

Syncs transactions from three simulated upstream providers (Bank A, Payment Processor B, Card Network C):

```bash
curl -s -X POST http://localhost:8080/api/v1/sync/all \
  -H "Content-Type: application/json" | python3 -m json.tool
```

Expected response:
```json
{
  "results": [
    { "source": "BANK_A",             "created": 200, "errors": 0 },
    { "source": "PAYMENT_PROCESSOR_B","created": 150, "errors": 0 },
    { "source": "CARD_NETWORK_C",     "created": 100, "errors": 0 }
  ],
  "totalCreated": 450,
  "totalErrors": 0
}
```

#### Step 2: List all customers
```bash
curl -s http://localhost:8080/api/v1/accounts/customers | python3 -m json.tool
```

Seeded customers include: **Alice Johnson**, **Bob Smith**, **Carol Davis** (and their equivalents from other sources).

#### Step 3: List accounts
```bash
curl -s http://localhost:8080/api/v1/accounts | python3 -m json.tool
```

#### Step 4: Browse transactions with filters
```bash
# All transactions (paginated)
curl -s "http://localhost:8080/api/v1/transactions?page=0&pageSize=10" | python3 -m json.tool

# Filter by category
curl -s "http://localhost:8080/api/v1/transactions?category=GROCERIES&pageSize=5" | python3 -m json.tool

# Filter by amount range
curl -s "http://localhost:8080/api/v1/transactions?minAmount=100&maxAmount=500&pageSize=10" | python3 -m json.tool

# Filter by date range
curl -s "http://localhost:8080/api/v1/transactions?startDate=2025-01-01T00:00:00&endDate=2025-12-31T23:59:59" | python3 -m json.tool
```

#### Step 5: Analytics
```bash
# Spending summary by category
curl -s "http://localhost:8080/api/v1/analytics/spending-summary?accountId=<ACCOUNT_UUID>" \
  | python3 -m json.tool

# Monthly income vs. expenditure trends
curl -s "http://localhost:8080/api/v1/analytics/monthly-trends?accountId=<ACCOUNT_UUID>" \
  | python3 -m json.tool

# Top 10 merchants by volume
curl -s "http://localhost:8080/api/v1/analytics/top-merchants?accountId=<ACCOUNT_UUID>&limit=10" \
  | python3 -m json.tool
```

---

### Service 2 — Fraud Rule Engine (Port 8081)

The engine seeds 5 default rules automatically on startup.

#### Step 1: List fraud rules
```bash
curl -s http://localhost:8081/api/v1/fraud/rules | python3 -m json.tool
```

#### Step 2: Evaluate a normal (safe) transaction
```bash
curl -s -X POST http://localhost:8081/api/v1/transactions/evaluate \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId": "TXN-SAFE-001",
    "customerId":    "CUST-001",
    "accountId":     "ACC-001",
    "amount":        45.99,
    "currency":      "USD",
    "merchantName":  "Starbucks",
    "transactionDate": "2025-06-15T10:30:00"
  }' | python3 -m json.tool
```

Expected: `"maxScore": 0.0`, `"alertsCreated": 0`

#### Step 3: Trigger the High Amount rule
```bash
curl -s -X POST http://localhost:8081/api/v1/transactions/evaluate \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId": "TXN-HIGH-001",
    "customerId":    "CUST-001",
    "accountId":     "ACC-001",
    "amount":        15000.00,
    "currency":      "USD",
    "merchantName":  "Electronics Store",
    "transactionDate": "2025-06-15T14:00:00"
  }' | python3 -m json.tool
```

Expected: alert created with HIGH severity.

#### Step 4: Trigger the Round Number rule
```bash
curl -s -X POST http://localhost:8081/api/v1/transactions/evaluate \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId": "TXN-ROUND-001",
    "customerId":    "CUST-002",
    "accountId":     "ACC-002",
    "amount":        2000.00,
    "currency":      "USD",
    "merchantName":  "Casino",
    "transactionDate": "2025-06-15T20:00:00"
  }' | python3 -m json.tool
```

#### Step 5: Trigger the Off-Hours rule
```bash
curl -s -X POST http://localhost:8081/api/v1/transactions/evaluate \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId": "TXN-NIGHT-001",
    "customerId":    "CUST-003",
    "accountId":     "ACC-003",
    "amount":        2500.00,
    "currency":      "USD",
    "merchantName":  "Night Club",
    "transactionDate": "2025-06-15T02:30:00"
  }' | python3 -m json.tool
```

#### Step 6: List generated fraud alerts
```bash
# All alerts
curl -s "http://localhost:8081/api/v1/fraud/alerts?page=0&pageSize=10" | python3 -m json.tool

# Filter by severity
curl -s "http://localhost:8081/api/v1/fraud/alerts?severity=HIGH" | python3 -m json.tool

# Filter by status
curl -s "http://localhost:8081/api/v1/fraud/alerts?status=OPEN" | python3 -m json.tool
```

#### Step 7: View fraud statistics
```bash
curl -s http://localhost:8081/api/v1/fraud/alerts/stats | python3 -m json.tool
```

Expected response:
```json
{
  "totalAlerts": 2,
  "openAlerts": 2,
  "confirmedFraud": 0,
  "falsePositives": 0,
  "fraudRate": 0.0,
  "alertsBySeverity": { "HIGH": 2 },
  "alertsByRuleType": { "HIGH_AMOUNT": 1, "ROUND_NUMBER": 1 }
}
```

#### Step 8: Review an alert
```bash
# Replace <ALERT_UUID> with an ID from the list above
curl -s -X PUT "http://localhost:8081/api/v1/fraud/alerts/<ALERT_UUID>/review" \
  -H "Content-Type: application/json" \
  -d '{
    "status": "CONFIRMED_FRAUD",
    "reviewerNotes": "Verified with customer — transaction is fraudulent."
  }' | python3 -m json.tool
```

#### Step 9: Toggle a rule on/off
```bash
# Disable a rule (replace <RULE_UUID> from the rules list)
curl -s -X PATCH "http://localhost:8081/api/v1/fraud/rules/<RULE_UUID>/disable" | python3 -m json.tool

# Re-enable it
curl -s -X PATCH "http://localhost:8081/api/v1/fraud/rules/<RULE_UUID>/enable" | python3 -m json.tool
```

---

### Service 3 — Secure File Delivery (Port 8082)

#### Step 1: Upload a PDF statement

```bash
# Create a minimal test PDF if you don't have one
echo "%PDF-1.4 test statement" > test_statement.pdf

curl -s -X POST http://localhost:8082/api/v1/statements \
  -F "file=@test_statement.pdf;type=application/pdf" \
  -F "customerId=CUST-001" \
  -F "accountId=ACC-001" \
  -F "periodType=MONTHLY" \
  -F "periodStart=2025-01-01T00:00:00" \
  -F "periodEnd=2025-01-31T23:59:59" \
  -F "description=January 2025 Statement" | python3 -m json.tool
```

Expected response (HTTP 201):
```json
{
  "id": "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx",
  "customerId": "CUST-001",
  "accountId": "ACC-001",
  "originalFilename": "test_statement.pdf",
  "fileSize": 22,
  "checksum": "sha256-hash-here",
  "periodType": "MONTHLY",
  "status": "ACTIVE",
  "createdAt": "2025-06-15T10:00:00"
}
```

#### Step 2: List uploaded statements
```bash
curl -s "http://localhost:8082/api/v1/statements?customerId=CUST-001" | python3 -m json.tool
```

#### Step 3: Generate a secure download link

```bash
# Replace <STATEMENT_UUID> with the id from Step 1
curl -s -X POST "http://localhost:8082/api/v1/statements/<STATEMENT_UUID>/download-link" \
  -H "Content-Type: application/json" \
  -d '{
    "expiryMinutes": 30,
    "maxDownloads": 3
  }' | python3 -m json.tool
```

Expected response:
```json
{
  "downloadUrl": "http://localhost:8082/api/v1/download/eyJhbGci...",
  "expiresAt": "2025-06-15T10:30:00",
  "maxDownloads": 3
}
```

#### Step 4: Download the file using the token
```bash
# Paste the full downloadUrl from Step 3
curl -s -OJ "http://localhost:8082/api/v1/download/<JWT_TOKEN>"

# Or save to a specific filename
curl -s "http://localhost:8082/api/v1/download/<JWT_TOKEN>" -o downloaded_statement.pdf
```

The response includes headers:
```
Content-Disposition: attachment; filename="test_statement.pdf"
Content-Type: application/pdf
Cache-Control: no-store
```

#### Step 5: Verify token enforcement
```bash
# Attempt a 4th download on a token with maxDownloads=3 — returns 400
curl -v "http://localhost:8082/api/v1/download/<JWT_TOKEN>"
```

#### Step 6: Soft-delete a statement
```bash
curl -s -X DELETE "http://localhost:8082/api/v1/statements/<STATEMENT_UUID>" | python3 -m json.tool
```

---

## 📖 Swagger / OpenAPI Docs

Interactive API documentation is available on every service while it is running:

| Service | Swagger UI | OpenAPI JSON |
|---|---|---|
| Transaction Aggregation | http://localhost:8080/swagger-ui.html | http://localhost:8080/api-docs |
| Fraud Rule Engine | http://localhost:8081/swagger-ui.html | http://localhost:8081/api-docs |
| Secure File Delivery | http://localhost:8082/swagger-ui.html | http://localhost:8082/api-docs |

---

## ⚙️ Environment Variables

All configuration is externalised and can be overridden at runtime. Defaults are suitable for local development.

### Common (all services)

| Variable | Default | Description |
|---|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:<port>/<db>` | Full JDBC connection URL |
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `password` | Database password |
| `SHOW_SQL` | `false` | Set to `true` to log all Hibernate SQL |

### Fraud Rule Engine only

| Variable | Default | Description |
|---|---|---|
| `HIGH_AMOUNT_THRESHOLD` | `10000.0` | Absolute value that triggers the High Amount rule |
| `VELOCITY_WINDOW_MINUTES` | `60` | Rolling window (minutes) for transaction counting |
| `VELOCITY_MAX_TRANSACTIONS` | `10` | Max transactions in window before alert |
| `ROUND_NUMBER_THRESHOLD` | `500.0` | Minimum amount eligible for round-number check |
| `OFF_HOURS_START` | `0` | Start hour for off-hours window (24 h) |
| `OFF_HOURS_END` | `5` | End hour for off-hours window (exclusive) |
| `OFF_HOURS_AMOUNT_THRESHOLD` | `1000.0` | Minimum amount to trigger off-hours rule |
| `DUPLICATE_WINDOW_MINUTES` | `5` | Lookback window for duplicate detection |
| `SCORE_FLAG_THRESHOLD` | `50.0` | Minimum score to create a fraud alert |

### Secure File Delivery only

| Variable | Default | Description |
|---|---|---|
| `STORAGE_PATH` | `/app/storage` | Root directory for uploaded PDF files |
| `TOKEN_SECRET` | `change-me-in-production-...` | JWT signing secret (min 32 chars — **change this in production**) |
| `DEFAULT_EXPIRY_MINUTES` | `60` | Default token lifetime in minutes |
| `MAX_EXPIRY_MINUTES` | `1440` | Maximum allowed token lifetime (24 hours) |

### Overriding via Docker Compose

```yaml
# In docker-compose.yml, under the service's environment section:
environment:
  HIGH_AMOUNT_THRESHOLD: "5000.0"
  SCORE_FLAG_THRESHOLD: "40.0"
  TOKEN_SECRET: "your-super-secret-key-at-least-32-chars"
```

---

## 💓 Health Checks

Spring Boot Actuator exposes health endpoints on all services:

```bash
# Full health details (includes database connectivity)
curl -s http://localhost:8080/actuator/health | python3 -m json.tool
curl -s http://localhost:8081/actuator/health | python3 -m json.tool
curl -s http://localhost:8082/actuator/health | python3 -m json.tool

# Application metrics
curl -s http://localhost:8080/actuator/metrics | python3 -m json.tool

# Specific metric (e.g., JVM memory)
curl -s http://localhost:8081/actuator/metrics/jvm.memory.used | python3 -m json.tool
```

Docker Compose automatically uses these endpoints to determine service health before starting dependents.

---

## 🛠️ Troubleshooting

### Services fail to start — `Connection refused` to PostgreSQL

**Cause:** Running a service container directly (e.g., from IntelliJ's "Run Dockerfile" button) instead of via `docker compose up`.

**Fix:** Always use Docker Compose so the database container starts alongside the application:
```bash
docker compose up --build
```

### Port already in use

```bash
# Find what is using port 8081
lsof -i :8081

# Or change the host port in docker-compose.yml:
ports:
  - "8091:8081"   # map host 8091 → container 8081
```

### Build fails on Apple Silicon (ARM64) — `no match for platform in manifest`

All Dockerfiles include `--platform=linux/amd64` on both `FROM` stages. Ensure Docker Desktop has **"Use Rosetta for x86/amd64 emulation"** enabled:

*Docker Desktop → Settings → General → Use Rosetta for x86/amd64 emulation on Apple Silicon*

### Flyway migration error on startup

If you encounter `FlywayException: Found non-empty schema` after changing the migration scripts, reset the database:
```bash
docker compose down -v    # removes all volumes
docker compose up --build # fresh start
```

### Maven dependency download fails behind a proxy

Add proxy settings to `~/.m2/settings.xml`:
```xml
<settings>
  <proxies>
    <proxy>
      <active>true</active>
      <protocol>http</protocol>
      <host>your.proxy.host</host>
      <port>8080</port>
    </proxy>
  </proxies>
</settings>
```

### View container logs

```bash
# All services
docker compose logs -f

# Single service
docker compose logs -f fraud-rule-engine

# Last 100 lines
docker compose logs --tail=100 transaction-aggregation-api
```

---

## 🗂️ Database Schemas

Schemas are managed by Flyway and applied automatically on startup.

| Service | Migration File | Tables Created |
|---|---|---|
| Transaction Aggregation | `V1__init.sql` | `customers`, `accounts`, `transactions` |
| Fraud Rule Engine | `V1__init.sql` | `transaction_records`, `fraud_rules`, `fraud_alerts` |
| Secure File Delivery | `V1__init.sql` | `customers`, `statements`, `download_tokens` |

---

## 🧰 Tech Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java | 17 LTS |
| Framework | Spring Boot | 3.2.3 |
| ORM | Spring Data JPA + Hibernate | Jakarta Persistence 3.x |
| Build | Apache Maven | 3.9.6 |
| Database | PostgreSQL | 16 |
| Migrations | Flyway Core | 9.22.3 |
| Security | JJWT | 0.12.5 |
| API Docs | SpringDoc OpenAPI | 2.3.0 |
| Container | Docker + Docker Compose | multi-stage, linux/amd64 |
| Testing | JUnit 5, Mockito, H2 | Spring Boot Test slice |
| Observability | Spring Boot Actuator | health, info, metrics |

---

## 📄 License

This project is licensed under the [MIT License](LICENSE).

---

<p align="center">
  Built with ☕ Java · 🍃 Spring Boot · 🐘 PostgreSQL · 🐳 Docker
</p>
