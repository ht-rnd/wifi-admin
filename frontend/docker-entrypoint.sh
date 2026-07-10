#!/bin/sh
set -e
# Generate the runtime config the SPA reads via window.__ENV__ (see index.html /
# src/lib/runtimeEnv.ts). This runs on every container start, so ONE built image
# can be pointed at any backend by setting API_BASE_URL — no rebuild per env.
cat <<EOF > /usr/share/nginx/html/env-config.js
window.__ENV__ = {
  API_BASE_URL: "${API_BASE_URL:-http://localhost:8081}"
};
EOF
