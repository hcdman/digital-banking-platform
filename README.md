# Digital Banking Platform

Week 2 implementation for customer identity and account lifecycle management. The service targets Java 21, Spring Boot 3, and PostgreSQL; database schema changes are managed by Flyway.

## Run locally

Start the local PostgreSQL service with `docker compose up -d postgres`, or provide another database with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`. Then configure a bootstrap admin and a private JWT secret before starting:

```sh
export BOOTSTRAP_ADMIN_EMAIL=admin@example.com
export BOOTSTRAP_ADMIN_PASSWORD='use-a-long-unique-password'
export JWT_SECRET='replace-with-a-random-secret-of-at-least-32-bytes'
mvn spring-boot:run
```

The bootstrap admin is created only when the configured email does not exist. Do not use the development JWT fallback outside local development. Flyway applies the schema automatically. Supported account currencies default to `VND,USD` and can be changed with `SUPPORTED_CURRENCIES`.

## API

All routes use the `/api/v1` prefix. Registration creates a customer identity and profile. Login returns a 30-minute bearer token. Supply it as `Authorization: Bearer <token>` for protected routes.

| Method and path | Access | Purpose |
|---|---|---|
| `POST /auth/register` | Public | Register a customer (`email`, `password`, `fullName`) |
| `POST /auth/login` | Public | Obtain a JWT (`email`, `password`) |
| `GET /customers/me` | Customer | View own profile |
| `PATCH /customers/me` | Customer | Change own `fullName` |
| `POST /accounts` | Customer | Request an account (`currency`); starts as `PENDING` |
| `GET /accounts/me` | Customer | List own accounts |
| `GET /accounts/{id}` | Owner or staff | View an account |
| `POST /accounts/{id}/approve` | Operator/admin | Approve a pending account |
| `POST /accounts/{id}/freeze` | Operator/admin | Freeze an active account |
| `POST /accounts/{id}/unfreeze` | Operator/admin | Reactivate a frozen account |
| `POST /accounts/{id}/close` | Operator/admin | Close an account with zero balance |
| `POST /admin/operators` | Admin | Create an operator (`email`, `password`) |

The only customer role available through public registration is `CUSTOMER`. Admins can provision operators; the first admin is bootstrapped through environment variables. Account opening creates both a pending bank account and its customer liability ledger account. It does not create financial entries or balances.

## Account lifecycle

`PENDING → ACTIVE → FROZEN → ACTIVE → CLOSED`. Operators and admins approve, freeze, unfreeze, or close accounts. Customers can open an account request and view their own account information. At most one non-closed account per customer and currency is allowed. An account must have a zero posted balance before closure. Each profile/account lifecycle action is written to `audit_records`.

Week 3 will add financial posting behavior; Week 2 keeps the balance projection at zero and does not expose money movement APIs.
