# Innovation Biskra frontend

Next.js 16 / React 19 client for the Innovation Biskra platform. It offers a browser-only mock mode for demos and an API mode backed by the Spring Boot service.

## Requirements and development

- Node.js 20.9 or newer
- npm
- For API mode: the backend and its PostgreSQL/MongoDB dependencies must be running

```powershell
npm ci
npm run dev
```

Open `http://localhost:3000`.

Run the automated API-mode browser workflows with:

```powershell
npm run test:e2e
```

Playwright starts a local Next.js development server and stubs the API, so these tests do not require the backend or database. Install the Chromium browser once with `npx playwright install chromium` if Playwright reports that the browser executable is missing.

## Data modes

The checked-in `.env.example` selects mock mode:

```dotenv
NEXT_PUBLIC_DATA_MODE=mock
NEXT_PUBLIC_API_BASE_URL=http://localhost:8000/api/v1
```

For API mode, copy `.env.example` to `.env.local`, set `NEXT_PUBLIC_DATA_MODE=api`, confirm `NEXT_PUBLIC_API_BASE_URL` points to the backend's `/api/v1` base path, and restart Next.js. The backend must allow the exact frontend origin in `CORS_ALLOWED_ORIGINS`.

API mode uses credentialed HTTP requests and CSRF tokens for session authentication and state-changing operations. It connects account registration/login/logout, profiles, projects, patents, startups, review actions, dashboards, authorized CSV exports, approved public summaries, and private attachment uploads/downloads to backend APIs. The API—not client-provided owner or reviewer IDs—determines access and record ownership.

Supporting documents accept PDF, PNG, and JPEG files up to 25 MiB each. The browser limit is only a usability check; the backend verifies signatures and enforces authorization, file size, and record state. Uploads/removals are available for draft or rejected records. Attachments remain private even after the associated innovation is approved.

Mock-only credentials are `inventor@demo.dz` and `admin@demo.dz`, both using `demo1234`. Do not use these demo credentials with a deployed service. In API mode, register a user normally; administrator accounts must be promoted by a trusted database operator as documented in `backend/README.md`.

## Current limitations

- API-mode public directory renders only the server's approved allowlisted summaries. Mock-mode directory content is demonstration data.
- Public titles are separate from private working titles and required before submission; the optional public abstract is also explicitly disclosed after approval.
- Mock mode persists sample and user data in browser `localStorage`; it is not a multi-user storage option.
- Production hosting and deployment have not yet been validated.

See the root README and `backend/README.md` for full project setup and backend API details.
