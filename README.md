# Hotel Management — REST API

Backend for a small hotel: rooms, guests, reservations, front desk, housekeeping, billing and
reports.

The Angular client lives in
[hotel-management-frontend](https://github.com/char-17/hotel-management-frontend).

## Stack

- Java 21, Spring Boot 3.5 (Web, Data JPA, Security, Validation)
- Stateless JWT authentication, BCrypt password hashing
- H2 file database for development, MySQL for production
- Maven wrapper, so no local Maven is needed

## Run it

You need JDK 21.

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The API starts on http://localhost:8081 with the `dev` profile: an H2 database in `./data` and two
demo accounts created on first start.

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN |
| `manager` | `manager123` | MANAGER |

These accounts are created in the `dev` profile only.

## API

| Path | Purpose | Roles |
|---|---|---|
| `/api/auth` | Register and log in | public |
| `/api/rooms` | Rooms, availability search | ADMIN, MANAGER |
| `/api/guests` | Guest records | ADMIN, MANAGER |
| `/api/reservations` | Reservations | ADMIN, MANAGER |
| `/api/front-desk` | Confirm, check in, check out, cancel | ADMIN, MANAGER, STAFF |
| `/api/housekeeping` | Cleaning tasks per room | ADMIN, MANAGER, STAFF |
| `/api/invoices`, `/api/payments` | Billing | ADMIN, MANAGER |
| `/api/reports` | Occupancy, revenue, guest history | ADMIN, MANAGER |
| `/api/dashboard` | Summary figures | ADMIN, MANAGER |
| `/api/employees` | Employees | ADMIN, MANAGER |
| `/api/staff`, `/api/users` | Staff and user accounts | ADMIN |

## Design notes

- A reservation that overlaps another one for the same room is rejected with `409 Conflict`.
- Invoices can be corrected but not deleted.
- Money is stored as `BigDecimal`; entities use optimistic locking (`@Version`).
- Roles are enforced on the controllers with `@PreAuthorize`.
- Self-registration always creates a STAFF account; only a signed-in admin can assign another role.

## Configuration

| Environment variable | Purpose | `dev` | `prod` |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Profile | default | set to `prod` |
| `JWT_SECRET` | Token signing key, at least 32 characters | optional (a random key per start) | required |
| `DB_USERNAME`, `DB_PASSWORD` | MySQL credentials | not used | required |
| `CORS_ALLOWEDORIGIN` | Address of the web client | `http://localhost:4200` | set to your site |

The `prod` profile expects MySQL at `localhost:3306/hotel_management`. It creates no accounts:
register the first user, then make it an administrator in the database.

```sql
UPDATE user SET role = 1 WHERE username = 'your-username';
```

## Tests

There are no automated tests in this repository yet. The API is exercised by the client's
Playwright end-to-end tests.
