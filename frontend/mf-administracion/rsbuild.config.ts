import { defineConfig } from '@rsbuild/core';
import { pluginReact } from '@rsbuild/plugin-react';
import { pluginModuleFederation } from '@module-federation/rsbuild-plugin';

const PUBLIC_URL = process.env.PUBLIC_URL || 'http://localhost:3002';
const API_URL = process.env.API_URL || 'http://localhost:8080';

export default defineConfig({
  plugins: [
    pluginReact(),
    pluginModuleFederation({
      name: 'mf_administracion',
      filename: 'remoteEntry.js',
      exposes: {
        './App': './src/App.tsx',
      },
      shared: {
        react: { singleton: true, requiredVersion: '^18.3.1' },
        'react-dom': { singleton: true, requiredVersion: '^18.3.1' },
      },
    }),
  ],
  source: {
    define: {
      'process.env.API_URL': JSON.stringify(API_URL),
    },
  },
  server: {
    port: 3002,
  },
  dev: {
    assetPrefix: PUBLIC_URL,
  },
  output: {
    assetPrefix: PUBLIC_URL,
  },
  html: {
    title: 'mf-administracion (modo autonomo)',
    favicon: './src/recursos/favicon.svg',
  },
});
