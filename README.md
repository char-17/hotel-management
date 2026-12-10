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

`spring-boot:run` selects `dev` by itself. The built jar has no default profile and refuses to start
without one, so a server cannot come up with the demo accounts by accident:

```bash
java -jar target/hotel_management-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

## API

| Path | Purpose | Roles |
|---|---|---|
| `/api/auth` | Register and log in | public |
| `/api/rooms` | Rooms, availability search | read: ADMIN, MANAGER; change: ADMIN |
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
- Invoices can be corrected but not deleted. A reservation has one invoice at most; check-out keeps an
  invoice issued earlier by hand.
- An invoice's payment status follows its payments: `PAID` once they cover the amount. A payment
  that would exceed what is left to pay is refused.
- Money is stored as `BigDecimal`; entities use optimistic locking (`@Version`). An edit that
  carries an older version than the stored one is refused with `409`, so two people editing the same
  record cannot overwrite each other unnoticed.
- Roles are enforced on the controllers with `@PreAuthorize`. Each request uses the account's current
  role, not the one in the token, so a demoted or deleted account loses access at once.
- After five wrong passwords for one name from one address, sign-in pauses for 15 minutes (`429`).
- Check-in is possible during the stay only, and one guest party per room at a time. `OCCUPIED`
  follows check-in and check-out and cannot be set by hand. Cancelled and no-show bookings free
  their room's dates.
- Self-registration creates a CLIENT account, which opens no hotel data; only a signed-in admin can
  assign another role.
- A missing or expired token is answered with `401`, a role that is not allowed with `403`.
- An administrator cannot delete or demote their own account, and the last administrator cannot be
  removed. `/api/staff` reaches staff accounts only.
- Sign-up and `/api/staff` create accounts through the same service: unique user name, password
  required.
- A reservation changes status by the front-desk rules even when it is edited, so the room always
  follows. A checked-in reservation cannot be moved to another room or deleted.
- Requests are validated with Bean Validation where they enter (`@Valid`); refusals are `400` with a
  message that names the problem, for example a taken room number, a negative price, a check-in in
  the past or more guests than the room takes.
- A record that others still use is not deleted (a room or guest with reservations, an employee with
  tasks, a reservation with an invoice); the answer says why.
- `POST` always creates a new record, even with the id of an existing one. Linked records (room, guest,
  employee, reservation, invoice) can be given by id alone.
- Housekeeping responses show who does a task, not that employee's salary or contact details.

## Configuration

| Environment variable | Purpose | `dev` | `prod` |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Profile, required | `dev` (set by `spring-boot:run`) | `prod` |
| `JWT_SECRET` | Token signing key, at least 32 characters | optional (a random key per start) | required |
| `DB_USERNAME`, `DB_PASSWORD` | MySQL credentials | not used | required |
| `CORS_ALLOWEDORIGIN` | Address of the web client | `http://localhost:4200` | set to your site |

The `prod` profile expects MySQL at `localhost:3306/hotel_management`. It creates no accounts:
register the first user, then make it an administrator in the database.

```sql
UPDATE user SET role = 1 WHERE username = 'your-username';
```

## Tests

```bash
./mvnw test
```

On Windows: `.\mvnw.cmd test`. The tests call the API through the real HTTP layer against an
in-memory database and cover accounts and access rules, reservation and front-desk rules, payments,
validation and error responses.
Broader user journeys are covered by the client's Playwright end-to-end tests.
