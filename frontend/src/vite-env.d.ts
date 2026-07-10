/// <reference types="vite/client" />

/**
 * Runtime configuration injected by `public/env-config.js` (dev) or the
 * container's `docker-entrypoint.sh` (prod). Read via `getRuntimeEnv()` in
 * `src/lib/runtimeEnv.ts` — never via `import.meta.env`, so one built image
 * can target any backend URL without a rebuild.
 */
interface RuntimeEnv {
  API_BASE_URL: string;
}

interface Window {
  __ENV__?: RuntimeEnv;
}
