import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Same-origin API requests in local development. OAuth callback remains on port 8080.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '/api': {target: 'http://localhost:8080', changeOrigin: false},
      '/oauth2': {target: 'http://localhost:8080', changeOrigin: false}
    }
  }
});
