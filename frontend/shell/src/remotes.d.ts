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
