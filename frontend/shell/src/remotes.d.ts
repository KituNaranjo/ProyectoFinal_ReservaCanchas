/**
 * Declaraciones de los modulos remotos.
 *
 * Module Federation los resuelve en tiempo de ejecucion, por lo que
 * TypeScript necesita conocer su forma de antemano.
 */
declare module 'mf_reservas/App' {
  import type { ComponentType } from 'react';
  import type { Sesion } from './src/tipos';
  const App: ComponentType<{ sesion: Sesion }>;
  export default App;
}

declare module 'mf_administracion/App' {
  import type { ComponentType } from 'react';
  import type { Sesion } from './src/tipos';
  const App: ComponentType<{ sesion: Sesion }>;
  export default App;
}

declare module 'mf_reportes/App' {
  import type { ComponentType } from 'react';
  import type { Sesion } from './src/tipos';
  const App: ComponentType<{ sesion: Sesion }>;
  export default App;
}
