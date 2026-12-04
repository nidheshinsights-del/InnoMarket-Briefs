import {
  defineConfig,
  loadEnv,
} from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig(
  ({ mode }) => {
    const env = loadEnv(
      mode,
      process.cwd(),
      '',
    );

    const apiProxyTarget =
      env.VITE_API_PROXY_TARGET;

    const proxy =
      apiProxyTarget
        ? {
            '/api': {
              target: apiProxyTarget,
              changeOrigin: true,
              secure: true,
            },
          }
        : undefined;

    return {
      plugins: [
        react(),
        tailwindcss(),
      ],

      define: {
        global: 'globalThis',
      },

      server: {
        port: 5173,
        strictPort: true,
        proxy,
      },

      preview: {
        port: 5173,
        strictPort: true,
        proxy,
      },
    };
  },
);