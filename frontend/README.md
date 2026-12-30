# Innovation Hub (partial frontend)
Run: `npm install`, then `npm run dev`. Demo: inventor@demo.dz / admin@demo.dz, password demo1234.
Nginx serves the API under /api (Spring Boot on 127.0.0.1:8000). Project endpoints add PUT /projects/{id}.
In api mode, auth and profiles are still mock, documents are not uploaded, and statistics are counted in the browser (move them to SQL behind /api/statistics).
Patents and startups: POST/PUT /{kind}, POST /{kind}/{id}/submit and /reviews. Progress: PATCH /projects/{id}/progress.
Routes: /patents/[id], /startups/[id], /register, /profile, /projects/[id], /admin/projects, /admin/history, /, /innovation, /login, /dashboard, /projects, /patents, /startups, /admin/dashboard, /admin/reviews.
Also GET/POST /patents and /startups.
Spring Boot: set NEXT_PUBLIC_DATA_MODE=api. Endpoints: GET/POST /projects, POST /projects/{id}/submit, POST /projects/{id}/reviews.
Limits: sign-in is mock even in api mode; route guards are client-side only, so the backend must enforce authorization and take owner/admin ids from the session.
