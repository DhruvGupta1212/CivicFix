# CivicFix frontend

React, Vite, and React Router power the CivicFix landing page, English/Hindi
account screens, citizen dashboard, report list and details, map preview,
admin review screens, and protected report form. The dashboard, map, and
admin screens currently use clearly marked sample data while the UI is being
completed.

## Current pages

- `/` — landing page
- `/dashboard` — citizen summary and recent reports
- `/reports` — searchable, filterable list of reports
- `/reports/:reportId` — report detail and sample status timeline
- `/map` — sample neighborhood map with selectable issue markers
- `/admin` — staff overview
- `/admin/reports` — searchable staff report queue
- `/admin/reports/:reportId` — review and locally preview a status/team update
- `/signup` and `/login` — mobile OTP account screens
- `/report` — protected issue report form
- `/report-preview` — no-login, non-submitting preview of the report form

The map is an interactive visual preview, not a live Leaflet/OpenStreetMap map.
Admin changes and all listed report data are local sample UI state only.

## Run locally

```bash
npm install
npm run dev
```

The Vite development server proxies `/api` requests to Spring Boot at
`http://localhost:8080`.

Start the backend separately; setup instructions are in
[the backend README](../backend/README.md).

## Backend API contract

The frontend uses these endpoints:

- `GET /api/auth/csrf` returns a CSRF token used by state-changing requests.
- `POST /api/auth/otp/request` with `{ phoneNumber, purpose, preferredLanguage? }`;
  returns `{ challengeId, developmentMode }`.
- `POST /api/auth/otp/verify` with `{ challengeId, phoneNumber, code, purpose }`;
  returns `{ user: { id, phoneNumber, preferredLanguage } }` and sets an
  `HttpOnly` JWT cookie.
- `GET /api/auth/session` returns the signed-in user or `401`.
- `POST /api/reports` is expected to accept multipart fields `category`,
  `description`, `location`, required `latitude`, `longitude`, `accuracy`, and
  up to five repeated `photos` files; returns `{ reportId }`.

The default backend `dev` profile prints a development OTP to the backend
terminal and does not send an SMS. The frontend displays this development-only
instruction. The `prod` profile remains unavailable until an SMS provider is
selected and configured; never use the development sender in production.

The report form now collects the device location and supports up to five JPG or
PNG photos (5 MB each). The current backend contract still needs to be updated
to persist coordinates and accept multiple photo fields before this expanded
report payload can be submitted end to end.
