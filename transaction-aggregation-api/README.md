# Transaction Aggregation API

A production-grade Spring Boot 3.2.3 / Java 17 REST API that aggregates financial transactions from multiple mock data sources, categorizes them automatically, and exposes analytics endpoints.

## Project Overview

The API ingests transaction data from three mock data sources:

- **Bank A** (`BANK_A`) — Checking account transactions including groceries, dining, utilities, and payroll deposits
- **Payment Processor B** (`PAYMENT_PROCESSOR_B`) — Digital wallet transactions including rideshare, food delivery, travel, and entertainment
- **Card Network C** (`CARD_NETWORK_C`) — Credit card transactions including retail, travel, healthcare, and fitness

Transactions are deduplicated (by `external_id + source`), auto-categorized using MCC codes and keyword matching, and stored in PostgreSQL. The API provides paginated querying, cross-source spending summaries, monthly trend analysis, and top-merchant rankings.

## Architecture

```
┌───────────────────────────────────────────────────────────────┐
│                    REST API  (port 8080)                       │
│                                                               │
│  POST /api/v1/sync/all         ──► SyncService                │
│  POST /api/v1/sync/{source}    ──► SyncService                │
│  GET  /api/v1/transactions     ──► TransactionService         │
│  GET  /api/v1/accounts         ──► AccountRepository          │
│  GET  /api/v1/analytics/*      ──► AggregationService         │
└───────────────────────┬───────────────────────────────────────┘
                        │
          ┌─────────────▼─────────────┐
          │       SyncService          │
          │  (orchestrates ingestion)  │
          └──────┬──────┬──────┬──────┘
                 │      │      │
    ┌────────────▼┐ ┌───▼────────┐ ┌───▼──────────────┐
    │  BankASource│ │PaymentProc │ │ CardNetworkCSource│
    │  (seed=42)  │ │ BSource    │ │   (seed=456)      │
    │  200 txns   │ │(seed=123)  │ │   250 txns        │
    └─────────────┘ │ 150 txns  │ └──────────────────┘
                    └────────────┘
                        │
          ┌─────────────▼─────────────┐
          │   CategorizationService    │
          │  MCC map + keyword match   │
          └─────────────┬─────────────┘
                        │
          ┌─────────────▼─────────────┐
          │       PostgreSQL           │
          │  customers / accounts /    │
          │       transactions         │
          └───────────────────────────┘
```

## Prerequisites

- Java 17 (Temurin or OpenJDK)
- Maven 3.9+
- Docker and Docker Compose (for containerized startup)

## Quick Start with Docker

```bash
# Clone / enter the project
cd transaction-aggregation-api

# Start PostgreSQL + the API
docker-compose up --build

# Wait for the health check to pass, then seed data
curl -X POST http://localhost:8080/api/v1/sync/all
```

The API will be available at `http://localhost:8080`.

## Local Development (without Docker)

1. Start a local PostgreSQL instance and create the database:

```sql
CREATE DATABASE transactions_db;
```

2. Export environment variables (or copy `.env.example` to `.env` and load it):

```bash
export DATABASE_URL=jdbc:postgresql://localhost:5432/transactions_db
export DB_USERNAME=postgres
export DB_PASSWORD=password
export SHOW_SQL=false
```

3. Run the application:

```bash
mvn spring-boot:run
```

## Running Tests

```bash
mvn test
```

Tests use an in-memory H2 database configured in `src/test/resources/application.yml`. Flyway migrations are disabled during tests; JPA creates the schema automatically via `ddl-auto: create-drop`.

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/sync/all` | Sync transactions from all three data sources |
| POST | `/api/v1/sync/{source}` | Sync from a specific source (`BANK_A`, `PAYMENT_PROCESSOR_B`, `CARD_NETWORK_C`) |
| GET | `/api/v1/transactions` | List transactions with filtering and pagination |
| GET | `/api/v1/transactions/{id}` | Get a single transaction by UUID |
| GET | `/api/v1/accounts` | List all accounts |
| GET | `/api/v1/accounts/{id}` | Get account by UUID |
| GET | `/api/v1/accounts/{id}/summary` | Spending summary for a specific account |
| GET | `/api/v1/accounts/customers` | List all customers |
| GET | `/api/v1/analytics/spending-summary` | Global (or per-account) spending summary with category breakdown |
| GET | `/api/v1/analytics/monthly-trends` | Monthly spending and income trends |
| GET | `/api/v1/analytics/top-merchants` | Top merchants ranked by total spend |
| GET | `/actuator/health` | Application health check |
| GET | `/actuator/info` | Application info |
| GET | `/actuator/metrics` | Application metrics |
| GET | `/swagger-ui.html` | Interactive Swagger UI |
| GET | `/api-docs` | OpenAPI 3.0 JSON spec |

### Transaction List Query Parameters

| Parameter | Type | Description |
|-----------|------|-------------|
| `accountId` | UUID | Filter by account UUID |
| `category` | enum | Filter by category (see list below) |
| `source` | enum | Filter by data source (`BANK_A`, `PAYMENT_PROCESSOR_B`, `CARD_NETWORK_C`) |
| `transactionType` | enum | `DEBIT` or `CREDIT` |
| `startDate` | ISO datetime | Transactions on or after this date |
| `endDate` | ISO datetime | Transactions on or before this date |
| `minAmount` | decimal | Minimum transaction amount |
| `maxAmount` | decimal | Maximum transaction amount |
| `page` | int | Page number (1-based, default: 1) |
| `pageSize` | int | Items per page (default: 50, max: 500) |

## Swagger UI

Interactive API documentation is available at:

```
http://localhost:8080/swagger-ui.html
```

## Actuator Health

```
http://localhost:8080/actuator/health
```

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/transactions_db` | Full JDBC connection URL |
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `password` | Database password |
| `SHOW_SQL` | `false` | Log SQL statements to console |

## Transaction Categories

Transactions are automatically categorized using MCC (Merchant Category Code) lookups and keyword matching on merchant name and description:

| Category | Examples |
|----------|---------|
| `GROCERIES` | Walmart, Kroger, Whole Foods, Trader Joe's, Safeway |
| `DINING` | McDonald's, Starbucks, DoorDash, Grubhub, Chipotle |
| `ENTERTAINMENT` | Netflix, Spotify, Hulu, Apple iTunes, Google Play |
| `UTILITIES` | Electric Company, Water Utility, AT&T, Verizon, Comcast |
| `TRAVEL` | Uber, Lyft, Airbnb, Southwest Airlines, Delta, Hilton |
| `HEALTHCARE` | Walgreens, CVS Pharmacy, Mayo Clinic, hospitals, clinics |
| `SHOPPING` | Amazon, Best Buy, Home Depot, IKEA, Target, Nordstrom |
| `FUEL` | Shell, Exxon, Chevron, BP Gas |
| `FINANCE` | PayPal, Venmo, wire transfers, direct deposits |
| `EDUCATION` | (reserved for future keyword expansion) |
| `OTHER` | Anything not matched by MCC or keyword rules |

## Example curl Commands

### Sync all data sources

```bash
curl -X POST http://localhost:8080/api/v1/sync/all | jq .
```

### Sync a specific source

```bash
curl -X POST http://localhost:8080/api/v1/sync/BANK_A | jq .
```

### List transactions (first page, 10 per page)

```bash
curl "http://localhost:8080/api/v1/transactions?page=1&pageSize=10" | jq .
```

### Filter transactions by category

```bash
curl "http://localhost:8080/api/v1/transactions?category=DINING&pageSize=20" | jq .
```

### Filter transactions by source and amount range

```bash
curl "http://localhost:8080/api/v1/transactions?source=BANK_A&minAmount=50&maxAmount=500" | jq .
```

### Filter by date range

```bash
curl "http://localhost:8080/api/v1/transactions?startDate=2025-12-01T00:00:00&endDate=2025-12-31T23:59:59" | jq .
```

### Get a specific transaction

```bash
curl "http://localhost:8080/api/v1/transactions/<uuid>" | jq .
```

### List all accounts

```bash
curl http://localhost:8080/api/v1/accounts | jq .
```

### Get spending summary (global)

```bash
curl http://localhost:8080/api/v1/analytics/spending-summary | jq .
```

### Get spending summary for a specific account

```bash
curl "http://localhost:8080/api/v1/analytics/spending-summary?accountId=<uuid>" | jq .
```

### Get monthly trends

```bash
curl http://localhost:8080/api/v1/analytics/monthly-trends | jq .
```

### Get top 5 merchants

```bash
curl "http://localhost:8080/api/v1/analytics/top-merchants?limit=5" | jq .
```

### Health check

```bash
curl http://localhost:8080/actuator/health | jq .
```
