# LedgerPK

![CI](https://github.com/muhammad-naeem-dev/ledgerpk/actions/workflows/ci.yml/badge.svg)

A digital wallet backend built on a double-entry ledger, in the style of Pakistani mobile wallets.
Users sign up with a phone number, receive top-ups, send money to each other and see a passbook.
**Mock money only. This is a learning and portfolio project, not a real payment system.**

## What it does

- Sign up and log in with a phone number. Passwords are hashed with BCrypt and requests carry a signed JWT.
- Every wallet balance comes from a double-entry ledger. Each posting has equal debits and credits, and entries are never changed.
- Transfers and top-ups take an `Idempotency-Key`, so a retried request never moves money twice.
- Parallel transfers cannot overdraw a wallet. Accounts are locked in a fixed order, so postings do not deadlock.
- Admins can top up, freeze and unfreeze wallets. Each admin action is stored for audit.
- A reconciliation job runs every night and checks that every balance equals the sum of its entries.
- The passbook uses cursor pagination.

## Architecture

One Spring Boot application split into modules. Spring Modulith checks the module boundaries in a test,
and each module's `internal` package is hidden from the others.

```mermaid
flowchart LR
    client["Client / Swagger UI"]
    subgraph app["LedgerPK (Spring Boot)"]
        user["user: signup, login, profile, passbook"]
        transfer["transfer: idempotent transfers"]
        admin["admin: top-up, freeze, reconciliation"]
        security["security: JWT"]
        ledger["ledger: double-entry postings"]
    end
    db[("PostgreSQL 18")]
    client --> user
    client --> transfer
    client --> admin
    user --> ledger
    transfer --> ledger
    admin --> ledger
    user --> security
    ledger --> db
```

### How a transfer is recorded

Ali sends Rs 200 (20000 paisa) to Sara. One ledger transaction with two entries:

| Account     | Debit | Credit |
|-------------|------:|-------:|
| Ali wallet  | 20000 |        |
| Sara wallet |       |  20000 |

A user wallet is credit-normal, so its balance is credits minus debits and may never go below zero.

## Design decisions

- **Balances as counters, proven by entries.** Each account keeps `posted_debits` and `posted_credits` so a balance read is one row. The nightly reconciliation compares these counters with the entries, and also checks that every transaction is balanced.
- **Pessimistic locking.** A posting locks its accounts with `SELECT ... FOR UPDATE`, sorted by id. A test sends ten Rs 100 transfers at once from a Rs 500 wallet; exactly five succeed.
- **Idempotency.** The key, a hash of the request and the result are stored together. A retry gets the stored result. The same key with a different request gets `409`. The key is claimed before money moves, so two copies of one request cannot both succeed.
- **Rejections are data.** A transfer refused for `INSUFFICIENT_FUNDS` or `ACCOUNT_FROZEN` is stored as `REJECTED`, and a retry gets the same answer. Errors follow RFC 9457 problem details with a stable `code` field.

### A bug the tests caught

The first version of the transfer flow passed every single-request test but failed the parallel test: all ten transfers
succeeded from a Rs 500 wallet. The transfer service had already loaded the wallet into the JPA persistence context,
and after `SELECT ... FOR UPDATE` acquired the lock, Hibernate returned that stale copy instead of the fresh row.
The fix refreshes each account after locking it. Reconciliation would have reported the resulting mismatch the same night.

## Tech stack

Java 25, Spring Boot 4.2, Spring Security (OAuth2 resource server, HS256 JWT), Spring Data JPA / Hibernate 7,
Spring Modulith, PostgreSQL 18, Flyway, springdoc-openapi, JUnit 5, AssertJ, Testcontainers, GitHub Actions.

## API

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| POST | `/api/v1/auth/signup` | anyone | Create a user and an empty wallet |
| POST | `/api/v1/auth/login` | anyone | Get an access token |
| GET | `/api/v1/me` | user | Profile and balance |
| GET | `/api/v1/me/transactions` | user | Passbook, newest first (`limit`, `cursor`) |
| POST | `/api/v1/transfers` | user | Send money (`Idempotency-Key`: UUID) |
| POST | `/api/v1/admin/topups` | admin | Add mock money (`Idempotency-Key`) |
| POST | `/api/v1/admin/wallets/freeze` and `/unfreeze` | admin | Change wallet status, with a reason |
| GET | `/api/v1/admin/reconciliation` | admin | Check the books now |

Interactive docs: `http://localhost:8080/swagger-ui.html`

## Run it locally

You need Java 25 and Docker.

```bash
docker compose up -d          # PostgreSQL on port 5432
./mvnw spring-boot:run        # on Windows: .\mvnw.cmd spring-boot:run
```

Flyway creates the schema on first start. To make an admin, sign up normally and then run:

```sql
UPDATE users SET role = 'ADMIN' WHERE phone = '+923000000001';
```

Run all tests (Testcontainers starts its own PostgreSQL):

```bash
./mvnw verify
```

The JWT secret in `application.properties` is for development only. Set `JWT_SECRET` in any other environment.

## Roadmap

- Outbox events and Kafka for notifications
- React + TypeScript frontend
- A read-only assistant that answers questions about a user's own transactions