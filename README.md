# CivicFix

CivicFix is a civic issue reporting and follow-up platform. Citizens can report
local infrastructure problems, share their location and photos, and follow
updates. Authorized administrators and staff can triage reports, assign teams
and officers, communicate progress, and document resolutions.

This repository contains the working MVP. Production SMS, managed photo
storage, deployment, and automated browser-level testing are planned follow-up
work; see [Future work](#future-work).

## Features

### For citizens

- Sign up and sign in with a phone number and one-time password (OTP).
- Submit reports for road damage, waste, streetlights, and water/drainage
  problems, with a description, location, GPS coordinates, and up to five
  optional JPG/PNG photos.
- View submitted reports, current status, and public progress updates from the
  citizen dashboard.
- Browse reports on an interactive OpenStreetMap-based map, with issue
  category filters and approximate report locations.
- Use the interface in English or Hindi.

### For administrators and staff

- Review the report queue and open report details.
- Assign a responsible team and an authorized staff officer.
- Change report status and publish updates for the citizen.
- Add private notes that are visible only to administrators and staff.
- Record a resolution explanation and photo. The backend requires a valid
  resolution photo before a report can be newly marked resolved.
- Review an activity history with status changes, assignments, updates, and
  resolution evidence.

## Technology

| Area | Technologies |
| --- | --- |
| Frontend | React, Vite, React Router, React Hook Form, Zod |
| Maps | Leaflet, React-Leaflet, OpenStreetMap |
| Backend | Java 21, Spring Boot, Spring Security, Spring Data JPA |
| Database | PostgreSQL, PostGIS, Flyway |
| Authentication | Phone OTP flow, JWT in an HttpOnly cookie, CSRF protection |

## Repository structure

```text
CivicFix/
├── backend/       Spring Boot API, database migrations, and backend tests
└── frontend/      React/Vite application
```

The backend has its own [setup and API guide](backend/README.md).

## Run locally

### Prerequisites

- Java 21
- Node.js and npm
- PostgreSQL with the PostGIS extension

Install database software only if you do not already have it. On macOS with
Homebrew, PostgreSQL and PostGIS can be installed with:

```bash
brew install postgresql postgis
```

Start the PostgreSQL service using the service name installed on your machine.

### 1. Create the local database

Connect to PostgreSQL as an administrator and create an application role and
database. Replace the example password with a local password:

```sql
CREATE ROLE civicfix_app LOGIN PASSWORD 'choose-a-local-password';
CREATE DATABASE civicfix OWNER civicfix_app;
\connect civicfix
CREATE EXTENSION postgis;
```

### 2. Configure and start the backend

```bash
cd backend
cp -n .env.example .env
```

Edit `backend/.env` and set `DB_PASSWORD` and a randomly generated
`CIVICFIX_JWT_SECRET` (at least 32 bytes). For example, generate a secret with:

```bash
openssl rand -hex 32
```

Then run the API:

```bash
./mvnw spring-boot:run
```

The development profile connects to `jdbc:postgresql://localhost:5432/civicfix`
by default. Flyway applies the versioned migrations at startup. The API runs at
`http://localhost:8080`; check `GET /api/health` to verify it is available.

### 3. Start the frontend

In a second terminal:

```bash
cd frontend
npm ci
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` requests to the backend on
port 8080.

## Development OTP and photo storage

- The `dev` profile does **not** send SMS. It prints the generated OTP in the
  backend terminal for local testing.
- Report photos are stored locally under `backend/uploads/` by default. This
  directory is ignored by Git.
- Citizen report photos are optional (up to five, at most 5 MB each). A
  resolution photo is mandatory when staff mark a report resolved.

## Administrator and staff access

New accounts receive the `CITIZEN` role. There is deliberately no public API
for granting elevated access. After signing up with the intended authority
accounts, promote them manually in PostgreSQL:

```sql
UPDATE citizens
SET account_role = 'ADMIN'
WHERE phone_number = '+91your-admin-number';

UPDATE citizens
SET account_role = 'STAFF'
WHERE phone_number = '+91your-staff-number';
```

Sign out and back in after changing a role. Administrators and staff use the
admin report screens; administrators can view the staff list and assign staff
members to reports. Keep account promotion restricted to trusted operators.

## API overview

| Endpoint | Purpose |
| --- | --- |
| `GET /api/health` | Health check |
| `/api/auth/*` | OTP signup/sign-in, session, CSRF, and logout |
| `POST /api/reports` | Submit an authenticated citizen report |
| `GET /api/reports` | List the signed-in citizen's reports |
| `GET /api/reports/{id}` | Read an owned report and its public timeline |
| `GET /api/map/reports` | Public, viewport-bounded map summaries |
| `GET /api/admin/reports` | Admin/staff report queue |
| `PATCH /api/admin/reports/{id}` | Update status and team/officer assignment |
| `POST /api/admin/reports/{id}/activities` | Add a public update or staff-only note |
| `POST /api/admin/reports/{id}/resolve` | Resolve with required explanation and photo |

See [backend/README.md](backend/README.md) for request shapes and the complete
endpoint list.

### Map privacy

The public map endpoint returns only report ID, category, status, and
coordinates rounded to three decimal places (roughly 100 m latitude precision).
It does not expose report descriptions, submitted addresses, photos, or
reporter information.

## Checks

Run the frontend lint and production build:

```bash
cd frontend
npm run lint
npm run build
```

Run the backend test suite:

```bash
cd backend
./mvnw test
```

Backend integration tests use an in-memory H2 database. PostgreSQL migrations
should also be verified in the target PostgreSQL environment before deployment.

## Future work

These are planned extensions, not requirements for running the current MVP:

1. **Real SMS OTP delivery** — select and configure an SMS provider, then test
   delivery, retries, and operational limits in the production environment.
2. **Managed photo storage** — move report and resolution photos from local disk
   to Cloudinary or another object-storage service, with production-safe access
   and retention policies.
3. **Deployment and operations** — deploy the frontend, API, and PostgreSQL
   database; configure HTTPS, secrets, CORS, backups, monitoring, and production
   migration procedures.
4. **Notifications and broader automated tests** — notify citizens when their
   report changes, and add browser end-to-end tests for signup, reporting,
   staff workflows, and resolution evidence.
5. **Richer authority operations** — add staff onboarding and deactivation,
   workload views, response-time targets, report reopening, and richer
   resolution/review workflows as user needs become clearer.

## Security and configuration

Never commit `.env` files, OTPs, JWT secrets, database passwords, or uploaded
citizen photos. The repository ignores local environment files, generated
build output, Maven output, and upload directories. Use separate credentials
and secrets for every deployed environment.
