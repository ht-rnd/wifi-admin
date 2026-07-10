# WiFi Admin — Frontend

React SPA for administering CPE WiFi configurations. Login + RBAC (ADMIN / VIEWER),
a dashboard with live stat cards, and a filterable/paginated table with a modal
editor. Talks to the Spring Boot REST backend's **versioned** API (`/2.0/wifi-parameter…`).

## Stack

- **Vite + React 19 + TypeScript**, React Router 7 (SPA)
- **Base UI** primitives (`@base-ui-components/react`) — the shadcn/ui default as of
  mid-2026. Composition triggers use the Base UI `render` prop, never Radix `asChild`.
- Tailwind CSS v4, TanStack Table, react-hook-form + zod, sonner (toasts)
- Vitest + Testing Library

## Quick start (dev)

```bash
npm install
npm run dev        # http://localhost:5173
```

The dev server reads the API base URL from `public/env-config.js`
(default `http://localhost:8081`). Point it at your running backend by editing that
file, or run the whole stack with Docker (below).

**Demo credentials** (seeded by the backend — see `backend/backend-auth-spring.md`;
never use these in a real deployment):

| Username | Password   | Role   |
|----------|-----------|--------|
| `admin`  | `admin123` | ADMIN  |
| `viewer` | `viewer123`| VIEWER |

- **ADMIN** sees a per-row edit action → modal editor → `PUT /2.0/wifi-parameter`.
- **VIEWER** is read-only: the edit action is **not rendered at all** (not merely
  disabled).

## Scripts

| Command          | Description                                  |
|------------------|----------------------------------------------|
| `npm run dev`    | Vite dev server                              |
| `npm run build`  | Typecheck (`tsc -b`) + production build      |
| `npm run preview`| Serve the built `dist/` locally              |
| `npm test`       | Run the Vitest suite once                    |
| `npm run test:watch` | Vitest in watch mode                     |

## Backend contract

This frontend talks **exclusively** to the versioned API; it never calls the legacy
unversioned `/wifi-parameter` paths.

| Method & path                     | Response                          | Role        |
|-----------------------------------|-----------------------------------|-------------|
| `POST /auth/login`                | `{token, role}`                   | public      |
| `GET /2.0/wifi-parameter`         | **paginated** `Page<WifiConfigurationSummaryDto>` (table + cards) | ADMIN/VIEWER |
| `GET /2.0/wifi-parameter/{cpeId}` | full config incl. password (edit prefill) | ADMIN/VIEWER |
| `PUT /2.0/wifi-parameter`         | update a config                   | ADMIN only  |

`401` → session cleared, redirect to `/login`, toast "Session expired".
`403` → toast only (fallback; the UI already hides actions VIEWER can't perform).

**Pagination.** The list is a Spring `Page` and accepts `?page&size&sort=cpeId`. The
summary DTO is `{ cpeId, wifiBand, ssid, encryptionType, lastSyncedAt }` — no password.
Because the client-side filters and the dashboard cards need the *whole* dataset,
`apiClient.listWifiConfigs()` fetches page 0, then any remaining pages, and aggregates
them into a single array (the table then filters/paginates that array client-side).
`normalizePage()` tolerates the classic `Page` shape, the newer `PagedModel`, and a
bare array, so it survives `spring.data.web.pageable.serialization-mode` either way.

### What was intentionally NOT built (honest dashboard)

- **"Last Full Sync" card** and the **area chart** from the `dashboard-01` block are
  omitted: the backend exposes no sync-run history to populate them, and a hardcoded
  or fake time-series would mislead. The Total CPEs / Synced Today / Stale Configs
  cards are computed client-side from the loaded list — all real.

## Theming (brand color + dark/light)

Built on the shadcn/ui token system (same source as the `dashboard-01` / `login-01`
blocks), themed to the **Deutsche Telekom magenta `#E20074`** as the primary brand
color — it drives buttons, the active nav item, focus rings, and the sidebar logo, in
both light and dark modes (white foreground on magenta passes WCAG AA, ≈ 4.7:1).

- **Dark/light switch** in the dashboard header and on the login page (sun/moon icon).
- **Default is dark.** The choice persists in `localStorage` (`wifi-admin-theme`) — a
  UI preference, not a secret, so localStorage is appropriate here (unlike the token).
- A small inline script in `index.html` applies the theme **before first paint**, so
  there's no light→dark flash on load.

> The design tokens live in `src/index.css`. To re-brand, change the `--primary` /
> `--ring` / `--sidebar-primary` values (currently `#e20074`) in both `:root` (light)
> and `.dark`. Note: the opaque `npx shadcn apply --preset …` flow was **not** used —
> the brand color is applied directly to the tokens instead, which is inspectable and
> reproducible.

## Security note (token storage)

The JWT and role are held **in memory only** (React context) — never in
`localStorage`/`sessionStorage`, which any injected script could read (XSS). The
tradeoff: **a page refresh drops the session and requires re-login.**

For production, the backend should instead set an **httpOnly, Secure cookie** the JS
cannot read, which also survives refresh. That's out of scope here (frontend-only task).

## Docker

Multi-stage build (Node → nginx). The image is environment-agnostic: the API base URL
is injected at **container start** from `API_BASE_URL` (via `docker-entrypoint.sh`,
which regenerates `env-config.js`), so **one image runs against any backend** without
a rebuild.

```bash
# Build
docker build -t wifi-admin-ui ./frontend

# Run against a specific backend
docker run -e API_BASE_URL=https://api.example.com -p 8082:80 wifi-admin-ui
# → http://localhost:8082
```

### Full stack via docker-compose

The root `docker-compose.yml` runs mock + Postgres + backend + this UI together:

```bash
docker compose up -d --build
```

| Service          | URL                     |
|------------------|-------------------------|
| Frontend UI      | http://localhost:8082   |
| Backend REST API | http://localhost:8081   |
| Platform mock    | http://localhost:8080   |
| Postgres         | localhost:5432          |

> The UI is published on **8082** (not the block's example `8081`, which the backend
> already occupies). `API_BASE_URL` is `http://localhost:8081` because the SPA calls
> the API **from the browser on the host**, so it uses the host-published backend
> port, not the compose-internal service name.

## Out of scope

Session persistence across refresh, registration / password reset, per-role routing
beyond the single table view, SSR, and CDN/HTTPS termination (assumed handled by infra).
