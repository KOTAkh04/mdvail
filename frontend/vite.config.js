import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// `npm run build` writes into the Spring Boot app so one JAR serves everything.
export default defineConfig({
  plugins: [react()],
  build: { outDir: '../backend/src/main/resources/static', emptyOutDir: true },
  server: { proxy: { '/api': 'http://localhost:8080' } },
})
