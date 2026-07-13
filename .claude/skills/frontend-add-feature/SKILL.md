---
name: frontend-add-feature
description: Add or change a feature in the React (Vite + TypeScript) frontend that calls the backend REST API — API client function, shared types, UI in App.tsx, Croatian labels, and validation mirroring the backend. Use when the user asks to add a screen, form field, or API call to the frontend.
---

# Add a frontend feature (React)

The frontend is a small Vite + TypeScript single-page app that talks to the REST
API. Keep the three-file split: `types.ts` (shared shapes), `api.ts` (fetch
layer), `App.tsx` (UI). UI copy is in **Croatian**.

## Conventions

- **Types** (`src/types.ts`) — mirror the OpenAPI schema with string-literal
  unions (`WifiBand`, `EncryptionType`), not TS `enum`. For each enum union also
  export a runtime array used to render `<select>` options (`WIFI_BANDS`,
  `ENCRYPTION_TYPES`). Business helpers live here too
  (`encryptionNeedsPassword`).
- **API layer** (`src/api.ts`) — one exported async function per endpoint using
  `fetch`. On a non-ok response, `throw await parseError(response)` which yields
  an `ApiError` carrying `status` and the backend `ErrorBody.code`. Never
  swallow errors; let the component catch and render them.
- **UI** (`src/App.tsx`) — local `useState`; a `Status` object
  (`idle | loading | error | success`) drives banners and disabled buttons.
  Croatian labels/messages. Map errors to user text in `describe(e)` by
  `e.status` (404 → not found, 502 → platform error).
- **Validation** — mirror the backend rule client-side (e.g.
  `encryptionNeedsPassword` gates the password field and blocks save), but treat
  the backend as authoritative — always handle its 400s.

## Checklist

1. If the backend contract changed, update `src/types.ts` to match `openapi/openapi.yaml`.
2. Add/extend the `api.ts` function; return the parsed JSON typed, throw `ApiError` otherwise.
3. Build the UI in `App.tsx`; wire loading/disabled/error state through `Status`.
4. Keep new labels and messages in Croatian, consistent with existing copy.
5. Reflect any new backend business rule in the client-side guard.

## Dev + verify

```bash
cd frontend && npm install
npm run dev     # Vite dev server on :5173, proxies /wifi-parameter to :8081
npm run build   # type-check + production build (must pass before PR)
```
The dev proxy is configured in `vite.config.ts`; the backend must be running
(`docker compose up -d backend` or `mvn spring-boot:run`).
