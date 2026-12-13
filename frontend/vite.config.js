import { fileURLToPath } from 'node:url'
import { defineConfig } from 'vite'

const proxy = { '/api': 'http://localhost:8080', '/v3/api-docs': 'http://localhost:8080' }
const localPath = (path) => fileURLToPath(new URL(path, import.meta.url))

export default defineConfig({
  esbuild: { jsx: 'automatic' },
  server: {
    proxy,
    strictPort: true,
    fs: { allow: [localPath('./'), localPath('../architecture/openapi.yaml')] },
  },
  preview: { proxy, strictPort: true },
  build: {
    rollupOptions: {
      input: {
        app: localPath('./index.html'),
        swagger: localPath('./swagger.html'),
      },
    },
  },
})
