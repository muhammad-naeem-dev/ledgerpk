# LedgerPK

![CI](https://github.com/muhammad-naeem-dev/ledgerpk/actions/workflows/ci.yml/badge.svg)

A digital wallet backend built on a double-entry ledger, in the style of Pakistani mobile wallets.
Users sign up with a phone number, receive top-ups, send money to each other, see a passbook and get notified when money arrives.
**Mock money only. This is a learning and portfolio project, not a real payment system.**

## What it does

- Sign up and log in with a phone number, a password and a one-time SMS code. Passwords are hashed with BCrypt, checked against a list of common passwords, and requests carry a signed JWT.
- Every wallet balance comes from a double-entry ledger. Each posting has equal debits and credits. A database trigger refuses any change or deletion of ledger rows.
- Transfers and top-ups take an `Idempotency-Key`, so a retried request never moves money twice.
- Parallel transfers cannot overdraw a wallet. Accounts are locked in a fixed order, so postings do not deadlock.
- Admins can top up, freeze and unfreeze wallets, and reverse a transfer. Each admin action is stored for audit.
- Limits: Rs 100,000 sent per day, 30 transfers a minute, 5 wrong passwords per 15 minutes, 5 SMS codes per hour.
- A reconciliation job runs every night and checks that every balance equals the sum of its entries.
- The passbook uses cursor pagination.
- After a transfer commits, a `TransferCompleted` event goes through a transactional outbox: it becomes an in-app notification and is published to the Kafka topic `ledgerpk.transfers`, keyed by sender.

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
        notification["notification: in-app messages"]
        security["security: JWT"]
        ledger["ledger: double-entry postings"]
    end
    db[("PostgreSQL 18")]
    kafka[["Kafka topic ledgerpk.transfers"]]
    client --> user
    client --> transfer
    client --> admin
    user --> ledger
    transfer --> ledger
    admin --> ledger
    user --> security
    transfer -. "TransferCompleted (outbox)" .-> notification
    transfer -. "TransferCompleted (outbox)" .-> kafka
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
- **Transactional outbox.** The `TransferCompleted` event is written to the `event_publication` table in the same database transaction as the transfer, using Spring Modulith's event publication registry. Listeners run after the commit. If one fails, or Kafka is down, the event stays in the table and a scheduled job submits it again; the transfer itself is never blocked.
- **Append-only ledger, enforced by the database.** A trigger rejects `UPDATE`, `DELETE` and `TRUNCATE` on `ledger_entries` and `ledger_transactions`, so not even a bug or a hand-typed SQL command can rewrite history. A mistake is fixed with a reversal: a new posting in the opposite direction, linked to the original transfer, with the admin and the reason stored. A reversal may move money in a frozen wallet (freezing stops the user, not the support team), but a wallet still cannot go below zero.
- **A daily limit that holds under concurrency.** Before checking how much a user has sent today, the transfer takes a Postgres advisory lock for that sender, held until commit. Two parallel transfers therefore cannot both slip under the limit.
- **Someone else's transfer is a 404.** `GET /transfers/{id}` answers only the sender and the receiver; anyone else gets the same answer as for a transfer that does not exist (OWASP API1).
- **Idempotent consumers.** Delivery is at least once, so a notification is unique per `(user_id, source_id)` and a re-delivered event cannot notify twice.

### A bug the tests caught

The first version of the transfer flow passed every single-request test but failed the parallel test: all ten transfers
succeeded from a Rs 500 wallet. The transfer service had already loaded the wallet into the JPA persistence context,
and after `SELECT ... FOR UPDATE` acquired the lock, Hibernate returned that stale copy instead of the fresh row.
The fix refreshes each account after locking it. Reconciliation would have reported the resulting mismatch the same night.

## Tech stack

Java 25, Spring Boot 4.2, Spring Security (OAuth2 resource server, HS256 JWT), Spring Data JPA / Hibernate 7,
Spring Modulith (modules, event publication registry, Kafka externalization), PostgreSQL 18, Flyway, Apache Kafka 4.1,
springdoc-openapi, JUnit 5, AssertJ, Awaitility, Testcontainers, GitHub Actions.

## API

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| POST | `/api/v1/auth/signup`, then `/signup/verify` | anyone | Send the details, then the SMS code; creates the user and an empty wallet |
| POST | `/api/v1/auth/login`, then `/login/verify` | anyone | Password, then the SMS code; returns an access token |
| POST | `/api/v1/auth/otp/resend` | anyone | A new code, at most one a minute |
| POST | `/api/v1/auth/password/forgot`, then `/password/reset` | anyone | Reset a password with an SMS code |
| POST | `/api/v1/me/password` | user | Change the password |
| GET | `/api/v1/me` | user | Profile and balance |
| GET | `/api/v1/me/transactions` | user | Passbook, newest first (`limit`, `cursor`) |
| GET | `/api/v1/me/notifications` | user | The 20 newest notifications |
| POST | `/api/v1/transfers` | user | Send money (`Idempotency-Key`: UUID) |
| GET | `/api/v1/transfers/{id}` | sender or receiver | One transfer |
| POST | `/api/v1/admin/topups` | admin | Add mock money (`Idempotency-Key`) |
| POST | `/api/v1/admin/wallets/freeze` and `/unfreeze` | admin | Change wallet status, with a reason |
| GET | `/api/v1/admin/reconciliation` | admin | Check the books now |
| GET | `/api/v1/admin/users/{id}/transfers` | admin | A user's latest 50 transfers |
| POST | `/api/v1/admin/transfers/{id}/reversal` | admin | Move a transfer's money back, with a reason |

Interactive docs: `http://localhost:8080/swagger-ui.html`

## Run it locally

You need Java 25 and Docker.

```bash
docker compose up -d          # PostgreSQL on 5432 and Kafka on 9092
./mvnw spring-boot:run        # on Windows: .\mvnw.cmd spring-boot:run
```

Flyway creates the schema on first start. Signup and login ask for a 6-digit SMS code. No real SMS is sent:
the backend log shows each message on a line starting with `[FAKE SMS]`.

To make an admin, sign up normally and then run:

```sql
UPDATE users SET role = 'ADMIN' WHERE phone = '+923000000001';
```

To watch transfer events the way another service would:

```bash
docker exec -it ledgerpk-kafka-1 /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic ledgerpk.transfers --from-beginning --property print.key=true
```

Run all tests (Testcontainers starts its own PostgreSQL and Kafka):

```bash
./mvnw verify
```

The JWT and OTP secrets in `application.properties` are for development only. In production, start with
`SPRING_PROFILES_ACTIVE=prod` and set `JWT_SECRET`, `OTP_SECRET`, `DATABASE_URL`, `DATABASE_USERNAME`,
`DATABASE_PASSWORD` and `KAFKA_BOOTSTRAP_SERVERS`; the app refuses to start if one is missing.

## Roadmap

- A read-only assistant that answers questions about a user's own transactions
- Deployment