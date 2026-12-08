import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

// In development the API calls go through the Vite server to the backend, so the browser sees one
// origin and the backend needs no CORS. By default it is the production API; API_TARGET changes it,
// e.g. API_TARGET=http://localhost:8080 for a local backend.
const apiTarget = process.env.API_TARGET ?? 'https://rag.lucasalbertoni.dev'

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': { target: apiTarget, changeOrigin: true },
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    coverage: {
      provider: 'v8',
      include: ['src/**/*.{ts,tsx}'],
      exclude: ['src/main.tsx', 'src/test/**', 'src/**/*.test.{ts,tsx}', 'src/api/types.ts'],
      thresholds: { lines: 80, branches: 75 },
    },
  },
})
