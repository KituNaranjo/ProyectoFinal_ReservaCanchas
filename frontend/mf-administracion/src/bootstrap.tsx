import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import App from './App';
import ModoAutonomo from './ModoAutonomo';
import './estilos.css';

/** Entrada de desarrollo del remote (puerto 3002). */
const contenedor = document.getElementById('root');
if (!contenedor) {
  throw new Error('No se encontro el elemento #root en el documento');
}

createRoot(contenedor).render(
  <StrictMode>
    <ModoAutonomo titulo="mf-administracion">{(sesion) => <App sesion={sesion} />}</ModoAutonomo>
  </StrictMode>,
);
