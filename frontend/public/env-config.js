// Default runtime config for local `npm run dev`.
// In the Docker image this file is regenerated at container start by
// docker-entrypoint.sh from the API_BASE_URL environment variable, so the
// same built image can point at any backend without a rebuild.
window.__ENV__ = {
  API_BASE_URL: "http://localhost:8081",
};
