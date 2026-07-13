---
name: react-openapi-client
description: React + TypeScript frontend for the wifi-admin project that consumes REST via a client generated from openapi/openapi.yaml. Trigger when working on frontend, TypeScript API models, or wiring the React app to the Spring backend.
---

# React frontend + generated API client

Bonus task in `README.md`: a React frontend calling the Spring REST API. Same `openapi/openapi.yaml` is the source of truth for TS types.

## Structure

```
frontend/
├── package.json
├── vite.config.ts
├── openapi.config.ts        # orval/openapi-ts config pointing at ../openapi/openapi.yaml
├── src/
│   ├── api/
│   │   └── generated/       # generated client — gitignored
│   ├── features/wifi/
│   │   ├── WifiParametersPage.tsx
│   │   ├── WifiForm.tsx
│   │   └── useWifi.ts       # React Query hooks
│   ├── lib/httpClient.ts
│   └── App.tsx
└── tsconfig.json
```

## Stack

- **Vite** + React 18 + TypeScript strict.
- **@tanstack/react-query** for caching/state — never raw `useEffect` + `fetch`.
- **openapi-typescript** (types-only, minimal) OR **orval** (types + hooks). Prefer `orval` with React Query mode for this task — one command produces typed hooks matching the backend.
- **react-hook-form** + **zod** for the update form (client-side mirror of business rule "password required unless OPEN").

## Codegen (orval example)

`orval.config.ts`:

```ts
export default {
  wifi: {
    input: '../openapi/openapi.yaml',
    output: {
      target: 'src/api/generated/wifi.ts',
      client: 'react-query',
      httpClient: 'fetch',
      baseUrl: import.meta.env?.VITE_API_BASE_URL ?? 'http://localhost:8081',
      override: { mutator: { path: 'src/lib/httpClient.ts', name: 'httpClient' } },
    },
  },
} satisfies ConfigExternal;
```

Script: `"api:generate": "orval"`. Run on every `openapi.yaml` change; add to `predev` if you want it automatic.

## Rules

- No hand-written interfaces for `WifiConfiguration`, `WifiBand`, `EncryptionType` — import from generated.
- All fetches go through the generated hooks (`useGetWifiParameter`, `usePutWifiParameter`) — never raw `fetch` in components.
- Error boundaries per feature, not global-only; render backend `ErrorBody.message` to the user.
- Environment via `.env` (`VITE_API_BASE_URL`); never hardcode `localhost:8081`.

## Backend CORS

Backend must allow the FE origin in `dev` profile only. Enforce in `spring-boot-conventions` config, not `@CrossOrigin` sprinkled on controllers.

## Form validation mirror

```ts
const schema = z.object({
  cpeId: z.string().min(1),
  wifiBand: z.enum(['BAND_2_4_GHZ', 'BAND_5_GHZ']),
  ssid: z.string().min(1).max(32),
  encryptionType: z.enum([...]).optional(),
  password: z.string().optional(),
}).refine(
  d => d.encryptionType === 'OPEN' || !d.encryptionType || (d.password?.length ?? 0) > 0,
  { path: ['password'], message: 'Password required for this encryption type' },
);
```

Client validation is UX — backend is still authoritative (returns 400 with `ErrorBody`).

## Testing

- **Vitest** + **@testing-library/react** for hooks/components.
- **MSW** to mock the REST layer — do NOT hit the live backend in tests.
- One test per view: happy render, form submit success, backend 400/502 rendered.

## Do not

- Do not commit `src/api/generated/**` — gitignore and regenerate on install.
- Do not use Axios if fetch works; less transitive dependency surface.
- Do not put business logic (encryption rule) only on the frontend — it lives in the backend service.
- Do not use CRA / `create-react-app` — Vite for a fresh project in 2026.
