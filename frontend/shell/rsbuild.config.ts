import { defineConfig } from '@rsbuild/core';
import { pluginReact } from '@rsbuild/plugin-react';
import { pluginModuleFederation } from '@module-federation/rsbuild-plugin';

const PUBLIC_URL = process.env.PUBLIC_URL || 'http://localhost:3000';
const API_URL = process.env.API_URL || 'http://localhost:8080';
const MF_RESERVAS_URL = process.env.MF_RESERVAS_URL || 'http://localhost:3001';
const MF_ADMINISTRACION_URL = process.env.MF_ADMINISTRACION_URL || 'http://localhost:3002';
const MF_REPORTES_URL = process.env.MF_REPORTES_URL || 'http://localhost:3003';

export default defineConfig({
  plugins: [
    pluginReact(),
    pluginModuleFederation({
      name: 'shell',
      remotes: {
        mf_reservas: `mf_reservas@${MF_RESERVAS_URL}/remoteEntry.js`,
        mf_administracion: `mf_administracion@${MF_ADMINISTRACION_URL}/remoteEntry.js`,
        mf_reportes: `mf_reportes@${MF_REPORTES_URL}/remoteEntry.js`,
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
    port: 3000,
  },
  dev: {
    assetPrefix: PUBLIC_URL,
  },
  output: {
    assetPrefix: PUBLIC_URL,
  },
  html: {
    title: 'Canchas Ya | Reserva de Canchas Deportivas',
    favicon: './src/recursos/favicon.svg',
  },
});
