# Secure File Statement Delivery

A production-grade Spring Boot 3.2.3 service for securely storing PDF financial statements and issuing time-limited, signed download tokens. Built for fintech environments where auditability, integrity, and least-privilege file access are mandatory.

---

## 1. Project Overview and Security Model

The service implements a two-phase delivery model:

1. **Upload phase** — Administrators upload PDF statements via a multipart endpoint. The file is persisted to a local directory tree partitioned by sanitized customer ID. A SHA-256 checksum is computed on-the-fly during ingestion and stored alongside the file metadata.
2. **Token issuance phase** — A caller requests a signed download link for a specific statement. The service mints a short-lived JJWT (HS256) containing the statement ID, customer ID, and a download-count ceiling. The raw JWT is **never** stored; only its SHA-256 hash is persisted in `download_tokens`.
3. **Download phase** — The consumer presents the token in the URL path. The service recomputes the hash, looks up the record, checks expiry and remaining download count, increments the counter, and streams the file. Once the counter reaches `max_downloads` the record is marked used and subsequent calls return HTTP 410 Gone.

---

## 2. Security Controls

| Control | Implementation |
|---|---|
| JWT signing | HS256 via JJWT 0.12.5; key padded to minimum 32 bytes |
| Token storage | SHA-256 hash of raw JWT stored in DB — raw token never persisted |
| Token expiry | Configurable per request (1–1440 min); JWT `exp` claim + DB `expires_at` double-checked |
| Download count limit | Configurable per request (1–10); atomic counter in `download_tokens` |
| Path traversal prevention | Customer ID sanitised to `[a-zA-Z0-9\-_]` before use as directory name |
| File type enforcement | Upload endpoint rejects any `Content-Type` other than `application/pdf` |
| File integrity | SHA-256 checksum computed at upload and stored; available for verification |
| Soft deletes | Statements are marked `DELETED`, never hard-deleted from DB (file removed from disk) |
| No raw JWT in DB | Only `token_hash` column exists; rainbow-table attack on DB is infeasible |
| Cache control headers | Download responses carry `no-store, no-cache, must-revalidate` and `Pragma: no-cache` |

---

## 3. Prerequisites

- Java 17+
- Maven 3.9+
- Docker and Docker Compose (for the full stack)
- PostgreSQL 16 (or use Docker Compose)

---

## 4. Docker Quick Start

```bash
# Clone / navigate to the project
cd /Users/vinayvadlamuri/IdeaProjects/Project001/secure-file-delivery

# Copy and optionally edit environment variables
cp .env.example .env

# Start PostgreSQL and the API
docker compose up --build

# API is available at http://localhost:8082
# Swagger UI: http://localhost:8082/swagger-ui.html
```

---

## 5. Running Tests

```bash
mvn test
```

Tests use an in-memory H2 database (PostgreSQL compatibility mode) with Flyway disabled; schema is created by Hibernate's `create-drop` strategy. No external services are required.

---

## 6. API Endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/statements` | Upload a PDF statement (multipart/form-data) |
| `GET` | `/api/v1/statements` | List statements with optional filters and pagination |
| `GET` | `/api/v1/statements/{id}` | Get statement metadata by UUID |
| `POST` | `/api/v1/statements/{id}/download-link` | Issue a signed, time-limited download token |
| `DELETE` | `/api/v1/statements/{id}` | Soft-delete a statement (marks DELETED, removes file) |
| `GET` | `/api/v1/download/{token}` | Download the PDF using a valid token |
| `GET` | `/actuator/health` | Health check |
| `GET` | `/actuator/metrics` | Metrics |
| `GET` | `/swagger-ui.html` | Swagger UI |
| `GET` | `/api-docs` | OpenAPI JSON |

---

## 7. Full Workflow Example (curl)

### Step 1 — Upload a PDF

```bash
curl -s -X POST http://localhost:8082/api/v1/statements \
  -F "file=@/tmp/january-statement.pdf;type=application/pdf" \
  -F "customerId=CUST-001" \
  -F "accountId=ACC-001" \
  -F "periodType=MONTHLY" \
  -F "periodStart=2024-01-01T00:00:00" \
  -F "periodEnd=2024-01-31T23:59:59" \
  -F "description=January 2024 Statement" | jq .
```

Example response:
```json
{
  "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "customerId": "CUST-001",
  "accountId": "ACC-001",
  "originalFilename": "january-statement.pdf",
  "fileSize": 204800,
  "contentType": "application/pdf",
  "checksum": "e3b0c44298fc1c149afb...",
  "periodType": "MONTHLY",
  "periodStart": "2024-01-01T00:00:00",
  "periodEnd": "2024-01-31T23:59:59",
  "status": "ACTIVE",
  "description": "January 2024 Statement",
  "createdAt": "2024-03-09T10:00:00",
  "updatedAt": "2024-03-09T10:00:00"
}
```

### Step 2 — Generate a Download Link (max 2 downloads, 30-minute expiry)

```bash
STMT_ID="3fa85f64-5717-4562-b3fc-2c963f66afa6"

curl -s -X POST \
  "http://localhost:8082/api/v1/statements/${STMT_ID}/download-link?customerId=CUST-001" \
  -H "Content-Type: application/json" \
  -d '{"expiryMinutes": 30, "maxDownloads": 2}' | jq .
```

Example response:
```json
{
  "statementId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "downloadUrl": "http://localhost:8082/api/v1/download/eyJhbGciOiJIUzI1...",
  "expiresAt": "2024-03-09T10:30:00",
  "maxDownloads": 2,
  "token": "eyJhbGciOiJIUzI1..."
}
```

### Step 3 — Download the File (first use)

```bash
TOKEN="eyJhbGciOiJIUzI1..."

curl -OJ "http://localhost:8082/api/v1/download/${TOKEN}"
# Saves as january-statement.pdf with Content-Disposition header
```

### Step 4 — Download Again (second use — allowed because maxDownloads=2)

```bash
curl -OJ "http://localhost:8082/api/v1/download/${TOKEN}"
# HTTP 200 — downloads successfully
```

### Step 5 — Third Attempt Returns 410 Gone

```bash
curl -i "http://localhost:8082/api/v1/download/${TOKEN}"
# HTTP 410 Gone
# {"type":"/errors/410","title":"Gone","detail":"Download link has been exhausted",...}
```

### List Statements for a Customer

```bash
curl -s "http://localhost:8082/api/v1/statements?customerId=CUST-001&page=1&pageSize=20" | jq .
```

### Soft-Delete a Statement

```bash
curl -X DELETE \
  "http://localhost:8082/api/v1/statements/${STMT_ID}?customerId=CUST-001"
# HTTP 204 No Content
```

---

## 8. Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5434/statements_db` | JDBC connection URL |
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `password` | Database password |
| `STORAGE_PATH` | `./storage` | Root directory for uploaded PDF files |
| `TOKEN_SECRET` | `change-me-in-production-use-32-chars-minimum` | HMAC-SHA256 signing secret (minimum 32 chars) |
| `DEFAULT_EXPIRY_MINUTES` | `60` | Default token expiry if not specified |
| `MAX_EXPIRY_MINUTES` | `1440` | Maximum allowed token expiry (24 hours) |
| `MAX_FILE_SIZE` | `50MB` | Maximum upload size (multipart limit) |
| `SHOW_SQL` | `false` | Log SQL statements to console |

---

## 9. Swagger UI

Once the service is running, the interactive API documentation is available at:

```
http://localhost:8082/swagger-ui.html
```

The raw OpenAPI JSON is at:

```
http://localhost:8082/api-docs
```

---

## 10. Production Security Checklist

- [ ] Replace `TOKEN_SECRET` with a cryptographically random string of at least 64 characters (use `openssl rand -hex 64`)
- [ ] Store all secrets in a secrets manager (AWS Secrets Manager, HashiCorp Vault, etc.) — never in environment files committed to source control
- [ ] Replace `DB_PASSWORD` with a strong, unique credential; restrict the DB user to the minimum required privileges
- [ ] Enable TLS on the server and set `server.ssl.*` properties, or terminate TLS at a reverse proxy (nginx, ALB)
- [ ] Add authentication (OAuth2 / JWT bearer) to the upload and download-link generation endpoints to prevent unauthorised use
- [ ] Set `STORAGE_PATH` to a volume outside the application container with appropriate filesystem permissions (mode 700)
- [ ] Enable rate limiting on the download endpoint to prevent token enumeration or brute force
- [ ] Configure structured JSON logging and ship logs to a SIEM or log aggregator
- [ ] Review `management.endpoints.web.exposure.include` — restrict to `health` only in externally reachable environments
- [ ] Add a CORS policy (`spring.mvc.cors` or a `CorsConfigurationSource` bean) if serving browser clients
- [ ] Run the container as a non-root user (already enforced in the provided Dockerfile via `spring:spring`)
- [ ] Scan the Docker image for CVEs with `docker scout` or Trivy before deploying to production
- [ ] Set `server.error.include-stacktrace: never` and `server.error.include-exception: false` in production `application.yml`
- [ ] Implement a background job to purge expired `download_tokens` rows and reclaim disk space for deleted statements
- [ ] Enable PostgreSQL connection SSL (`?ssl=true&sslmode=require` in `DATABASE_URL`)
