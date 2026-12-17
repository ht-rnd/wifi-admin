import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // Preglednik zove isti origin (:5173), a Vite prosljeđuje backendu, pa CORS nije potreban.
    proxy: {
      '/wifi-parameter': process.env.BACKEND_URL ?? 'http://localhost:8081',
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
  },
});
