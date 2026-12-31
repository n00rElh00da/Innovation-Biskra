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

## Data modes

The checked-in `.env.example` selects mock mode:

```dotenv
NEXT_PUBLIC_DATA_MODE=mock
NEXT_PUBLIC_API_BASE_URL=http://localhost:8000/api/v1
```

For API mode, copy `.env.example` to `.env.local`, set `NEXT_PUBLIC_DATA_MODE=api`, confirm `NEXT_PUBLIC_API_BASE_URL` points to the backend's `/api/v1` base path, and restart Next.js. The backend must allow the exact frontend origin in `CORS_ALLOWED_ORIGINS`.

API mode uses credentialed HTTP requests and CSRF tokens for session authentication and state-changing operations. It connects account registration/login/logout, profiles, projects, patents, startups, review actions, dashboards, and authorized CSV exports to backend APIs. The API—not client-provided owner or reviewer IDs—determines access and record ownership.

Mock-only credentials are `inventor@demo.dz` and `admin@demo.dz`, both using `demo1234`. Do not use these demo credentials with a deployed service. In API mode, register a user normally; administrator accounts must be promoted by a trusted database operator as documented in `backend/README.md`.

## Current limitations

- The approved-record public directory is unavailable in API mode until the safe-publication API is implemented. The mock directory is only demonstration data.
- Binary file uploads are not implemented. API mode disables new file inputs; any existing attachment fields are metadata only.
- Mock mode persists sample and user data in browser `localStorage`; it is not a multi-user storage option.
- Production hosting and deployment have not yet been validated.

See the root README and `backend/README.md` for full project setup and backend API details.
