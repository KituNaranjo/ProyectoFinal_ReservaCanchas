import { defineConfig } from '@rsbuild/core';
import { pluginReact } from '@rsbuild/plugin-react';
import { pluginModuleFederation } from '@module-federation/rsbuild-plugin';

/**
 * Configuracion de un REMOTE de Module Federation.
 *
 * Expone unicamente ./App. El resto de componentes son detalle interno del
 * microfrontend y pueden cambiar sin afectar al shell.
 */
const PUBLIC_URL = process.env.PUBLIC_URL || 'http://localhost:3001';
const API_URL = process.env.API_URL || 'http://localhost:8080';

export default defineConfig({
  plugins: [
    pluginReact(),
    pluginModuleFederation({
      name: 'mf_reservas',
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
    port: 3001,
  },
  dev: {
    assetPrefix: PUBLIC_URL,
  },
  output: {
    assetPrefix: PUBLIC_URL,
  },
  html: {
    title: 'mf-reservas (modo autonomo)',
  },
});
