import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// The Spring Boot backend (backend/), on its default port.
const backendUrl = 'http://localhost:8080'

// Requests to /api go to the backend, so the frontend calls fetch('/api/...')
// with no host or CORS setup. Backend controllers are mapped under /api.
const proxy = {
  '/api': {
    target: backendUrl,
    changeOrigin: true,
  },
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: { proxy },
  preview: { proxy },
})
