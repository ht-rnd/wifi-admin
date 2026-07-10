/**
 * Runtime configuration accessor.
 *
 * The API base URL is read from `window.__ENV__` (populated by `public/env-config.js`
 * in dev, or regenerated from the `API_BASE_URL` env var by `docker-entrypoint.sh`
 * at container start) — deliberately NOT from `import.meta.env`, which Vite would
 * bake in at build time and lock the image to a single backend. This lets one built
 * image be pointed at any backend per deployment.
 */
const DEFAULT_API_BASE_URL = "http://localhost:8081";

export function getApiBaseUrl(): string {
  const configured = window.__ENV__?.API_BASE_URL?.trim();
  return configured && configured.length > 0 ? configured : DEFAULT_API_BASE_URL;
}
