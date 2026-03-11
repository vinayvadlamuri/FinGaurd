# Fraud Rule Engine Service

A production-grade Spring Boot 3.2.3 microservice that evaluates financial transactions against configurable fraud detection rules using the **Strategy Pattern**. Each rule is an independent Spring bean implementing a common interface, making it trivial to add, disable, or tune rules without touching core logic.

---

## Overview

The engine receives a transaction payload, runs it through all active rule strategies in parallel (conceptually), and persists any triggered fraud alerts to PostgreSQL. Reviewers can query and update alert status through a REST API.

**Technology Stack**
- Java 17, Spring Boot 3.2.3
- Spring Data JPA + Hibernate (PostgreSQL dialect)
- Flyway for schema migrations
- Lombok for boilerplate reduction
- SpringDoc / Swagger UI for API documentation
- H2 in-memory database for tests

---

## Built-in Fraud Rules

| Name | RuleType | Severity | Trigger Condition |
|---|---|---|---|
| High Amount Transaction | `HIGH_AMOUNT` | HIGH | Amount >= $10,000, or amount is 5x the account's 24-hour average and > $1,000 |
| Transaction Velocity | `VELOCITY` | HIGH | More than 10 transactions by the same account within a 60-minute window |
| Suspicious Round Amount | `ROUND_NUMBER` | LOW | Amount is an exact multiple of $1,000 (>= $1,000) or $100 (>= $500) |
| Off-Hours High Value | `OFF_HOURS` | MEDIUM | Amount >= $1,000 and transaction occurs between 00:00 and 04:59 |
| Duplicate Transaction | `DUPLICATE` | CRITICAL | Same amount and merchant appear again for the same account within 5 minutes |

---

## Alert Lifecycle

```
OPEN --> UNDER_REVIEW --> CONFIRMED_FRAUD
                    \--> FALSE_POSITIVE
                    \--> RESOLVED
```

Alerts are created with status `OPEN`. Analysts use the review endpoint to transition them to any target status, optionally adding reviewer notes. A `reviewed_at` timestamp is recorded on every status change.

---

## Prerequisites

- Java 17+
- Maven 3.9+
- Docker and Docker Compose (for local PostgreSQL)

---

## Docker Quick Start

Start the full stack (PostgreSQL on port 5433 + API on port 8081):

```bash
cd fraud-rule-engine
docker compose up --build
```

The service waits for the database health check before starting. On first boot, Flyway runs `V1__init.sql` and the `AppStartupRunner` seeds the five default fraud rules.

To stop:
```bash
docker compose down
```

To also remove the PostgreSQL volume:
```bash
docker compose down -v
```

---

## Running Locally (without Docker)

1. Start a PostgreSQL 16 instance (or use the Docker Compose `db` service alone):
   ```bash
   docker compose up db -d
   ```

2. Copy `.env.example` to `.env` and adjust values if needed.

3. Run the application:
   ```bash
   mvn spring-boot:run
   ```

The API is available at `http://localhost:8081`.

---

## Running Tests

Unit tests use H2 in-memory database and do not require a running PostgreSQL instance:

```bash
mvn test
```

Test coverage includes:
- `HighAmountRuleTest` — threshold breach and anomaly above account average
- `VelocityRuleTest` — within-limit and over-limit transaction counts
- `DuplicateRuleTest` — no duplicate and exact duplicate detection
- `FraudRuleEngineApplicationTests` — Spring context loads successfully

---

## API Endpoints

### Transaction Evaluation

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/transactions/evaluate` | Evaluate a transaction against all active rules |

### Fraud Alerts

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/v1/fraud/alerts` | List alerts (filterable by status, severity, customerId, accountId, date range) |
| `GET` | `/api/v1/fraud/alerts/stats` | Aggregate statistics |
| `GET` | `/api/v1/fraud/alerts/{id}` | Get alert by ID |
| `PUT` | `/api/v1/fraud/alerts/{id}/review` | Update alert status and add reviewer notes |

### Fraud Rules

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/v1/fraud/rules` | List all rules |
| `GET` | `/api/v1/fraud/rules/{id}` | Get rule by ID |
| `POST` | `/api/v1/fraud/rules` | Create a custom rule record |
| `PATCH` | `/api/v1/fraud/rules/{id}/enable` | Enable a rule |
| `PATCH` | `/api/v1/fraud/rules/{id}/disable` | Disable a rule |

### Actuator

| Path | Description |
|---|---|
| `/actuator/health` | Health check |
| `/actuator/metrics` | Metrics |

---

## Example Curl Commands

### Evaluate a transaction

```bash
curl -s -X POST http://localhost:8081/api/v1/transactions/evaluate \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId": "TXN-001",
    "customerId": "CUST-42",
    "accountId": "ACC-99",
    "amount": 15000.00,
    "currency": "USD",
    "merchantName": "Luxury Goods Inc",
    "merchantCategory": "RETAIL",
    "transactionDate": "2024-06-15T02:30:00"
  }' | jq .
```

### List open alerts for a customer

```bash
curl -s "http://localhost:8081/api/v1/fraud/alerts?status=OPEN&customerId=CUST-42&page=1&pageSize=20" | jq .
```

### Review an alert

```bash
curl -s -X PUT http://localhost:8081/api/v1/fraud/alerts/{ALERT_UUID}/review \
  -H "Content-Type: application/json" \
  -d '{
    "status": "CONFIRMED_FRAUD",
    "reviewerNotes": "Verified with customer — card was compromised."
  }' | jq .
```

### Get fraud statistics

```bash
curl -s http://localhost:8081/api/v1/fraud/alerts/stats | jq .
```

---

## Configuring Rule Thresholds via Environment Variables

All thresholds are externalized and can be tuned without code changes:

| Environment Variable | Default | Description |
|---|---|---|
| `HIGH_AMOUNT_THRESHOLD` | `10000.0` | USD amount above which a transaction is flagged |
| `VELOCITY_WINDOW_MINUTES` | `60` | Time window (minutes) for velocity counting |
| `VELOCITY_MAX_TRANSACTIONS` | `10` | Max allowed transactions within the velocity window |
| `ROUND_NUMBER_THRESHOLD` | `500.0` | Minimum amount for round-number rule to apply |
| `OFF_HOURS_START` | `0` | Off-hours window start (hour, 0-23) |
| `OFF_HOURS_END` | `5` | Off-hours window end (exclusive, hour, 0-23) |
| `OFF_HOURS_AMOUNT_THRESHOLD` | `1000.0` | Minimum amount for off-hours rule to trigger |
| `DUPLICATE_WINDOW_MINUTES` | `5` | Time window (minutes) to detect duplicate transactions |
| `SCORE_FLAG_THRESHOLD` | `50.0` | Minimum rule score required to create a fraud alert |

These can be set in a `.env` file (see `.env.example`), as Docker Compose environment entries, or as JVM system properties (`-DHIGH_AMOUNT_THRESHOLD=5000`).

---

## Swagger UI

Interactive API documentation is available at:

```
http://localhost:8081/swagger-ui.html
```

OpenAPI JSON spec:
```
http://localhost:8081/api-docs
```

---

## Adding a New Rule

1. Create a new class implementing `FraudRuleStrategy` and annotate it with `@Component`.
2. Implement `getRuleType()`, `getRuleName()`, and `evaluate(RuleContext)`.
3. Add the corresponding `RuleType` enum value if needed.
4. (Optional) Add a seed entry in `RuleManagementService.seedDefaultRules()`.

The engine auto-discovers all `FraudRuleStrategy` beans via Spring's `List<FraudRuleStrategy>` injection — no additional wiring required.

---

## Project Structure

```
fraud-rule-engine/
├── src/main/java/com/fintech/fraud/
│   ├── FraudRuleEngineApplication.java
│   ├── config/
│   │   ├── AppStartupRunner.java
│   │   ├── FraudRulesProperties.java
│   │   └── JacksonConfig.java
│   ├── controller/
│   │   ├── EvaluationController.java
│   │   ├── FraudAlertController.java
│   │   └── FraudRuleController.java
│   ├── dto/
│   │   ├── AlertReviewRequest.java
│   │   ├── EvaluationResult.java
│   │   ├── FraudAlertResponse.java
│   │   ├── FraudRuleCreateRequest.java
│   │   ├── FraudRuleResponse.java
│   │   ├── FraudStatsResponse.java
│   │   ├── RuleResult.java
│   │   └── TransactionInput.java
│   ├── exception/
│   │   └── GlobalExceptionHandler.java
│   ├── model/
│   │   ├── FraudAlert.java
│   │   ├── FraudRule.java
│   │   ├── TransactionRecord.java
│   │   └── enums/
│   │       ├── AlertStatus.java
│   │       ├── FraudSeverity.java
│   │       └── RuleType.java
│   ├── repository/
│   │   ├── FraudAlertRepository.java
│   │   ├── FraudRuleRepository.java
│   │   └── TransactionRecordRepository.java
│   ├── rules/
│   │   ├── DuplicateTransactionRule.java
│   │   ├── FraudRuleStrategy.java   (interface)
│   │   ├── HighAmountRule.java
│   │   ├── OffHoursRule.java
│   │   ├── RoundNumberRule.java
│   │   ├── RuleContext.java
│   │   └── VelocityRule.java
│   └── service/
│       ├── AlertService.java
│       ├── RuleEngineService.java
│       └── RuleManagementService.java
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/
│       └── V1__init.sql
├── src/test/
│   ├── java/com/fintech/fraud/
│   │   ├── FraudRuleEngineApplicationTests.java
│   │   └── rules/
│   │       ├── DuplicateRuleTest.java
│   │       ├── HighAmountRuleTest.java
│   │       └── VelocityRuleTest.java
│   └── resources/
│       └── application.yml
├── .env.example
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```
