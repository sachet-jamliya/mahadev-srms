import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  return {
    plugins: [react(), tailwindcss()],
    server: {
      port: 5173,
      // Listen on every network interface so other machines on the same Wi-Fi can open
      // http://<this-machine's-IP>:5173 (e.g. http://192.168.29.83:5173).
      host: true,
      // Accept visitors coming through a Cloudflare quick tunnel (https://<random>.trycloudflare.com).
      allowedHosts: ['.trycloudflare.com'],
      // Forward API calls to Spring Boot so the browser sees one origin (no CORS setup needed).
      proxy: {
        '/api': {
          target: env.VITE_API_PROXY_TARGET || 'http://localhost:8080',
          changeOrigin: true,
        },
      },
    },
  }
})
