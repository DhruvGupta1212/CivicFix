# CivicFix backend

Spring Boot 4 REST API for OTP authentication and civic reports. Java 21 is
required.

## Run locally

Install PostgreSQL and PostGIS when you reach the database setup step:

```bash
brew install postgresql postgis
brew services start postgresql@19
```

Create a local database and application role. Run the extension command as your
local PostgreSQL administrator, then create the database role and database:

```sql
CREATE ROLE civicfix_app LOGIN PASSWORD 'choose-a-local-password';
CREATE DATABASE civicfix OWNER civicfix_app;
\connect civicfix
CREATE EXTENSION postgis;
```

After creating authority accounts, promote the administrator and staff members
manually in PostgreSQL. New signups always receive the `CITIZEN` role:

```sql
UPDATE citizens
SET account_role = 'ADMIN'
WHERE phone_number = '+91your-admin-number';

UPDATE citizens
SET account_role = 'STAFF'
WHERE phone_number = '+91staff-number';
```

Sign out and back in after promotion so the frontend loads the updated role.
There is deliberately no public API for granting administrator or staff access.

From this directory, copy `.env.example` to `.env`, set a local database
password and a randomly generated `CIVICFIX_JWT_SECRET`, then start the API:

```bash
cp -n .env.example .env
./mvnw spring-boot:run
```

The development profile connects to local PostgreSQL and stores uploaded photos
under `uploads/`. Flyway runs the versioned SQL migrations at startup. For an
existing local database without Flyway history, the development profile
baselines the existing V1 schema and applies later migrations, including roles,
staff assignment, activity history, and resolution evidence. The `test` profile
continues to use in-memory H2. Neither
local data nor `.env` is committed. Production uses the `prod` profile; set
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, a strong `CIVICFIX_JWT_SECRET`, and
`CIVICFIX_ALLOWED_ORIGIN` to the exact deployed frontend origin.

Run backend tests with `./mvnw test`.

## API

- `GET /api/health` — public health check.
- `GET /api/auth/csrf` — returns a CSRF token and sets its cookie. The frontend
  calls this before state-changing requests.
- `POST /api/auth/otp/request` — `{ phoneNumber, purpose, preferredLanguage? }`;
  responds with `{ challengeId, developmentMode }` after the active SMS sender
  accepts the OTP.
- `POST /api/auth/otp/verify` — `{ challengeId, phoneNumber, code, purpose }`;
  responds with `{ user }` and sets an HttpOnly JWT cookie.
- `GET /api/auth/session` — returns the signed-in user or `401`.
- `POST /api/auth/logout` — clears the session cookie.
- `POST /api/reports` — authenticated multipart fields `category`, `description`,
  `location`, `latitude`, `longitude`, `accuracy`, and up to five `photos`;
  responds with `{ reportId }`.
- `GET /api/reports` — lists the authenticated citizen's reports.
- `GET /api/reports/{reportId}` — returns report details, photos, and status
  history, limited to the owning citizen.
- `GET /api/reports/{reportId}/photos/{photoId}` — retrieves an owned report's
  photo.
- `GET /api/map/reports?south=...&west=...&north=...&east=...` — public,
  viewport-bounded issue summaries for the map. Only category, status, and
  coordinates rounded to three decimal places are returned; descriptions,
  addresses, photos, and reporter information are never exposed. Responses are
  capped at 500 reports.
- `GET /api/admin/reports` — lists all reports for administrators.
- `GET /api/admin/reports/{reportId}` — returns an administrator's report details.
- `GET /api/admin/reports/staff` — lists staff accounts available for assignment.
- `PATCH /api/admin/reports/{reportId}` — updates `status`, `assignedTeam`, and
  `assignedStaffId`. A report cannot be newly marked resolved through this endpoint.
- `POST /api/admin/reports/{reportId}/activities` — records a public update or
  internal note (`visibility`, `message`).
- `POST /api/admin/reports/{reportId}/resolve` — multipart resolution details
  (`message`) and a required `photo`, with optional team/staff assignment.
- `GET /api/admin/reports/{reportId}/activities/{activityId}/photo` — retrieves
  resolution evidence for administrators and staff.
- `GET /api/admin/reports/{reportId}/photos/{photoId}` — retrieves a report photo
  for administrators.

OTP codes are stored as password hashes, expire after five minutes, and are
limited to five requests per phone number per hour and five verification
attempts per challenge. No OTP is returned in an API response.

The default `dev` profile uses a development-only sender: it prints the randomly
generated OTP to the backend terminal and sets `developmentMode` to `true`. No
SMS is sent. The frontend tells you where to find the code. The `prod` profile
continues to reject OTP requests with `503 sms_provider_not_configured` until a
real provider is configured; do not activate the `dev` profile in production.
Photo storage is local for development; replace it with managed object storage
before deployment.
