import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// The dev server proxies API calls to the Spring Boot backend on :8081,
// so the frontend can use same-origin relative URLs (no CORS in dev).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/wifi-parameter": {
        target: "http://localhost:8081",
        changeOrigin: true,
      },
    },
  },
});
