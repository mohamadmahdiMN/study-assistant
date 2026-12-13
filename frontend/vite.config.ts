import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'path';

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@': path.resolve(import.meta.dirname, './src'),
    },
  },
  server: {
    port: 5189,
    host: true,
    proxy: {
      '/socket.io': { target: 'http://127.0.0.1:8090', ws: true },
      '/api': { target: 'http://127.0.0.1:8080', changeOrigin: true },
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    chunkSizeWarningLimit: 900,
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes('node_modules')) return undefined;
          if (id.includes('recharts') || id.includes('d3-')) return 'charts';
          if (id.includes('katex') || id.includes('react-markdown') || id.includes('remark-') || id.includes('dompurify')) return 'editor';
          if (id.includes('framer-motion') || id.includes('lucide-react') || id.includes('sonner')) return 'ui';
          if (id.includes('axios') || id.includes('@tanstack') || id.includes('zustand') || id.includes('i18next')) return 'data';
          return 'vendor';
        },
      },
    },
  },
});
